package com.fuljack.community.infra.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.Comparator;
import java.util.Locale;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * springdoc-openapi 配置（Swagger UI）
 */
@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI-Tech-Community API")
                        .description("AI 增强型个人开发者主页 · 后端接口文档")
                        .version("v0.1")
                        .contact(new Contact().name("Trae")));
    }

    /**
     * 契约确定性（P1-⑥）：把 OpenAPI 文档里的「列表」也排成稳定顺序。
     *
     * <p>{@code springdoc.writer-with-order-by-keys=true} 只能稳定 JSON 对象的键序，
     * 数组顺序仍取决于 controller 的扫描顺序；而扫描顺序在不同文件系统（Windows 本地 /
     * Linux CI）上可能不同，会让 docs/openapi/openapi.json 产生无意义 diff。</p>
     *
     * <p>这里只固定语义上无序、纯粹由扫描派生的两个列表：顶层 tags 与每个 operation
     * 引用的 tags。其余数组（如 parameters、required）来自代码声明顺序，本身就是确定的，
     * 不做干预，避免污染契约语义。</p>
     */
    @Bean
    public OpenApiCustomizer stableOpenApiOrderCustomizer() {
        return openApi -> {
            if (openApi.getTags() != null) {
                openApi.getTags().sort(Comparator.comparing(Tag::getName,
                        Comparator.nullsLast(Comparator.naturalOrder())));
            }
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().forEach((path, pathItem) ->
                    pathItem.readOperationsMap().forEach((httpMethod, operation) -> {
                        if (operation.getTags() != null) {
                            operation.getTags().sort(Comparator.nullsLast(Comparator.naturalOrder()));
                        }
                        // springdoc 默认的 operationId 是「方法名 + 全局去重序号」（如 list_6），
                        // 序号取决于 controller 扫描顺序，换文件系统就可能变号。改成
                        // 「HTTP 方法 + 路径」派生的名字，稳定且可读。
                        operation.setOperationId(stableOperationId(httpMethod.name(), path));
                    }));
        };
    }

    /** 由 HTTP 方法 + 路径拼出稳定的 operationId，例如 GET /api/admin/articles/{id} → get_api_admin_articles_id。 */
    private static String stableOperationId(String httpMethod, String path) {
        String normalized = path.replace("{", "").replace("}", "")
                .replaceAll("[^A-Za-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        String method = httpMethod.toLowerCase(Locale.ROOT);
        return normalized.isEmpty() ? method + "_root" : method + "_" + normalized;
    }
}
