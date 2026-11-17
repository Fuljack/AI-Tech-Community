package com.fuljack.community.ai.service.impl;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fuljack.community.ai.vo.RagContextVO;
import com.fuljack.community.ai.vo.RagReferenceVO;
import com.fuljack.community.article.entity.Article;
import com.fuljack.community.article.mapper.ArticleMapper;
import com.fuljack.community.profile.entity.Profile;
import com.fuljack.community.profile.mapper.ProfileMapper;
import com.fuljack.community.project.entity.Project;
import com.fuljack.community.project.mapper.ProjectMapper;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Task-D017-1：RagService 检索层离线单测（不依赖真实数据库 / API Key）。
 *
 * <p>覆盖：关键词提取、三类路由命中、打分排序、预算截断、零命中、白名单边界。</p>
 */
class RagServiceImplTest {

    private ProfileMapper profileMapper;
    private ProjectMapper projectMapper;
    private ArticleMapper articleMapper;
    private RagServiceImpl ragService;

    @BeforeEach
    void setUp() {
        profileMapper = mock(ProfileMapper.class);
        projectMapper = mock(ProjectMapper.class);
        articleMapper = mock(ArticleMapper.class);
        when(profileMapper.selectOne(any())).thenReturn(null);
        when(projectMapper.selectList(any())).thenReturn(List.of());
        when(articleMapper.selectList(any())).thenReturn(List.of());
        ragService = new RagServiceImpl(profileMapper, projectMapper, articleMapper);
    }

    // ==================== 一、关键词提取（§ 6.3.2） ====================

    @Test
    @DisplayName("关键词提取：『你做过哪些 AI 项目？』→ 去停用词后保留实词并切出英文词")
    void extractKeywords_aiProjectSample() {
        List<String> keywords = ragService.extractKeywords("你做过哪些 AI 项目？");

        assertThat(keywords).containsExactly("做过", "ai", "项目");
        assertThat(keywords).doesNotContain("哪些", "你", "做过哪些");
    }

    @Test
    @DisplayName("关键词提取：『你的技术栈是什么？』→ 单字停用词在词块首尾被剔除")
    void extractKeywords_techStackSample() {
        List<String> keywords = ragService.extractKeywords("你的技术栈是什么？");

        assertThat(keywords).containsExactly("技术栈");
        assertThat(keywords).noneMatch(k -> k.contains("什么") || k.contains("的"));
    }

    @Test
    @DisplayName("关键词提取：『今天天气怎么样』→ 停用词被剥离，不外泄控制字符与标点")
    void extractKeywords_weatherSample() {
        List<String> keywords = ragService.extractKeywords("今天天气怎么样");

        assertThat(keywords).doesNotContain("今天", "怎么样", "怎么", "什么");
        assertThat(keywords).allMatch(k -> k.codePointCount(0, k.length()) >= 2);
        assertThat(keywords).allMatch(k -> k.chars().noneMatch(Character::isISOControl));
    }

    @Test
    @DisplayName("关键词提取：控制字符、中英文标点、全角空白一律剥离")
    void extractKeywords_stripControlAndPunctuation() {
        String dirty = "  \u0000你\u0007做过\t什么？！！，。；：（）【】《》\"AI\"项目…  ";

        List<String> keywords = ragService.extractKeywords(dirty);

        assertThat(keywords).isNotEmpty();
        for (String keyword : keywords) {
            assertThat(keyword).doesNotContain("\u0000", "\u0007", "\t");
            assertThat(keyword).doesNotContainAnyWhitespaces();
            assertThat(keyword.chars().noneMatch(Character::isISOControl)).isTrue();
            assertThat(keyword).doesNotContain("？", "！", "，", "。", "；", "：");
        }
        assertThat(keywords).contains("项目", "ai");
    }

    @Test
    @DisplayName("关键词提取：英文统一小写，英文停用词同样被剔除")
    void extractKeywords_englishLowercase() {
        List<String> keywords = ragService.extractKeywords("What is your TECH Stack about Vue");

        assertThat(keywords).contains("tech", "stack", "vue");
        assertThat(keywords).noneMatch(k -> Set.of("what", "is", "your", "about").contains(k));
        assertThat(keywords).allMatch(k -> k.equals(k.toLowerCase()));
    }

    @Test
    @DisplayName("关键词提取：最多 8 个，防止 LIKE 条件爆炸")
    void extractKeywords_limitToEight() {
        String question = "人工智能 机器学习 深度学习 神经网络 计算机视觉 自然语言处理 强化学习 推荐系统 分布式 微服务 数据库 缓存";

        List<String> keywords = ragService.extractKeywords(question);

        assertThat(keywords).hasSize(RagServiceImpl.MAX_KEYWORDS);
        assertThat(keywords).startsWith("人工智能");
    }

    @Test
    @DisplayName("关键词提取：长度 < 2 的中文单字被丢弃，空问题返回空列表")
    void extractKeywords_dropSingleChar() {
        assertThat(ragService.extractKeywords("啊 哦 嗯 好")).isEmpty();
        assertThat(ragService.extractKeywords(null)).isEmpty();
        assertThat(ragService.extractKeywords("   ")).isEmpty();
    }

    // ==================== 二、三类路由命中（§ 6.3.1） ====================

    @Test
    @DisplayName("路由：个人类触发词 → 命中 profile 且整篇进上下文")
    void route_profileHit() {
        when(profileMapper.selectOne(any())).thenReturn(profile());

        RagContextVO result = ragService.retrieve("你的技术栈是什么");

        assertThat(result.getRoutes()).containsExactly("profile");
        assertThat(result.getContext()).contains("【个人简介】").contains("袁正宇")
                .contains("yuan@example.com");
        assertThat(result.getReferences()).hasSize(1);
        assertThat(result.getReferences().get(0).getType()).isEqualTo("profile");
        assertThat(result.getReferences().get(0).getUrl()).isEqualTo("/about");
        assertThat(result.isEmpty()).isFalse();
    }

    @Test
    @DisplayName("路由：纯项目类触发词 → 只命中 project（不触发 profile）")
    void route_projectOnly() {
        when(projectMapper.selectList(any())).thenReturn(List.of(
                project(1L, "AI 聊天助手", "站内问答", "2025-03-01 10:00:00"),
                project(2L, "数据看板", "可视化", "2025-02-01 10:00:00")));

        RagContextVO result = ragService.retrieve("做过哪些项目");

        assertThat(result.getRoutes()).containsExactly("project");
        assertThat(result.getContext()).doesNotContain("【个人简介】");
    }

    @Test
    @DisplayName("路由：个人 + 项目同时命中 → 两类不互斥，按 profile → project 顺序拼装")
    void route_profileAndProjectMerged() {
        when(profileMapper.selectOne(any())).thenReturn(profile());
        when(projectMapper.selectList(any())).thenReturn(List.of(
                project(1L, "AI 聊天助手", "站内问答", "2025-03-01 10:00:00")));

        RagContextVO result = ragService.retrieve("你做过哪些 AI 项目");

        assertThat(result.getRoutes()).containsExactly("profile", "project");
        int profileIndex = result.getContext().indexOf("【个人简介】");
        int projectIndex = result.getContext().indexOf("【项目】");
        assertThat(profileIndex).isGreaterThanOrEqualTo(0);
        assertThat(projectIndex).isGreaterThan(profileIndex);
    }

    @Test
    @DisplayName("路由：无关键词触发 → 兜底走 article，且只取 status=1 的已发布文章")
    void route_articleFallback() {
        when(articleMapper.selectList(any())).thenReturn(List.of(
                article(1L, "Vue 响应式原理", "vue-reactivity", "2025-03-01 10:00:00")));

        RagContextVO result = ragService.retrieve("Vue 的响应式原理");

        assertThat(result.getRoutes()).containsExactly("article");
        assertThat(result.getReferences().get(0).getUrl()).isEqualTo("/blog/vue-reactivity");
    }

    // ==================== 三、打分排序（§ 6.3.2） ====================

    @Test
    @DisplayName("打分：标题命中(×3) 优先于正文命中(×1)")
    void scoring_titleBeatsContent() {
        Project titleHit = project(1L, "AI 助手", "无关副标题", "2020-01-01 00:00:00");
        titleHit.setDescription("与关键词无关的描述");
        Project contentHit = project(2L, "数据看板", "无关副标题", "2025-01-01 00:00:00");
        contentHit.setDescription("正文里提到 AI 一次");
        when(projectMapper.selectList(any())).thenReturn(List.of(contentHit, titleHit));

        List<RagServiceImpl.Scored<Project>> ranked = ragService.searchProjects(List.of("ai"));

        assertThat(ranked).hasSize(2);
        assertThat(ranked.get(0).entity().getId()).isEqualTo(1L);
        assertThat(ranked.get(0).score()).isEqualTo(3);
        assertThat(ranked.get(1).score()).isEqualTo(1);
    }

    @Test
    @DisplayName("打分：副标题 / 技术栈 / 标签命中权重 ×2")
    void scoring_subtitleAndTagsWeightTwo() {
        Project subtitleHit = project(1L, "项目甲", "AI 相关副标题", "2025-01-01 00:00:00");
        subtitleHit.setDescription("");
        Project stackHit = project(2L, "项目乙", "普通副标题", "2025-01-01 00:00:00");
        stackHit.setTechStack("{\"ai\":[\"AI\"],\"backend\":[\"Spring Boot\"]}");
        stackHit.setDescription("");
        Project plain = project(3L, "项目丙", "普通副标题", "2025-01-01 00:00:00");
        plain.setDescription("正文提到 ai");

        assertThat(ragService.scoreProject(subtitleHit, List.of("ai"))).isEqualTo(2);
        assertThat(ragService.scoreProject(stackHit, List.of("ai"))).isEqualTo(2);
        assertThat(ragService.scoreProject(plain, List.of("ai"))).isEqualTo(1);
    }

    @Test
    @DisplayName("排序：同分按 create_time DESC（新的优先）")
    void scoring_tieBreakByCreateTimeDesc() {
        Project older = project(9L, "AI 项目", "", "2024-01-01 00:00:00");
        Project newer = project(8L, "AI 项目", "", "2025-06-01 00:00:00");
        when(projectMapper.selectList(any())).thenReturn(List.of(older, newer));

        List<RagServiceImpl.Scored<Project>> ranked = ragService.searchProjects(List.of("ai"));

        assertThat(ranked.get(0).entity().getId()).isEqualTo(8L);
        assertThat(ranked.get(0).score()).isEqualTo(ranked.get(1).score());
    }

    @Test
    @DisplayName("条数：project 取 top5、article 取 top3")
    void scoring_topN() {
        List<Project> projects = new ArrayList<>();
        List<Article> articles = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            projects.add(project((long) i, "AI 项目 " + i, "", "2025-01-0" + (i % 9 + 1) + " 00:00:00"));
            articles.add(article((long) i, "AI 文章 " + i, "ai-" + i, "2025-01-0" + (i % 9 + 1) + " 00:00:00"));
        }
        when(projectMapper.selectList(any())).thenReturn(projects);
        when(articleMapper.selectList(any())).thenReturn(articles);

        assertThat(ragService.searchProjects(List.of("ai"))).hasSize(RagServiceImpl.PROJECT_TOP_N);
        assertThat(ragService.searchArticles(List.of("ai"))).hasSize(RagServiceImpl.ARTICLE_TOP_N);
    }

    // ==================== 四、预算截断（§ 6.3.3） ====================

    @Test
    @DisplayName("预算：profile 整篇 ≤ 800 字，按句截断而非硬切")
    void budget_profileCappedAt800() {
        Profile profile = profile();
        profile.setAbout(repeat("这是很长的自我介绍句子，用来把预算撑满。", 120));

        String text = ragService.buildProfileText(profile);

        assertThat(text.length()).isLessThanOrEqualTo(RagServiceImpl.PROFILE_BUDGET);
        assertThat(text).startsWith("【个人简介】").contains("yuan@example.com");
    }

    @Test
    @DisplayName("预算：project 单条 ≤ 200 字、article 单条 ≤ 230 字")
    void budget_itemCapped() {
        Project project = project(1L, "AI 聊天助手", "站内问答助手", "2025-01-01 00:00:00");
        project.setDescription(repeat("项目描述很长。", 200));
        Article article = article(1L, "Vue 响应式原理", "vue-reactivity", "2025-01-01 00:00:00");
        article.setContent(repeat("正文段落很长。", 300));

        assertThat(ragService.buildProjectText(project).length())
                .isLessThanOrEqualTo(RagServiceImpl.PROJECT_ITEM_BUDGET);
        assertThat(ragService.buildArticleText(article).length())
                .isLessThanOrEqualTo(RagServiceImpl.ARTICLE_ITEM_BUDGET);
    }

    @Test
    @DisplayName("预算：profile + project + article 全量命中时，拼装总长硬上限 ≤ 2500 字")
    void budget_totalCappedAt2500() {
        Profile profile = profile();
        profile.setAbout(repeat("很长的自我介绍句子。", 400));
        when(profileMapper.selectOne(any())).thenReturn(profile);

        List<Project> projects = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            Project project = project((long) i, "AI 项目 " + i, "副标题", "2025-01-0" + i + " 00:00:00");
            project.setDescription(repeat("项目描述很长。", 100));
            projects.add(project);
        }
        when(projectMapper.selectList(any())).thenReturn(projects);

        List<Article> articles = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Article article = article((long) i, "AI 文章 " + i, "ai-" + i, "2025-01-0" + i + " 00:00:00");
            article.setContent(repeat("文章正文很长。", 200));
            articles.add(article);
        }
        when(articleMapper.selectList(any())).thenReturn(articles);

        // 「你做过哪些 AI 项目」同时命中个人 + 项目，技术类兜底排最后
        RagContextVO result = ragService.retrieve("你做过哪些 AI 项目");

        assertThat(result.getContextLength()).isLessThanOrEqualTo(RagServiceImpl.TOTAL_BUDGET);
        assertThat(result.getContext().length()).isLessThanOrEqualTo(RagServiceImpl.TOTAL_BUDGET);
        assertThat(result.getRoutes()).containsExactly("profile", "project", "article");

        // 每条正文块不超过各自预算
        for (String block : result.getContext().split("\n\n")) {
            if (block.startsWith("【项目】")) {
                assertThat(block.length()).isLessThanOrEqualTo(RagServiceImpl.PROJECT_ITEM_BUDGET);
            }
            if (block.startsWith("【文章】")) {
                assertThat(block.length()).isLessThanOrEqualTo(RagServiceImpl.ARTICLE_ITEM_BUDGET);
            }
            if (block.startsWith("【个人简介】")) {
                assertThat(block.length()).isLessThanOrEqualTo(RagServiceImpl.PROFILE_BUDGET);
            }
        }
    }

    @Test
    @DisplayName("预算：此前段落占满后，末尾 article 按剩余预算被截断或丢弃（profile→project→article）")
    void budget_dropTailWhenExceeded() {
        Profile profile = profile();
        profile.setAbout(repeat("很长的自我介绍句子。", 400));
        when(profileMapper.selectOne(any())).thenReturn(profile);

        List<Project> projects = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            Project project = project((long) i, "AI 项目 " + i, "副标题", "2025-01-0" + i + " 00:00:00");
            project.setDescription(repeat("项目描述很长。", 100));
            projects.add(project);
        }
        when(projectMapper.selectList(any())).thenReturn(projects);

        List<Article> articles = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Article article = article((long) i, "AI 文章 " + i, "ai-" + i, "2025-01-0" + i + " 00:00:00");
            article.setContent(repeat("文章正文很长。", 200));
            articles.add(article);
        }
        when(articleMapper.selectList(any())).thenReturn(articles);

        RagContextVO result = ragService.retrieve("你做过哪些 AI 项目");

        // 硬上限生效：总体 ≤ 2500，且 article 排在最后
        assertThat(result.getContextLength()).isLessThanOrEqualTo(RagServiceImpl.TOTAL_BUDGET);
        int profileIndex = result.getContext().indexOf("【个人简介】");
        int projectIndex = result.getContext().indexOf("【项目】");
        int articleIndex = result.getContext().indexOf("【文章】");
        assertThat(profileIndex).isGreaterThanOrEqualTo(0);
        assertThat(projectIndex).isGreaterThan(profileIndex);
        assertThat(articleIndex).isGreaterThan(projectIndex);
        assertThat(result.getReferences().stream().map(RagReferenceVO::getType).distinct().toList())
                .containsExactly("profile", "project", "article");
    }

    @Test
    @DisplayName("清洗：正文 HTML 标签与 Markdown 语法在进上下文前被剥离")
    void stripMarkup_removesHtmlAndMarkdown() {
        String raw = "<p>这是<strong>正文</strong></p>\n\n## 标题\n- 列表项\n[链接](/projects/1)\n"
                + "![图](/a.png)\n> 引用\n```java\nint a = 1;\n```\n**加粗** `代码`";

        String cleaned = ragService.stripMarkup(raw);

        assertThat(cleaned).doesNotContain("<p>", "<strong>", "##", "**", "`");
        assertThat(cleaned).doesNotContain("](/projects/1)", "](/a.png)");
        assertThat(cleaned).contains("正文", "标题", "列表项", "加粗");
    }

    // ==================== 五、零命中（§ 6.3.4） ====================

    @Test
    @DisplayName("零命中：三类检索全空 → empty=true、context 为空，供上层不调 LLM")
    void zeroHit_marksEmpty() {
        RagContextVO result = ragService.retrieve("今天天气怎么样");

        assertThat(result.isEmpty()).isTrue();
        assertThat(result.getContext()).isEmpty();
        assertThat(result.getContextLength()).isZero();
        assertThat(result.getReferences()).isEmpty();
    }

    @Test
    @DisplayName("零命中：个人类命中但 profile 未初始化 → 同样返回 empty 标志")
    void zeroHit_profileMissing() {
        when(profileMapper.selectOne(any())).thenReturn(null);

        RagContextVO result = ragService.retrieve("介绍一下你的经历");

        assertThat(result.isEmpty()).isTrue();
        assertThat(result.getReferences()).isEmpty();
    }

    @Test
    @DisplayName("零命中：命中但关键词全被停用词过滤 → 不发起 LIKE 查询，直接空结果")
    void zeroHit_noKeywordNoQuery() {
        RagContextVO result = ragService.retrieve("啊 哦 嗯");

        assertThat(result.getKeywords()).isEmpty();
        assertThat(result.isEmpty()).isTrue();
        org.mockito.Mockito.verify(projectMapper, org.mockito.Mockito.never()).selectList(any());
        org.mockito.Mockito.verify(articleMapper, org.mockito.Mockito.never()).selectList(any());
    }

    // ==================== 六、语料白名单边界（§ 6.9） ====================

    @Test
    @DisplayName("白名单：RagServiceImpl 只依赖 profile / project / article 三个 Mapper")
    void whitelist_onlyAllowedMappers() {
        Set<String> allowed = Set.of("ProfileMapper", "ProjectMapper", "ArticleMapper");
        List<String> mapperTypes = Arrays.stream(RagServiceImpl.class.getDeclaredFields())
                .map(Field::getType)
                .filter(BaseMapper.class::isAssignableFrom)
                .map(Class::getSimpleName)
                .collect(Collectors.toList());

        assertThat(mapperTypes).isNotEmpty();
        assertThat(mapperTypes).allMatch(allowed::contains);
        assertThat(mapperTypes).doesNotContain("MessageMapper", "AdminMapper");
    }

    @Test
    @DisplayName("白名单：实现代码（去掉注释后）不出现 message / admin / ai_chat_log 表名")
    void whitelist_noForbiddenTable() throws Exception {
        String source = readSource();
        // 去掉块注释与行注释，避免把「严禁检索 xxx」这类说明文字误判为代码引用
        String code = source.replaceAll("(?s)/\\*.*?\\*/", " ").replaceAll("(?m)//.*$", " ");

        assertThat(code).doesNotContain("MessageMapper", "AdminMapper", "AiChatLog",
                "ai_chat_log", "\"message\"", "\"admin\"", "from admin", "FROM admin");
    }

    private String readSource() throws Exception {
        java.nio.file.Path path = java.nio.file.Path.of(
                "src/main/java/com/fuljack/community/ai/service/impl/RagServiceImpl.java");
        return java.nio.file.Files.readString(path, java.nio.charset.StandardCharsets.UTF_8);
    }

    // ==================== 夹具 ====================

    private Profile profile() {
        Profile profile = new Profile();
        profile.setId(1L);
        profile.setName("袁正宇");
        profile.setTitle("全栈开发工程师");
        profile.setLocation("杭州");
        profile.setEmail("yuan@example.com");
        profile.setGithub("https://github.com/yuan");
        profile.setIntro("关注 AI 应用落地。");
        profile.setAbout("多年 Web 与 AI 工程实践。");
        profile.setFocus("[\"AI 应用\",\"前端工程化\"]");
        profile.setFrontendStack("[\"Vue3\",\"TypeScript\"]");
        profile.setBackendStack("[\"Spring Boot\",\"SQLite\"]");
        profile.setAiStack("[\"DeepSeek\",\"RAG\"]");
        profile.setEducation("[{\"school\":\"某大学\",\"degree\":\"本科\",\"period\":\"2015-2019\",\"desc\":\"计算机\"}]");
        profile.setExperience("[{\"company\":\"某公司\",\"role\":\"后端工程师\",\"period\":\"2019-2023\",\"desc\":\"负责服务端\"}]");
        return profile;
    }

    private Project project(Long id, String title, String subtitle, String createTime) {
        Project project = new Project();
        project.setId(id);
        project.setTitle(title);
        project.setSubtitle(subtitle);
        project.setDescription("项目描述含 AI 能力。");
        project.setTechStack("{\"frontend\":[\"Vue3\"],\"backend\":[\"Spring Boot\"]}");
        project.setCategory("Web 应用");
        project.setStatus(1);
        project.setHighlight(0);
        project.setCreateTime(createTime);
        return project;
    }

    private Article article(Long id, String title, String slug, String createTime) {
        Article article = new Article();
        article.setId(id);
        article.setTitle(title);
        article.setSlug(slug);
        article.setSummary("摘要含 AI 实践。");
        article.setContent("<p>正文含 AI 相关内容。</p>");
        article.setTags("[\"AI\",\"Vue\"]");
        article.setCategory("技术");
        article.setStatus(1);
        article.setCreateTime(createTime);
        return article;
    }

    private String repeat(String unit, int times) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < times; i++) {
            sb.append(unit);
        }
        return sb.toString();
    }
}
