package com.fuljack.community.admin.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fuljack.community.admin.dto.UploadQuery;
import com.fuljack.community.admin.service.UploadService;
import com.fuljack.community.admin.vo.UploadFileVO;
import com.fuljack.community.admin.vo.UploadResultVO;
import com.fuljack.community.article.entity.Article;
import com.fuljack.community.article.mapper.ArticleMapper;
import com.fuljack.community.common.BusinessException;
import com.fuljack.community.profile.entity.Profile;
import com.fuljack.community.profile.mapper.ProfileMapper;
import com.fuljack.community.project.entity.Project;
import com.fuljack.community.project.mapper.ProjectMapper;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * 图片本地磁盘存储实现（不使用任何云 OSS）。
 *
 * <p><b>落盘规则</b>：{@code {UPLOAD_DIR}/yyyy/MM/{uuid}.{ext}}，DB 只存
 * {@code /uploads/yyyy/MM/{uuid}.{ext}} 这个相对路径。</p>
 *
 * <p><b>安全四道关</b>：</p>
 * <ol>
 *   <li>扩展名白名单（jpg/jpeg/png/webp/gif，明确禁止 svg，防 XSS）</li>
 *   <li>文件魔数校验，且必须与扩展名家族一致（防 .png 里塞 html/jpeg 之类伪装）</li>
 *   <li>单文件 ≤ 5MB</li>
 *   <li>所有接收路径的入口都把最终绝对路径 normalize 后校验落在 UPLOAD_DIR 内（防目录穿越，
 *       同时显式拒绝 {@code ..} 片段，不回退到「只靠 startsWith 兜底」）</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UploadServiceImpl implements UploadService {

    /** 允许的扩展名（小写）。svg 明确不在名单内：可内嵌脚本，直出即存储型 XSS */
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");

    /** 读文件头判断类型时读取的字节数（webp 需要读到第 12 字节） */
    private static final int HEAD_BYTES = 12;

    /** URL 前缀：统一形态 /uploads/yyyy/MM/{uuid}.{ext} */
    public static final String URL_PREFIX = "/uploads/";

    /** 递归扫描时的最大深度，防止误扫过深层级拖垮接口 */
    private static final int MAX_WALK_DEPTH = 8;

    /** 每页条数上限 */
    private static final long MAX_PAGE_SIZE = 200L;

    private static final DateTimeFormatter MONTH_PATH = DateTimeFormatter.ofPattern("yyyy/MM");
    private static final DateTimeFormatter TIME_TEXT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ProfileMapper profileMapper;
    private final ProjectMapper projectMapper;
    private final ArticleMapper articleMapper;

    /** 图片存储根目录；容器内由 UPLOAD_DIR=/app/uploads 覆盖 */
    @Value("${app.upload.dir:/app/uploads}")
    private String uploadDir;

    /** 单文件大小上限（字节），默认 5MB */
    @Value("${app.upload.max-size:5242880}")
    private long maxSize;

    /**
     * 启动即确保目录存在。失败只告警不阻断启动：本地开发（Windows）未设 UPLOAD_DIR 时
     * 默认路径可能不可写，但不应导致整个应用起不来。
     */
    @PostConstruct
    public void init() {
        Path root = rootPath();
        try {
            Files.createDirectories(root);
            log.info("图片存储根目录就绪：{}（可写={}）", root, Files.isWritable(root));
        } catch (IOException e) {
            log.warn("图片存储根目录创建失败：{}，上传接口将不可用：{}", root, e.getMessage());
        }
    }

    // ================================================================
    // 上传
    // ================================================================

    @Override
    public UploadResultVO uploadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(400, "上传文件为空");
        }
        if (file.getSize() > maxSize) {
            throw new BusinessException(400, "图片大小不能超过 " + humanSize(maxSize));
        }

        String originalName = sanitizeDisplayName(file.getOriginalFilename());
        String ext = resolveExtension(originalName);

        // 魔数校验：Content-Type 与扩展名都是客户端可伪造的，只有文件头是内容真相
        String detected = detectImageType(readHead(file));
        if (detected == null) {
            throw new BusinessException(400, "文件内容不是受支持的图片格式（魔数校验未通过）");
        }
        if (!familyMatches(ext, detected)) {
            throw new BusinessException(400,
                    "扩展名 ." + ext + " 与真实内容（" + detected + "）不一致，已拒绝保存");
        }

        Path root = rootPath();
        String monthDir = LocalDate.now().format(MONTH_PATH);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;

        Path dir = resolveInside(root, monthDir);
        Path target = resolveInside(root, monthDir + "/" + fileName);

        try {
            Files.createDirectories(dir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("图片写入失败：{}", target, e);
            throw new BusinessException(500, "图片保存失败：" + e.getMessage());
        }

        String url = URL_PREFIX + monthDir + "/" + fileName;
        log.info("图片已保存：{} -> {}（{}）", originalName, target, humanSize(file.getSize()));

        UploadResultVO vo = new UploadResultVO();
        vo.setUrl(url);
        vo.setPath(url);
        vo.setName(fileName);
        vo.setOriginalName(originalName);
        vo.setSize(file.getSize());
        vo.setSizeText(humanSize(file.getSize()));
        vo.setDetectedType(detected);
        return vo;
    }

    // ================================================================
    // 列表
    // ================================================================

    @Override
    public IPage<UploadFileVO> list(UploadQuery query) {
        UploadQuery q = query == null ? new UploadQuery() : query;
        long current = q.getCurrent() == null || q.getCurrent() < 1 ? 1L : q.getCurrent();
        long size = q.getSize() == null || q.getSize() < 1 ? 20L : Math.min(q.getSize(), MAX_PAGE_SIZE);

        Path root = rootPath();
        String sub = normalizeRelative(q.getDir(), true);
        Path base = resolveInside(root, sub);

        if (!Files.isDirectory(base)) {
            throw new BusinessException(404, "目录不存在：" + (sub.isEmpty() ? "/" : sub));
        }

        String keyword = q.getKeyword() == null ? "" : q.getKeyword().trim().toLowerCase(Locale.ROOT);
        // 默认递归：图片按 yyyy/MM 分层存放，不递归则根目录恒为空
        boolean recursive = q.getRecursive() == null || q.getRecursive();

        List<Path> candidates = new ArrayList<>();
        try (Stream<Path> stream = recursive
                ? Files.walk(base, MAX_WALK_DEPTH)
                : Files.list(base)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> !isHidden(p))
                    .filter(this::isAllowedImage)
                    .filter(p -> keyword.isEmpty() || p.getFileName().toString().toLowerCase(Locale.ROOT).contains(keyword))
                    .forEach(candidates::add);
        } catch (IOException e) {
            log.error("扫描上传目录失败：{}", base, e);
            throw new BusinessException(500, "扫描目录失败：" + e.getMessage());
        }

        // 最近修改的排前面，方便刚手工拷进去的文件直接出现在第一页
        candidates.sort(Comparator.comparing((Path p) -> lastModifiedOf(p)).reversed());

        Page<UploadFileVO> page = new Page<>(current, size, candidates.size());
        int from = (int) Math.min((current - 1) * size, candidates.size());
        int to = (int) Math.min(from + size, candidates.size());
        List<UploadFileVO> records = new ArrayList<>(to - from);
        for (Path p : candidates.subList(from, to)) {
            records.add(toVO(root, p));
        }
        page.setRecords(records);
        return page;
    }

    // ================================================================
    // 删除
    // ================================================================

    @Override
    public void deleteFile(String path) {
        String rel = normalizeRelative(path, false);
        if (rel.isEmpty()) {
            throw new BusinessException(400, "文件路径不能为空");
        }

        Path root = rootPath();
        Path target = resolveInside(root, rel);
        if (!Files.exists(target) || !Files.isRegularFile(target)) {
            throw new BusinessException(404, "文件不存在：" + URL_PREFIX + rel);
        }

        List<String> refs = findReferences(rel);
        if (!refs.isEmpty()) {
            throw new BusinessException(409,
                    "该图片仍被引用，无法删除：" + String.join("、", refs) + "；请先在管理端解除引用");
        }

        try {
            Files.delete(target);
            log.info("图片已删除：{}", target);
        } catch (IOException e) {
            log.error("图片删除失败：{}", target, e);
            throw new BusinessException(500, "删除失败：" + e.getMessage());
        }
    }

    /**
     * 删除前的引用检查：profile.avatar / project.cover / project.gallery / article.cover。
     *
     * <p>gallery 是 JSON 数组文本，用带引号的片段匹配（{@code "..."}），
     * 避免 {@code a.png} 误命中 {@code aa.png}。</p>
     */
    private List<String> findReferences(String rel) {
        List<String> hits = new ArrayList<>();
        String withPrefix = URL_PREFIX + rel;
        String bare = rel;
        String quotedWithPrefix = "\"" + withPrefix + "\"";
        String quotedBare = "\"" + bare + "\"";

        Long avatarCount = profileMapper.selectCount(new QueryWrapper<Profile>()
                .and(w -> w.eq("avatar", withPrefix).or().eq("avatar", bare)));
        if (avatarCount != null && avatarCount > 0) {
            hits.add("个人资料头像 profile.avatar");
        }

        Long projectCount = projectMapper.selectCount(new QueryWrapper<Project>()
                .and(w -> w.eq("cover", withPrefix).or().eq("cover", bare)
                        .or().like("gallery", quotedWithPrefix)
                        .or().like("gallery", quotedBare)));
        if (projectCount != null && projectCount > 0) {
            hits.add("项目封面/截图 project.cover 或 project.gallery");
        }

        Long articleCount = articleMapper.selectCount(new QueryWrapper<Article>()
                .and(w -> w.eq("cover", withPrefix).or().eq("cover", bare)));
        if (articleCount != null && articleCount > 0) {
            hits.add("文章封面 article.cover");
        }
        return hits;
    }

    // ================================================================
    // 路径与校验工具
    // ================================================================

    /** 存储根目录的规范化绝对路径 */
    private Path rootPath() {
        return Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * 把「相对 UPLOAD_DIR 的路径」解析成绝对路径，并强制校验仍在根目录内。
     * 这是所有接收路径接口的最后一道闸：即使 normalize 前有 {@code ../}，这里也会拦下。
     */
    private Path resolveInside(Path root, String relative) {
        Path resolved = relative == null || relative.isEmpty()
                ? root
                : root.resolve(relative).normalize();
        if (!resolved.startsWith(root)) {
            throw new BusinessException(400, "非法路径：超出上传目录范围");
        }
        return resolved;
    }

    /**
     * 规范化相对路径：统一分隔符、去掉前导 {@code /}、去掉 {@code /uploads/} 前缀，
     * 并显式拒绝 {@code ..} / {@code .} 片段、盘符、scheme。
     *
     * @param allowEmpty 是否允许空路径（列根目录时为 true）
     */
    private String normalizeRelative(String raw, boolean allowEmpty) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim().replace('\\', '/');
        if (s.isEmpty()) {
            return "";
        }
        if (s.contains("://")) {
            throw new BusinessException(400, "只接受相对路径，不接受完整 URL：" + raw);
        }
        if (s.length() >= 2 && s.charAt(1) == ':') {
            throw new BusinessException(400, "只接受相对路径，不接受绝对路径：" + raw);
        }
        while (s.startsWith("/")) {
            s = s.substring(1);
        }
        if (s.startsWith("uploads/")) {
            s = s.substring("uploads/".length());
        }
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.isEmpty()) {
            if (allowEmpty) {
                return "";
            }
            throw new BusinessException(400, "文件路径不能为空");
        }
        for (String seg : s.split("/")) {
            if (seg.isEmpty() || ".".equals(seg) || "..".equals(seg)) {
                throw new BusinessException(400, "非法路径片段：" + raw);
            }
        }
        return s;
    }

    /** 原始文件名的展示净化：只取最后一段，去掉控制字符 */
    private static String sanitizeDisplayName(String original) {
        if (original == null || original.isBlank()) {
            return "unnamed";
        }
        String name = original.replace('\\', '/');
        int slash = name.lastIndexOf('/');
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replaceAll("[\\p{Cntrl}]", "").trim();
        return name.isEmpty() ? "unnamed" : name;
    }

    /** 解析扩展名并做白名单校验（生成落盘名时只用扩展名，不用原文件名） */
    private static String resolveExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            throw new BusinessException(400, "文件缺少扩展名，仅支持 " + String.join("/", ALLOWED_EXT));
        }
        String ext = fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXT.contains(ext)) {
            throw new BusinessException(400,
                    "不支持的图片格式 ." + ext + "，仅支持 jpg/jpeg/png/webp/gif（svg 已禁用）");
        }
        return ext;
    }

    private static byte[] readHead(MultipartFile file) {
        byte[] head = new byte[HEAD_BYTES];
        try (InputStream in = file.getInputStream()) {
            int read = in.readNBytes(head, 0, HEAD_BYTES);
            if (read < HEAD_BYTES) {
                byte[] part = new byte[Math.max(read, 0)];
                System.arraycopy(head, 0, part, 0, part.length);
                return part;
            }
            return head;
        } catch (IOException e) {
            throw new BusinessException(400, "读取上传内容失败：" + e.getMessage());
        }
    }

    /** 按文件头判定真实图片类型；不认识的返回 null */
    private static String detectImageType(byte[] h) {
        // JPEG: FF D8 FF
        if (h.length >= 3
                && (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF) {
            return "jpeg";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (h.length >= 8
                && (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G'
                && (h[4] & 0xFF) == 0x0D && (h[5] & 0xFF) == 0x0A
                && (h[6] & 0xFF) == 0x1A && (h[7] & 0xFF) == 0x0A) {
            return "png";
        }
        // GIF: GIF87a / GIF89a
        if (h.length >= 6
                && h[0] == 'G' && h[1] == 'I' && h[2] == 'F' && h[3] == '8'
                && (h[4] == '7' || h[4] == '9') && h[5] == 'a') {
            return "gif";
        }
        // WEBP: RIFF....WEBP
        if (h.length >= 12
                && h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P') {
            return "webp";
        }
        return null;
    }

    /** 扩展名与魔数家族是否一致（jpg 与 jpeg 同族） */
    private static boolean familyMatches(String ext, String detected) {
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            return "jpeg".equals(detected);
        }
        return ext.equals(detected);
    }

    private static boolean isHidden(Path p) {
        try {
            return Files.isHidden(p) || p.getFileName().toString().startsWith(".");
        } catch (IOException e) {
            return true;
        }
    }

    /** 列表只暴露图片，避免把误拷进来的任意文件当静态资源列出 */
    private boolean isAllowedImage(Path p) {
        String name = p.getFileName().toString();
        int dot = name.lastIndexOf('.');
        if (dot < 0) {
            return false;
        }
        return ALLOWED_EXT.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    private UploadFileVO toVO(Path root, Path file) {
        String rel = root.relativize(file).toString().replace('\\', '/');
        int slash = rel.lastIndexOf('/');
        long bytes;
        try {
            bytes = Files.size(file);
        } catch (IOException e) {
            bytes = 0L;
        }

        UploadFileVO vo = new UploadFileVO();
        vo.setName(file.getFileName().toString());
        vo.setPath(URL_PREFIX + rel);
        vo.setDir(slash < 0 ? "" : rel.substring(0, slash));
        vo.setSize(bytes);
        vo.setSizeText(humanSize(bytes));
        vo.setLastModified(lastModifiedOf(file));
        return vo;
    }

    private LocalDateTime lastModifiedTime(Path file) {
        try {
            return Files.getLastModifiedTime(file).toInstant()
                    .atZone(ZoneId.systemDefault()).toLocalDateTime();
        } catch (IOException e) {
            return LocalDateTime.MIN;
        }
    }

    private String lastModifiedOf(Path file) {
        LocalDateTime t = lastModifiedTime(file);
        return LocalDateTime.MIN.equals(t) ? "" : t.format(TIME_TEXT);
    }

    private static String humanSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double kb = bytes / 1024.0;
        if (kb < 1024) {
            return String.format(Locale.ROOT, "%.1f KB", kb);
        }
        return String.format(Locale.ROOT, "%.2f MB", kb / 1024.0);
    }
}
