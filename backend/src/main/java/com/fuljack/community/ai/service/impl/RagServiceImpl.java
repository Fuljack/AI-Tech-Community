package com.fuljack.community.ai.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fuljack.community.ai.service.RagService;
import com.fuljack.community.ai.vo.RagContextVO;
import com.fuljack.community.ai.vo.RagReferenceVO;
import com.fuljack.community.article.entity.Article;
import com.fuljack.community.article.mapper.ArticleMapper;
import com.fuljack.community.profile.entity.Profile;
import com.fuljack.community.profile.mapper.ProfileMapper;
import com.fuljack.community.project.entity.Project;
import com.fuljack.community.project.mapper.ProjectMapper;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 简易 RAG 检索实现（Task-D017-1，对齐 PROJECT_DESIGN.md § 六 6.3）。
 *
 * <p>链路：{@code question} → 关键词提取（§ 6.3.2）→ 路由判定（§ 6.3.1）
 * → LIKE 粗筛 + Java 侧打分排序 → 预算裁剪拼装（§ 6.3.3）→ 零命中判定（§ 6.3.4）。</p>
 *
 * <p><b>语料白名单</b>：本类只持有 {@link ProfileMapper} / {@link ProjectMapper} /
 * {@link ArticleMapper}，不注入 message / admin / ai_chat_log 相关能力（§ 6.9）。
 * 不新增 FTS5、向量库或任何第三方检索依赖。</p>
 *
 * <p><b>为什么打分放在 Java 侧</b>：SQLite {@code LIKE} 只能做粗筛，命中密度与字段权重
 * 需要在内存里按「标题 ×3 / 副标题·摘要·标签 ×2 / 正文 ×1」累加，才能在 8 个关键词、
 * 数百条候选的量级上稳定排序；候选集由 SQL 的 {@code LIMIT} 兜底，避免全表加载。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RagServiceImpl implements RagService {

    // ==================== 预算常量（§ 6.3.3） ====================

    /** profile 整篇预算 */
    static final int PROFILE_BUDGET = 800;
    /** project 段落总预算 */
    static final int PROJECT_BUDGET = 1000;
    /** project 单条预算 */
    static final int PROJECT_ITEM_BUDGET = 200;
    /** article 段落总预算 */
    static final int ARTICLE_BUDGET = 700;
    /** article 单条预算 */
    static final int ARTICLE_ITEM_BUDGET = 230;
    /** 资料拼装硬上限（≈1.8K token） */
    static final int TOTAL_BUDGET = 2500;

    // ==================== 检索常量（§ 6.3.1 / 6.3.2） ====================

    /** 关键词上限，防止 LIKE 条件爆炸 */
    static final int MAX_KEYWORDS = 8;
    /** project 取前 N 条 */
    static final int PROJECT_TOP_N = 5;
    /** article 取前 N 条 */
    static final int ARTICLE_TOP_N = 3;
    /** SQL 侧候选集上限（打分前的粗筛保护，不参与业务语义） */
    static final int CANDIDATE_LIMIT = 200;
    /** 问题长度保护（上游 § 6.4 已限 200 字，这里做兜底防超长 payload） */
    static final int MAX_QUESTION_LENGTH = 500;
    /** 低于该长度不再拼入上下文，避免只剩半句话 */
    private static final int MIN_ITEM_LENGTH = 8;

    static final String ROUTE_PROFILE = "profile";
    static final String ROUTE_PROJECT = "project";
    static final String ROUTE_ARTICLE = "article";

    // ==================== 路由触发词（§ 6.3.1） ====================

    /** 个人类触发词：命中任一即检索 profile */
    private static final Set<String> PROFILE_TRIGGERS = Set.of(
            "你", "您的", "本人", "开发者", "作者", "简历", "经历", "学历",
            "毕业", "公司", "联系", "邮箱", "github", "擅长", "技术栈"
    );

    /**
     * 个人事实类强触发词：只有当问题确实在问「关于我」的具体事实时，
     * 单凭 profile 命中才算有效检索（否则按零命中处理，§6.3.4）。
     *
     * <p>原因：{@link #PROFILE_TRIGGERS} 里的「你」等泛词几乎人人都带，
     * 若仅凭它命中就调用 LLM，任何站外问题（如「你养猫吗」）都会走到模型，
     * 既违背「资料外问题不调 LLM」的验收口径，也会白白消耗 token。</p>
     */
    private static final Set<String> PROFILE_FACT_TRIGGERS = Set.of(
            "简历", "经历", "学历", "毕业", "学校", "专业", "公司", "工作", "联系", "邮箱",
            "github", "gitee", "擅长", "技术栈", "本人", "开发者", "作者", "谁", "姓名",
            "方向", "在哪", "简介", "自我介绍"
    );

    /** 项目类触发词：命中任一即检索 project */
    private static final Set<String> PROJECT_TRIGGERS = Set.of(
            "项目", "做过", "作品", "实现", "开发", "系统", "小程序", "app", "demo"
    );

    // ==================== 停用词（§ 6.3.2） ====================

    /**
     * 多字停用词：可在任意位置剔除（按长度倒序替换，避免「怎么样」被「怎样」拆坏）。
     */
    private static final List<String> MULTI_STOP_WORDS = List.of(
            "为什么", "是不是", "怎么样", "什么", "怎么", "怎样", "如何", "哪些", "哪个",
            "我们", "你们", "他们", "这个", "那个", "这些", "那些", "对于", "关于",
            "一个", "一下", "一些", "请问", "可以", "能否", "是否", "多少", "介绍",
            "说说", "聊聊", "告诉", "今天", "现在"
    );

    /**
     * 单字停用词：只在词块首尾剔除。
     * <p>刻意不放「能 / 会 / 要 / 想 / 在 / 对 / 都 / 很」等：它们常出现在实词中间
     * （如「人工智能」的「能」），任意剔除会把关键词打碎。</p>
     */
    private static final String BOUNDARY_STOP_CHARS = "的了呢吗吧啊呀哦么是我你您他她它这那和与跟及请帮就也还又";

    /** 英文停用词（仅对纯英文 token 生效，英文问题同样需要去停用词） */
    private static final Set<String> EN_STOP_WORDS = Set.of(
            "the", "a", "an", "is", "are", "was", "were", "be", "of", "to", "in", "on",
            "for", "and", "or", "do", "does", "did", "you", "your", "yours", "me", "my",
            "i", "we", "he", "she", "it", "they", "what", "which", "who", "how", "when",
            "where", "why", "about", "with", "can", "could", "would", "should", "please",
            "tell", "show", "there", "here", "this", "that", "these", "those", "any"
    );

    // ==================== 清洗用正则 ====================

    /** 控制字符 + 零宽字符 + BOM */
    private static final Pattern CONTROL_CHARS =
            Pattern.compile("[\\p{Cntrl}\\u200B-\\u200F\\uFEFF]");
    /** 中英文标点（Unicode P 类已覆盖，。？！；：、（）【】《》"" 等），空白（含全角空格） */
    private static final Pattern PUNCTUATION = Pattern.compile("[\\p{P}\\p{Z}]");
    /** 连续空白 */
    private static final Pattern BLANKS = Pattern.compile("\\s+");
    /** 中文串（用于把「AI项目」这类中英混排切开） */
    private static final Pattern HAN_RUN = Pattern.compile("(\\p{IsHan}+)");
    /** 是否含汉字 */
    private static final Pattern HAS_HAN = Pattern.compile("\\p{IsHan}");
    /** 是否含可用字符（汉字 / 字母 / 数字） */
    private static final Pattern HAS_WORD_CHAR = Pattern.compile("[\\p{IsHan}a-zA-Z0-9]");

    /** 词块内部用于标记停用词被剔除的位置 */
    private static final String STOP_MARK = "\u0001";

    // ==================== Markdown / HTML 清理正则（§ 6.4 硬规则 5） ====================

    private static final Pattern MD_CODE_FENCE = Pattern.compile("```[\\s\\S]*?```");
    private static final Pattern MD_IMAGE = Pattern.compile("!\\[[^\\]]*]\\([^)]*\\)");
    private static final Pattern MD_LINK = Pattern.compile("\\[([^\\]]*)]\\([^)]*\\)");
    private static final Pattern MD_INLINE_CODE = Pattern.compile("`[^`]*`");
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]{1,300}>");
    private static final Pattern MD_HEADING = Pattern.compile("(?m)^[ \\t]{0,3}#{1,6}[ \\t]*");
    private static final Pattern MD_QUOTE = Pattern.compile("(?m)^[ \\t]{0,3}>[ \\t]?");
    private static final Pattern MD_HR = Pattern.compile("(?m)^[ \\t]{0,3}(?:-{3,}|\\*{3,}|_{3,})[ \\t]*$");
    private static final Pattern MD_LIST = Pattern.compile("(?m)^[ \\t]{0,3}(?:[-*+]|\\d+[.)])[ \\t]+");
    private static final Pattern MD_EMPHASIS = Pattern.compile("[*_~]{1,3}");

    // ==================== 依赖（仅白名单三张表） ====================

    private final ProfileMapper profileMapper;
    private final ProjectMapper projectMapper;
    private final ArticleMapper articleMapper;

    // ==================== 对外入口 ====================

    @Override
    public RagContextVO retrieve(String question) {
        String q = sanitizeQuestion(question);
        List<String> keywords = extractKeywords(q);

        RagContextVO result = new RagContextVO();
        result.setKeywords(keywords);

        // 路由判定（§ 6.3.1）：三类不互斥，个人 / 项目由触发词决定，技术类始终参与兜底。
        // 「技术类是其余（默认兜底）」——问题没有命中前两类时它必然生效；命中前两类时
        // 它仍排在最末，由剩余预算决定能塞几条，因此不存在「命中项目就完全查不到文章」
        // 的死角，也让 2500 字硬上限（= 800 + 1000 + 700）真正起到收口作用。
        boolean profileRoute = containsAny(q, PROFILE_TRIGGERS);
        boolean projectRoute = containsAny(q, PROJECT_TRIGGERS);

        Assembly assembly = new Assembly();

        if (profileRoute) {
            assembly.startSection(ROUTE_PROFILE, PROFILE_BUDGET);
            Profile profile = loadProfile();
            if (profile != null) {
                assembly.addItem(buildProfileText(profile), buildProfileReference(profile),
                        PROFILE_BUDGET);
            }
        }
        if (projectRoute && !keywords.isEmpty()) {
            assembly.startSection(ROUTE_PROJECT, PROJECT_BUDGET);
            List<Scored<Project>> scoredProjects = searchProjects(keywords);
            if (scoredProjects.isEmpty()) {
                // 长问句（如「详细介绍一下你做过的三个项目」）常被切成整句长词，
                // LIKE 粗筛必然 0 命中；此时按更新时间兜底取最新项目，避免误判零命中。
                scoredProjects = searchLatestProjects();
            }
            for (Scored<Project> scored : scoredProjects) {
                assembly.addItem(buildProjectText(scored.entity()),
                        buildProjectReference(scored.entity(), scored.score()),
                        PROJECT_ITEM_BUDGET);
            }
        }
        if (!keywords.isEmpty()) {
            assembly.startSection(ROUTE_ARTICLE, ARTICLE_BUDGET);
            for (Scored<Article> scored : searchArticles(keywords)) {
                assembly.addItem(buildArticleText(scored.entity()),
                        buildArticleReference(scored.entity(), scored.score()),
                        ARTICLE_ITEM_BUDGET);
            }
        }

        String context = assembly.text();
        result.setContext(context);
        result.setContextLength(context.length());
        result.setReferences(assembly.references);
        result.setRoutes(assembly.routes);

        // 零命中判定（§6.3.4）：上下文为空必定零命中；若仅命中 profile 而问题本身
        // 并不在问「关于我」的事实，同样按零命中处理，避免任何站外问题都去调 LLM。
        boolean onlyProfile = onlyProfileHit(assembly);
        boolean factAsk = containsAny(q, PROFILE_FACT_TRIGGERS);
        result.setEmpty(context.isEmpty() || (onlyProfile && !factAsk));

        log.debug("RAG retrieve: keywords={}, routes={}, contextLength={}, onlyProfile={}, factAsk={}, empty={}",
                keywords, assembly.routes, context.length(), onlyProfile, factAsk, result.isEmpty());
        return result;
    }

    /** 本次检索是否只命中 profile（没有任何 project / article 命中） */
    private boolean onlyProfileHit(Assembly assembly) {
        if (assembly.references.isEmpty()) {
            return false;
        }
        for (RagReferenceVO reference : assembly.references) {
            if (!ROUTE_PROFILE.equals(reference.getType())) {
                return false;
            }
        }
        return true;
    }

    // ==================== 关键词提取（§ 6.3.2） ====================

    @Override
    public List<String> extractKeywords(String question) {
        String q = sanitizeQuestion(question);
        if (q.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<String> keywords = new LinkedHashSet<>();
        for (String raw : q.split("\\s+")) {
            if (raw.isEmpty()) {
                continue;
            }
            for (String piece : splitByStopWords(raw)) {
                String keyword = normalizeKeyword(piece);
                if (keyword == null || keywords.contains(keyword)) {
                    continue;
                }
                keywords.add(keyword);
                if (keywords.size() >= MAX_KEYWORDS) {
                    return new ArrayList<>(keywords);
                }
            }
        }
        return new ArrayList<>(keywords);
    }

    /** 去控制字符 → 去中英文标点 / 各类空白 → 中英混排切分 → 压空白 */
    private String sanitizeQuestion(String question) {
        if (question == null) {
            return "";
        }
        String text = CONTROL_CHARS.matcher(question).replaceAll(" ");
        text = PUNCTUATION.matcher(text).replaceAll(" ");
        text = HAN_RUN.matcher(text).replaceAll(" $1 ");
        text = BLANKS.matcher(text).replaceAll(" ").trim();
        if (text.length() > MAX_QUESTION_LENGTH) {
            text = text.substring(0, MAX_QUESTION_LENGTH);
        }
        return text;
    }

    /** 中文词块按停用词切分；纯英文 token 原样返回 */
    private List<String> splitByStopWords(String token) {
        if (!HAS_HAN.matcher(token).find()) {
            return List.of(token);
        }
        String work = token;
        for (String stopWord : MULTI_STOP_WORDS) {
            if (work.contains(stopWord)) {
                work = work.replace(stopWord, STOP_MARK);
            }
        }
        List<String> pieces = new ArrayList<>();
        for (String piece : work.split(STOP_MARK)) {
            String trimmed = stripBoundaryStopChars(piece);
            if (!trimmed.isEmpty()) {
                pieces.add(trimmed);
            }
        }
        // 整个词块都被停用词吃掉时，仍返回空列表（不产生关键词）
        return pieces;
    }

    /** 反复剔除词块首尾的单字停用词 */
    private String stripBoundaryStopChars(String piece) {
        String current = piece.trim();
        boolean changed = true;
        while (changed && !current.isEmpty()) {
            changed = false;
            if (BOUNDARY_STOP_CHARS.indexOf(current.charAt(0)) >= 0) {
                current = current.substring(1);
                changed = true;
            } else if (BOUNDARY_STOP_CHARS.indexOf(current.charAt(current.length() - 1)) >= 0) {
                current = current.substring(0, current.length() - 1);
                changed = true;
            }
        }
        return current;
    }

    /** 长度 ≥ 2、含有效字符；纯英文统一小写并去英文停用词 */
    private String normalizeKeyword(String token) {
        String text = token.trim();
        if (text.isEmpty()) {
            return null;
        }
        if (!HAS_HAN.matcher(text).find()) {
            text = text.toLowerCase(Locale.ROOT);
            if (EN_STOP_WORDS.contains(text)) {
                return null;
            }
        }
        if (text.codePointCount(0, text.length()) < 2) {
            return null;
        }
        if (!HAS_WORD_CHAR.matcher(text).find()) {
            return null;
        }
        return text;
    }

    // ==================== 检索与打分（§ 6.3.1 / 6.3.2） ====================

    private Profile loadProfile() {
        try {
            return profileMapper.selectOne(new LambdaQueryWrapper<Profile>().last("LIMIT 1"));
        } catch (Exception e) {
            log.warn("RAG 检索 profile 失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 项目检索：{@code status = 1}，<b>不</b>过滤 {@code highlight}（简历级项目允许被引用）。
     * SQL 只做粗筛（title / subtitle / tech_stack / description 任一命中），排序交给打分。
     */
    List<Scored<Project>> searchProjects(List<String> keywords) {
        QueryWrapper<Project> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.and(w -> {
            for (int i = 0; i < keywords.size(); i++) {
                if (i > 0) {
                    w.or();
                }
                String kw = keywords.get(i);
                w.like("title", kw).or()
                        .like("subtitle", kw).or()
                        .like("tech_stack", kw).or()
                        .like("description", kw);
            }
        });
        wrapper.orderByDesc("create_time");
        wrapper.last("LIMIT " + CANDIDATE_LIMIT);

        List<Project> rows;
        try {
            rows = projectMapper.selectList(wrapper);
        } catch (Exception e) {
            log.warn("RAG 检索 project 失败: {}", e.getMessage());
            return List.of();
        }
        List<Scored<Project>> scored = new ArrayList<>();
        if (rows != null) {
            for (Project project : rows) {
                scored.add(new Scored<>(project, scoreProject(project, keywords)));
            }
        }
        scored.sort(projectComparator());
        return scored.size() > PROJECT_TOP_N ? new ArrayList<>(scored.subList(0, PROJECT_TOP_N)) : scored;
    }

    /**
     * 项目兜底检索：关键词粗筛 0 命中时，按更新时间取最新 {@code PROJECT_TOP_N} 个项目。
     * 仅在问题已经命中「项目类触发词」时调用，不会污染无关问题。
     */
    List<Scored<Project>> searchLatestProjects() {
        QueryWrapper<Project> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.orderByDesc("create_time");
        wrapper.last("LIMIT " + PROJECT_TOP_N);
        List<Project> rows;
        try {
            rows = projectMapper.selectList(wrapper);
        } catch (Exception e) {
            log.warn("RAG 兜底检索 project 失败: {}", e.getMessage());
            return List.of();
        }
        List<Scored<Project>> scored = new ArrayList<>();
        if (rows != null) {
            for (Project project : rows) {
                scored.add(new Scored<>(project, 0));
            }
        }
        return scored;
    }

    /**
     * 文章检索：{@code status = 1}；SQL 粗筛字段 title / summary / tags / content。
     */
    List<Scored<Article>> searchArticles(List<String> keywords) {
        QueryWrapper<Article> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1);
        wrapper.and(w -> {
            for (int i = 0; i < keywords.size(); i++) {
                if (i > 0) {
                    w.or();
                }
                String kw = keywords.get(i);
                w.like("title", kw).or()
                        .like("summary", kw).or()
                        .like("tags", kw).or()
                        .like("content", kw);
            }
        });
        wrapper.orderByDesc("create_time");
        wrapper.last("LIMIT " + CANDIDATE_LIMIT);

        List<Article> rows;
        try {
            rows = articleMapper.selectList(wrapper);
        } catch (Exception e) {
            log.warn("RAG 检索 article 失败: {}", e.getMessage());
            return List.of();
        }
        List<Scored<Article>> scored = new ArrayList<>();
        if (rows != null) {
            for (Article article : rows) {
                scored.add(new Scored<>(article, scoreArticle(article, keywords)));
            }
        }
        scored.sort(articleComparator());
        return scored.size() > ARTICLE_TOP_N ? new ArrayList<>(scored.subList(0, ARTICLE_TOP_N)) : scored;
    }

    /**
     * 项目打分：标题 ×3、副标题 / 技术栈 / 分类（标签类字段）×2、正文 ×1。
     */
    int scoreProject(Project project, List<String> keywords) {
        String title = lower(project.getTitle());
        String subtitle = lower(project.getSubtitle());
        String techStack = lower(project.getTechStack());
        String category = lower(project.getCategory());
        String description = lower(project.getDescription());
        int score = 0;
        for (String keyword : keywords) {
            String kw = keyword.toLowerCase(Locale.ROOT);
            if (title.contains(kw)) {
                score += 3;
            }
            if (subtitle.contains(kw)) {
                score += 2;
            }
            if (techStack.contains(kw)) {
                score += 2;
            }
            if (category.contains(kw)) {
                score += 2;
            }
            if (description.contains(kw)) {
                score += 1;
            }
        }
        return score;
    }

    /**
     * 文章打分：标题 ×3、摘要 / 标签 ×2、正文 ×1。
     */
    int scoreArticle(Article article, List<String> keywords) {
        String title = lower(article.getTitle());
        String summary = lower(article.getSummary());
        String tags = lower(article.getTags());
        String content = lower(article.getContent());
        int score = 0;
        for (String keyword : keywords) {
            String kw = keyword.toLowerCase(Locale.ROOT);
            if (title.contains(kw)) {
                score += 3;
            }
            if (summary.contains(kw)) {
                score += 2;
            }
            if (tags.contains(kw)) {
                score += 2;
            }
            if (content.contains(kw)) {
                score += 1;
            }
        }
        return score;
    }

    private Comparator<Scored<Project>> projectComparator() {
        return Comparator
                .comparingInt((Scored<Project> s) -> s.score()).reversed()
                .thenComparing((Scored<Project> s) -> s.entity().getCreateTime(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing((Scored<Project> s) -> s.entity().getId(),
                        Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private Comparator<Scored<Article>> articleComparator() {
        return Comparator
                .comparingInt((Scored<Article> s) -> s.score()).reversed()
                .thenComparing((Scored<Article> s) -> s.entity().getCreateTime(),
                        Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing((Scored<Article> s) -> s.entity().getId(),
                        Comparator.nullsLast(Comparator.reverseOrder()));
    }

    // ==================== 文本构建（含预算预处理） ====================

    /**
     * profile 整篇：基本信息 + 联系方式 + 简介 + 关注方向 + 三段技术栈 + 教育 / 经历。
     * <p>顺序刻意把「联系方式」放在长篇自述之前，避免自述占满 800 字预算后把邮箱 /
     * GitHub 截断掉。</p>
     */
    String buildProfileText(Profile profile) {
        StringBuilder sb = new StringBuilder();
        sb.append("【个人简介】");
        appendLine(sb, "姓名", profile.getName(), 40);
        appendLine(sb, "职位", profile.getTitle(), 60);
        appendLine(sb, "所在地", profile.getLocation(), 40);
        appendLine(sb, "联系邮箱", profile.getEmail(), 60);
        appendLine(sb, "GitHub", profile.getGithub(), 80);
        appendLine(sb, "简介", stripMarkup(profile.getIntro()), 200);
        appendLine(sb, "站内路径", "/about", 40);
        appendLine(sb, "关于", stripMarkup(profile.getAbout()), 260);
        appendLine(sb, "关注方向", joinList(parseArray(profile.getFocus())), 100);
        appendLine(sb, "技术栈 · 前端", joinList(parseArray(profile.getFrontendStack())), 100);
        appendLine(sb, "技术栈 · 后端", joinList(parseArray(profile.getBackendStack())), 100);
        appendLine(sb, "技术栈 · AI", joinList(parseArray(profile.getAiStack())), 100);
        String education = formatEducation(profile.getEducation());
        if (!education.isEmpty()) {
            sb.append("\n教育背景：").append(truncateBySentence(education, 120));
        }
        String experience = formatExperience(profile.getExperience());
        if (!experience.isEmpty()) {
            sb.append("\n工作经历：").append(truncateBySentence(experience, 160));
        }
        return truncateBySentence(sb.toString().trim(), PROFILE_BUDGET);
    }

    /** 单个项目：标题 + 副标题 + 技术栈 + 正文前 N 字（整体 ≤ 200 字） */
    String buildProjectText(Project project) {
        StringBuilder header = new StringBuilder();
        header.append("【项目】").append(StrUtil.blankToDefault(project.getTitle(), "未命名项目"));
        appendLine(header, "副标题", project.getSubtitle(), 60);
        appendLine(header, "技术栈", flattenTechStack(project.getTechStack()), 80);
        // 站内路径随资料下发：模型只能原样引用，避免它自行推测 ID 写出错链
        if (project.getId() != null) {
            appendLine(header, "站内路径", "/projects/" + project.getId(), 40);
        }
        String description = stripMarkup(project.getDescription());
        int descBudget = Math.max(40, PROJECT_ITEM_BUDGET - header.length() - "\n简介：".length());
        header.append("\n简介：").append(truncateBySentence(description, descBudget));
        return truncateBySentence(header.toString().trim(), PROJECT_ITEM_BUDGET);
    }

    /** 单篇文章：标题 + 摘要 + 正文前 N 字（整体 ≤ 230 字） */
    String buildArticleText(Article article) {
        StringBuilder header = new StringBuilder();
        header.append("【文章】").append(StrUtil.blankToDefault(article.getTitle(), "未命名文章"));
        appendLine(header, "摘要", stripMarkup(article.getSummary()), 80);
        if (StrUtil.isNotBlank(article.getSlug())) {
            appendLine(header, "站内路径", "/blog/" + article.getSlug(), 80);
        }
        String content = stripMarkup(article.getContent());
        int bodyBudget = Math.max(60, ARTICLE_ITEM_BUDGET - header.length() - "\n正文：".length());
        header.append("\n正文：").append(truncateBySentence(content, bodyBudget));
        return truncateBySentence(header.toString().trim(), ARTICLE_ITEM_BUDGET);
    }

    private void appendLine(StringBuilder sb, String label, String value, int budget) {
        if (StrUtil.isBlank(value)) {
            return;
        }
        sb.append("\n").append(label).append("：").append(truncateBySentence(value.trim(), budget));
    }

    private String formatEducation(String json) {
        if (StrUtil.isBlank(json)) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        try {
            JSONArray array = JSONUtil.parseArray(json);
            for (Object item : array) {
                JSONObject obj = (JSONObject) item;
                StringBuilder line = new StringBuilder();
                line.append(StrUtil.blankToDefault(obj.getStr("school"), ""));
                if (StrUtil.isNotBlank(obj.getStr("degree"))) {
                    line.append(" ").append(obj.getStr("degree"));
                }
                if (StrUtil.isNotBlank(obj.getStr("period"))) {
                    line.append("（").append(obj.getStr("period")).append("）");
                }
                if (StrUtil.isNotBlank(obj.getStr("desc"))) {
                    line.append(" ").append(obj.getStr("desc"));
                }
                if (!line.toString().isBlank()) {
                    parts.add(line.toString().trim());
                }
            }
        } catch (Exception e) {
            log.warn("parse education failed: {}", e.getMessage());
            return "";
        }
        return String.join("；", parts);
    }

    private String formatExperience(String json) {
        if (StrUtil.isBlank(json)) {
            return "";
        }
        List<String> parts = new ArrayList<>();
        try {
            JSONArray array = JSONUtil.parseArray(json);
            for (Object item : array) {
                JSONObject obj = (JSONObject) item;
                StringBuilder line = new StringBuilder();
                line.append(StrUtil.blankToDefault(obj.getStr("company"), ""));
                if (StrUtil.isNotBlank(obj.getStr("role"))) {
                    line.append(" ").append(obj.getStr("role"));
                }
                if (StrUtil.isNotBlank(obj.getStr("period"))) {
                    line.append("（").append(obj.getStr("period")).append("）");
                }
                if (StrUtil.isNotBlank(obj.getStr("desc"))) {
                    line.append(" ").append(obj.getStr("desc"));
                }
                if (!line.toString().isBlank()) {
                    parts.add(line.toString().trim());
                }
            }
        } catch (Exception e) {
            log.warn("parse experience failed: {}", e.getMessage());
            return "";
        }
        return String.join("；", parts);
    }

    /** project.techStack 是 JSON 对象：{"frontend":[...],"backend":[...],"ai":[...]} → 扁平字符串 */
    private String flattenTechStack(String json) {
        if (StrUtil.isBlank(json)) {
            return "";
        }
        try {
            JSONObject obj = JSONUtil.parseObj(json);
            List<String> parts = new ArrayList<>();
            for (String key : obj.keySet()) {
                Object value = obj.get(key);
                if (value instanceof JSONArray array) {
                    for (Object item : array) {
                        if (item != null && StrUtil.isNotBlank(String.valueOf(item))) {
                            parts.add(String.valueOf(item));
                        }
                    }
                } else if (value != null && StrUtil.isNotBlank(String.valueOf(value))) {
                    parts.add(String.valueOf(value));
                }
            }
            return String.join("、", parts);
        } catch (Exception e) {
            return stripMarkup(json);
        }
    }

    private List<String> parseArray(String json) {
        if (StrUtil.isBlank(json)) {
            return List.of();
        }
        try {
            return JSONUtil.toList(json, String.class);
        } catch (Exception e) {
            return List.of();
        }
    }

    private String joinList(List<String> list) {
        return list == null || list.isEmpty() ? "" : String.join("、", list);
    }

    // ==================== 引用来源 ====================

    private RagReferenceVO buildProfileReference(Profile profile) {
        RagReferenceVO reference = new RagReferenceVO();
        reference.setType(ROUTE_PROFILE);
        reference.setId(profile.getId());
        reference.setTitle(StrUtil.blankToDefault(profile.getName(), "个人简介"));
        reference.setUrl("/about");
        return reference;
    }

    private RagReferenceVO buildProjectReference(Project project, int score) {
        RagReferenceVO reference = new RagReferenceVO();
        reference.setType(ROUTE_PROJECT);
        reference.setId(project.getId());
        reference.setTitle(StrUtil.blankToDefault(project.getTitle(), "未命名项目"));
        reference.setUrl(project.getId() == null ? "/projects" : "/projects/" + project.getId());
        reference.setScore(score);
        return reference;
    }

    private RagReferenceVO buildArticleReference(Article article, int score) {
        RagReferenceVO reference = new RagReferenceVO();
        reference.setType(ROUTE_ARTICLE);
        reference.setId(article.getId());
        reference.setTitle(StrUtil.blankToDefault(article.getTitle(), "未命名文章"));
        reference.setSlug(article.getSlug());
        String path = StrUtil.isNotBlank(article.getSlug())
                ? article.getSlug()
                : String.valueOf(article.getId());
        reference.setUrl("/blog/" + path);
        reference.setScore(score);
        return reference;
    }

    // ==================== 文本清洗与截断 ====================

    /**
     * 剥离 HTML 标签与 Markdown 语法（§ 6.4 硬规则 5）。
     * <p>刻意保留代码块与行内代码的正文内容，只去标记 —— 代码片段本身可能是有用事实，
     * 是否保留交给预算裁剪决定。</p>
     */
    String stripMarkup(String raw) {
        if (StrUtil.isBlank(raw)) {
            return "";
        }
        String text = raw;
        text = MD_CODE_FENCE.matcher(text).replaceAll(" ");
        text = MD_IMAGE.matcher(text).replaceAll(" ");
        text = MD_LINK.matcher(text).replaceAll("$1");
        text = MD_INLINE_CODE.matcher(text).replaceAll(" ");
        text = HTML_TAG.matcher(text).replaceAll(" ");
        text = MD_HR.matcher(text).replaceAll(" ");
        text = MD_HEADING.matcher(text).replaceAll("");
        text = MD_QUOTE.matcher(text).replaceAll("");
        text = MD_LIST.matcher(text).replaceAll("");
        text = MD_EMPHASIS.matcher(text).replaceAll("");
        text = decodeEntities(text);
        text = BLANKS.matcher(text).replaceAll(" ").trim();
        return text;
    }

    private String decodeEntities(String text) {
        return text.replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&mdash;", "—")
                .replace("&hellip;", "…")
                .replace("&ldquo;", "“")
                .replace("&rdquo;", "”");
    }

    /**
     * 按句截断：优先在 max 之内的最后一个句末标点处收尾；若最近句末标点过于靠前
     * （不足 max 的一半），退化为硬截断，避免只剩半句废话。结果长度恒 ≤ max。
     */
    String truncateBySentence(String raw, int max) {
        if (raw == null) {
            return "";
        }
        String text = raw.trim();
        if (max <= 0) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        String head = text.substring(0, max);
        int cut = -1;
        for (int i = head.length() - 1; i >= 0; i--) {
            char c = head.charAt(i);
            if (c == '。' || c == '！' || c == '？' || c == '；' || c == '!' || c == '?'
                    || c == ';' || c == '\n') {
                cut = i;
                break;
            }
        }
        if (cut >= max / 2) {
            return head.substring(0, cut + 1).trim();
        }
        return head.trim();
    }

    private String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private boolean containsAny(String question, Set<String> triggers) {
        if (question.isEmpty()) {
            return false;
        }
        String lowerQuestion = question.toLowerCase(Locale.ROOT);
        for (String trigger : triggers) {
            if (lowerQuestion.contains(trigger)) {
                return true;
            }
        }
        return false;
    }

    // ==================== 内部数据结构 ====================

    /** 打分中间态 */
    record Scored<T>(T entity, int score) {
    }

    /**
     * 上下文装配器：按「profile → project → article」顺序，同时受「段落预算」与
     * 「全局 2500 字硬上限」约束；后到的内容一旦超预算即被截断或丢弃。
     */
    private final class Assembly {

        private final StringBuilder sb = new StringBuilder();
        private final List<RagReferenceVO> references = new ArrayList<>();
        private final List<String> routes = new ArrayList<>();
        private int remaining = TOTAL_BUDGET;
        private int sectionUsed;
        private int sectionBudget;
        private String currentRoute;

        void startSection(String route, int budget) {
            this.currentRoute = route;
            this.sectionUsed = 0;
            this.sectionBudget = budget;
        }

        void addItem(String text, RagReferenceVO reference, int itemBudget) {
            if (StrUtil.isBlank(text) || remaining <= MIN_ITEM_LENGTH) {
                return;
            }
            int separator = sb.length() == 0 ? 0 : 2;
            int avail = Math.min(Math.min(sectionBudget - sectionUsed, remaining) - separator, itemBudget);
            if (avail <= MIN_ITEM_LENGTH) {
                return;
            }
            String body = truncateBySentence(text, avail);
            if (StrUtil.isBlank(body)) {
                return;
            }
            if (separator > 0) {
                sb.append("\n\n");
                sectionUsed += separator;
                remaining -= separator;
            }
            sb.append(body);
            sectionUsed += body.length();
            remaining -= body.length();
            references.add(reference);
            if (!routes.contains(currentRoute)) {
                routes.add(currentRoute);
            }
        }

        String text() {
            return sb.toString().trim();
        }
    }
}
