package com.fuljack.community.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fuljack.community.infra.config.SwaggerConfig;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * OpenAPI 契约导出（P1-⑥）。
 *
 * <p>目的：让「后端接口」这件事变成仓库里可审阅、可比对的产物
 * {@code docs/openapi/openapi.json}，前端类型（openapi-typescript）与 CI 的
 * 契约漂移检测都以它为准。契约由 {@code mvn verify} 自动生成，不需要手工导出。</p>
 *
 * <p>三条硬约束（对应验收条件）：</p>
 * <ol>
 *   <li><b>不依赖外部服务</b>：数据库用 H2 内存库（MySQL 兼容模式）跑生产同一份迁移脚本，
 *       用完即弃；Redis 是惰性连接（本用例不触发），LLM 显式关闭（{@code llm.enabled=false}），
 *       因此无需 MySQL / Redis / LLM 可用即可生成契约。</li>
 *   <li><b>不启动生产 profile</b>：不设置任何 profile，走默认（dev 语义）配置，
 *       {@code springdoc.api-docs.enabled} 在此显式置 true，避免被 prod 覆盖影响。</li>
 *   <li><b>确定性</b>：{@code springdoc.writer-with-order-by-keys=true} 让 JSON 对象的键
 *       按字母序输出，同一份代码连续生成两次字节一致，不产生无意义的 diff 噪音。</li>
 * </ol>
 *
 * <p>注意：本用例会直接改写仓库内的契约文件（这是设计意图）。CI 在 {@code mvn -B verify}
 * 之后用 {@code git status --porcelain -- docs/openapi/openapi.json} 判断契约是否与代码一致，
 * 有变更（含新增未提交）即失败。</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    /** 契约文件相对仓库根目录的位置。 */
    private static final String CONTRACT_PATH_IN_REPO = "docs/openapi/openapi.json";

    /**
     * 契约生成的临时库。
     *
     * <p>迁库（SQLite → MySQL）前这里是一个落在 {@code target/} 下的 SQLite 文件，
     * 现在改为 <b>H2 内存库 + MySQL 兼容模式</b>：</p>
     * <ul>
     *   <li>不能连真实 MySQL：CI 上没有数据库服务，本地 MySQL84 是他人实例（禁止启动/连接）；</li>
     *   <li>不能再用 SQLite：生产脚本已是 MySQL 方言（ENGINE / COLLATE / 表达式默认值），SQLite 执行不了；</li>
     *   <li>内存库天然「每次从空库开始」，省掉了旧版手工删 {@code .db/-wal/-shm} 残留的步骤。</li>
     * </ul>
     *
     * <p>{@code MODE=MySQL} 让 H2 接受 MySQL 的 DDL 子句，因此 {@code mvn verify} 执行的
     * 就是生产同一份 {@code db/migration/V1__baseline.sql}，
     * 「迁移脚本本身是否可执行」这件事始终被验证，而不是另维护一份测试专用 schema。</p>
     */
    private static final String H2_URL =
            "jdbc:h2:mem:openapi_contract;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Autowired
    private MockMvc mockMvc;

    @DynamicPropertySource
    static void isolateEnvironment(DynamicPropertyRegistry registry) {
        // 数据源整体接管为 H2 内存库：application.yml 里的 MySQL 连接信息被这里覆盖，
        // 因此本用例既不依赖 MySQL 实例，也不会误连生产库。
        registry.add("spring.datasource.url", () -> H2_URL);
        registry.add("spring.datasource.driver-class-name", () -> "org.h2.Driver");
        registry.add("spring.datasource.username", () -> "sa");
        registry.add("spring.datasource.password", () -> "");
        registry.add("app.upload.dir",
                () -> Paths.get("target", "openapi-contract-uploads").toAbsolutePath().toString());
        // 契约生成只做 Bean 扫描与序列化，不需要真实 AI 能力
        registry.add("llm.enabled", () -> "false");
        registry.add("springdoc.api-docs.enabled", () -> "true");
        registry.add("springdoc.writer-with-order-by-keys", () -> "true");
        registry.add("logging.level.root", () -> "WARN");
        registry.add("logging.level.com.fuljack.community", () -> "WARN");
    }

    @Test
    void exportsOpenApiContractToRepository() throws Exception {
        MvcResult result = mockMvc.perform(get("/v3/api-docs").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andReturn();

        String body = readContractBody(result);
        assertTrue(body != null && body.contains("\"openapi\""),
                "响应不是 OpenAPI 文档，实际内容前 200 字符：" + snippet(body));

        JsonNode root = OBJECT_MAPPER.readTree(body);
        assertTrue(root.path("paths").size() > 0,
                "导出的契约不包含任何接口路径，说明 controller 未被扫描到，拒绝写入空契约");

        // 统一换行符并保证以单个换行结尾：Windows 本地与 Linux CI 生成的字节必须一致。
        // 同时按默认 pretty printer 缩进输出，保证入库的 JSON 可审阅（键顺序由
        // springdoc.writer-with-order-by-keys 固定，数组顺序由 SwaggerConfig 的
        // OpenApiCustomizer 固定，因此格式化不会引入不确定的 diff）。
        String content = OBJECT_MAPPER.writerWithDefaultPrettyPrinter()
                .writeValueAsString(OBJECT_MAPPER.readTree(body))
                .replace("\r\n", "\n");
        if (!content.endsWith("\n")) {
            content = content + "\n";
        }

        Path target = resolveContractFile();
        Files.createDirectories(target.getParent());
        Files.write(target, content.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 定位仓库根目录下的契约文件：从 {@code user.dir} 向上查找第一个含 {@code docs} 目录的祖先。
     * surefire 的 {@code user.dir} 是 backend 模块目录，IDE 直接运行则是 backend 或仓库根，两种都能命中。
     */
    private static Path resolveContractFile() {
        Path dir = Paths.get(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null) {
            if (Files.isDirectory(dir.resolve("docs"))) {
                return dir.resolve(CONTRACT_PATH_IN_REPO);
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException(
                "未能从 " + System.getProperty("user.dir") + " 向上定位到含 docs 目录的仓库根，无法写入契约");
    }

    /**
     * 取出契约正文。
     *
     * <p>springdoc 的 api-docs 端点返回值在 MockMvc 环境下可能被 Jackson 当成 {@code byte[]}
     * 编成 Base64 字符串（真实 HTTP 请求下 Content-Type 与转换器协商结果不同，返回的是原始
     * JSON）。这里两种形态都接受：先判首字符是否为 <code>{</code>，否则按 Base64 还原 UTF-8。</p>
     */
    private static String readContractBody(MvcResult result) throws Exception {
        byte[] raw = result.getResponse().getContentAsByteArray();
        String text = new String(raw, StandardCharsets.UTF_8).trim();
        if (text.startsWith("{")) {
            return text;
        }
        if (text.startsWith("\"")) {
            // 被当成 JSON 字符串序列化（多一层引号 + 转义）
            text = OBJECT_MAPPER.readValue(text, String.class).trim();
            if (text.startsWith("{")) {
                return text;
            }
        }
        try {
            String decoded = new String(Base64.getMimeDecoder().decode(text), StandardCharsets.UTF_8).trim();
            if (decoded.startsWith("{")) {
                return decoded;
            }
        } catch (IllegalArgumentException ignored) {
            // 不是 Base64，保留原文交给断言报错
        }
        return text;
    }

    private static String snippet(String body) {
        if (body == null) {
            return "<null>";
        }
        return body.length() <= 200 ? body : body.substring(0, 200) + "...";
    }
}
