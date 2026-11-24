---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: c17ffae2a79a070f1bcd9299fc0fe054_5792124fe83111f1961f525400f8a581
    ReservedCode1: 6mPuPsdhvfGwIDR7AUTe//W2KYcbclpn9vHkRebA851IoQ+AEQT8A2Dl9aVWvsW/4lrqaCPztFZc3oCyrL52gYhwRj7vAG5bl7pfc96/L9anVGiy5OmKv43ppmsx05Bfp+jPKzfBFWmxy2n5RNej2fBvjaO3r/+ZoCRw/f3xkNvZolMQ3tGrJMTU2ys=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: c17ffae2a79a070f1bcd9299fc0fe054_5792124fe83111f1961f525400f8a581
    ReservedCode2: 6mPuPsdhvfGwIDR7AUTe//W2KYcbclpn9vHkRebA851IoQ+AEQT8A2Dl9aVWvsW/4lrqaCPztFZc3oCyrL52gYhwRj7vAG5bl7pfc96/L9anVGiy5OmKv43ppmsx05Bfp+jPKzfBFWmxy2n5RNej2fBvjaO3r/+ZoCRw/f3xkNvZolMQ3tGrJMTU2ys=
---

# OpenAPI 契约（docs/openapi/openapi.json）

本目录存放**由后端代码自动导出的 OpenAPI 契约**，它是接口的唯一事实来源：
前端类型（`frontend/src/types/generated.ts`）与 CI 的契约漂移检测都以它为准。
契约文件需要**提交进仓库**，不要手工编辑。

## 契约是怎么来的

- 导出逻辑：[`backend/src/test/java/com/fuljack/community/contract/OpenApiContractTest.java`](../../backend/src/test/java/com/fuljack/community/contract/OpenApiContractTest.java)
- 该测试在 `mvn test` / `mvn verify` 时自动运行，请求 `/v3/api-docs` 并把响应写入 `docs/openapi/openapi.json`
- 运行环境隔离：数据源被 `@DynamicPropertySource` 覆盖为 **H2 内存库**（`jdbc:h2:mem:openapi_contract;MODE=MySQL`，进程退出即销毁，不落任何文件）、`llm.enabled=false`、不指定任何 profile（不启动 prod），因此**不需要 MySQL / Redis / LLM 可用**
- 确定性：`springdoc.writer-with-order-by-keys=true` 固定 JSON 对象键顺序，
  [`SwaggerConfig`](../../backend/src/main/java/com/fuljack/community/config/SwaggerConfig.java) 的 `OpenApiCustomizer` 固定 tags 排序并按「HTTP 方法 + 路径」派生 `operationId`，
  输出再经 pretty printer 格式化并统一为 LF，同一份代码连续生成两次字节一致

## 重新生成

```bash
# 后端契约（在 backend 目录执行）
mvn -B test -Dtest=OpenApiContractTest

# 前端类型（在 frontend 目录执行）
npm run gen:types
```

改了接口（新增/删除/改参数）后，**必须**执行上面两条命令并把两个产物一起提交。

## CI 漂移检测

`.github/workflows/ci.yml` 中两个 job 各自校验、互不传递 artifact：

| job | 步骤 | 校验内容 |
|---|---|---|
| backend | `Check OpenAPI contract drift` | `mvn -B verify` 重新导出契约后，`docs/openapi/openapi.json` 是否与仓库内已提交版本一致 |
| frontend | `Check generated OpenAPI types drift` | `npm run gen:types` 重新生成后，`frontend/src/types/generated.ts` 是否与已提交版本一致 |

任一不一致即 job 失败，日志里会打印变更文件与重新生成指引。
注意：状态显示 `??` 或 `A` 表示产物还没提交进仓库，同样会被判为失败。
*（内容由AI生成，仅供参考）*
