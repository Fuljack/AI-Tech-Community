# Cloudflare Pages 接入说明（前端侧）

> 目标：把 `frontend/` 构建产物发布到 Cloudflare Pages，同时**不改前端调用方式、不改后端 CORS**。
> 做法：静态资源交给 Pages CDN；`/api/*` 与 `/uploads/*` 由 Pages Functions 反向代理到 `BACKEND_ORIGIN` 指定的后端源站，浏览器视角始终同源。
> 约束遵守情况：`frontend/vite.config.ts` 构建逻辑未改动，`VITE_API_BASE_URL=/api` 保持原值，后端代码未改动。

---

## 一、拓扑

```
浏览器
  │  https://<项目>.pages.dev  或  https://<自定义域名>
  ▼
┌────────────────────────────────────────────┐
│ Cloudflare Pages                            │
│  /                     → dist/index.html    │  SPA 回退（dist/_redirects）
│  /assets/*、/favicon.svg → 静态资源（CDN）    │
│  /api/*      → Functions（functions/api）    │──┐
│  /uploads/*  → Functions（functions/uploads）│──┤ 反向代理，透传请求头与流式响应
└────────────────────────────────────────────┘  │
                                                ▼
                                   ┌──────────────────────────┐
                                   │ 后端源站 BACKEND_ORIGIN   │
                                   │ Spring Boot :8080         │
                                   │ /api/**、/uploads/**      │
                                   └──────────────────────────┘
```

匹配优先级（Cloudflare Pages 规则，按此顺序）：

1. 真实存在的静态文件（`index.html`、`assets/*.js`、`favicon.svg` 等）直接返回；
2. Pages Functions 路由（`/api`、`/api/*`、`/uploads`、`/uploads/*`）；
3. `_redirects` 里的重写（`/*  →  /index.html  200`），用于前端路由刷新。

因此 `_redirects` 的兜底重写不会把接口请求"抢"成 `index.html`，静态资源也不会被误重写。

---

## 二、本次新增 / 修改的文件

| 文件 | 作用 |
| --- | --- |
| `frontend/public/_redirects` | SPA 回退规则 `/*  /index.html  200`。`public/` 会被 Vite 原样复制到 `dist/`，故部署后即生效 |
| `frontend/functions/api/[[path]].ts` | `/api` 与 `/api/**`（含 SSE 的 `/api/ai/chat`）转发入口，catch-all |
| `frontend/functions/uploads/[[path]].ts` | `/uploads` 与 `/uploads/**` 转发入口，保证后端返回的相对图片路径可直接 `<img src>` |
| `frontend/functions/_shared/proxy.ts` | 代理实现：请求头透传、客户端真实 IP 补写、30s 超时、SSE 不缓冲、逐跳头清理、重定向地址改写、错误码映射 |
| `frontend/wrangler.toml` | Pages 项目名 `ai-tech-community`、输出目录 `./dist`、兼容日期 `2026-12-15` |
| `.github/workflows/deploy-pages.yml` | 独立部署工作流：main 推送后 `npm ci` → `npm run build` → `wrangler pages deploy` |
| `frontend/.gitignore` | 追加忽略 `.dev.vars`（本地环境变量）与 `.wrangler/`（wrangler 本地状态） |
| `frontend/.dev.vars.example` | 本地联调环境变量模板，复制为 `.dev.vars` 后使用，不含任何真实地址 |
| `docs/CLOUDFLARE_PAGES.md` | 本文档 |

未改动：`frontend/vite.config.ts`、`frontend/.env.production`、`.github/workflows/ci.yml`、`frontend/Dockerfile` 与 `nginx*.conf`、任何后端代码。
（`frontend/nginx.conf` 中 `/api/ai/(chat|stream)` 的 SSE 正则调整属于 AI 流式接口那次改动，与 Pages 接入无关。）

---

## 三、Cloudflare 侧配置

### 3.1 创建 Pages 项目

1. 控制台 → **Workers & Pages** → **Create** → **Pages** → **Upload assets**（Direct Upload）。
   本项目由 GitHub Actions 用 wrangler 上传产物，因此**不需要**开启 Git 集成的自动构建，避免与 CI 重复构建。
2. 项目名填 `ai-tech-community`（必须与 `frontend/wrangler.toml` 的 `name` 一致；若改用其它名字，请同时设置 GitHub 变量 `CF_PAGES_PROJECT`）。
3. 首次上传由工作流完成，无需在控制台手动拖拽。

> 如果项目创建时误选了 Git 集成：进入项目 → **Settings → Builds & deployments** → 关闭自动部署（Disable automatic deployments），只保留下方 Actions 的手动发布通道。

### 3.2 环境变量（必填）

项目 → **Settings → Variables and Secrets**：

| 变量名 | 类型 | 适用环境 | 说明 |
| --- | --- | --- | --- |
| `BACKEND_ORIGIN` | Secret（推荐）或 Plaintext | Production **和** Preview 都要配 | 后端源站地址，例如 `https://api.example.com`。**不要**带结尾斜杠，**不要**带 `/api` 后缀（路径已按原样透传） |

补充说明：

- 该变量只在 Functions 运行时读取，**不会**注入前端包（前端包里的还是 `VITE_API_BASE_URL=/api`），因此不构成前端泄露。
- 修改后需要**重新部署**（或触发一次 retry）才能让新的 Functions 环境变量生效。
- 未配置时，所有 `/api/*`、`/uploads/*` 会返回 `500`，响应体为
  `{"code":50001,"message":"Pages 环境变量 BACKEND_ORIGIN 未配置，接口代理不可用。..."}`，可据此快速判定是漏配变量而非后端故障。

### 3.3 GitHub 仓库凭据

仓库 → **Settings → Secrets and variables → Actions**：

| 名称 | 类型 | 值 / 权限 |
| --- | --- | --- |
| `CLOUDFLARE_API_TOKEN` | Secret | Cloudflare 控制台 → My Profile → API Tokens → Create Token，权限至少 `Account · Cloudflare Pages · Edit`（建议按单账户范围收窄） |
| `CLOUDFLARE_ACCOUNT_ID` | Secret | 控制台首页右侧或任意域名 Overview 页可见的 Account ID |
| `CF_PAGES_PROJECT` | Variable（可选） | Pages 项目名；不配置时工作流默认 `ai-tech-community` |

工作流在 `npm ci` 之前会先做凭据校验，缺任一项直接给出 `::error::` 级别的明确提示，不会走到 wrangler 的鉴权报错。

---

## 四、DNS 与自定义域名

### 4.1 先用默认域名验收

部署成功后控制台会给出 `https://ai-tech-community.pages.dev`（每个分支另有预览域名，本项目只在 main 部署生产环境）。先用默认域名验证页面、接口、图片、SSE 四类请求，再绑自定义域名。

### 4.2 绑定自定义域名

项目 → **Custom domains** → **Set up a domain**：

| 场景 | 操作 |
| --- | --- |
| 域名托管在同一 Cloudflare 账户 | 输入域名（如 `tc.example.com`），Cloudflare 自动写入 CNAME 记录，证书自动签发 |
| 域名托管在其它 DNS 服务商 | 在该服务商处添加 `CNAME  tc  →  ai-tech-community.pages.dev`，回到 Pages 点击 Check DNS；证书仍由 Cloudflare 自动签发 |

注意事项：

- 自定义域名**不要**同时指向旧 Nginx 前端（`WEB_PORT=8082` 那套），否则会出现"页面是新的、接口打到旧后端"的混合状态；切换时可直接把域名从旧入口改绑到 Pages。
- 若自定义域名所在 zone 开启了 **SSL/TLS → Overview 的 Full (strict)**，对 Pages 无影响（Pages 证书由 Cloudflare 托管）；该设置影响的是回源到自有后端的那一段。
- 若域名在 Cloudflare 且希望强制 HTTPS，可在 **SSL/TLS → Edge Certificates** 打开 *Always Use HTTPS*。

### 4.3 缓存与规则

- Pages 静态资源（`dist/assets/*` 带内容哈希）由 CDN 按长缓存处理，无需自定义 Cache Rule。
- **不要**给 `/api/*` 建 Cache Everything 之类的缓存规则：SSE 与带登录态的接口一旦被缓存会直接表现为"回答不刷新 / 越权串号"。
- 如已存在针对整站的缓存规则，请在规则的 *Bypass cache* 条件里加上 `/api/*` 与 `/uploads/*`。
- 上传接口请求体受 Workers 请求体上限约束（免费版 100 MB），大图上传仍建议沿用现有的后端校验与压缩策略。

---

## 五、`BACKEND_ORIGIN` 怎么指向现有后端

原则：**必须是 Cloudflare 边缘能访问到的公网地址，且协议为 https（http 仅用于本地联调）。**

| 现有后端形态 | `BACKEND_ORIGIN` 取值 | 说明 |
| --- | --- | --- |
| 云主机 + 域名 + 反向代理（推荐） | `https://api.example.com` | 最常见。后端前面用 Nginx/云负载均衡终结 TLS，`/api/**`、`/uploads/**` 原样转发到 Spring Boot `:8080` |
| 后端也在 Cloudflare（橙云代理） | `https://api.example.com` | 同一账户下同 zone 的域名可直接作为 Functions 的 fetch 目标，不会构成循环（目标不是 Pages 域名） |
| 后端只有内网 / 本机地址 | 不可用 | Pages Functions 跑在 Cloudflare 边缘，**无法**访问 `127.0.0.1`、`192.168.*`、`localhost`。需要先用 Cloudflare Tunnel、公网反代或临时公网隧道把后端暴露出来 |
| 后端暂未上 HTTPS | 先补 TLS | 边缘到源站建议 https；若只能 http，`http://` 也接受（代码同时允许 http/https），但链路会明文 |

路径拼接规则（`frontend/functions/_shared/proxy.ts`）：`BACKEND_ORIGIN` 的路径前缀 + 原始请求路径。例如
`BACKEND_ORIGIN=https://example.com/backend`，请求 `/api/ai/chat` → 上游 `https://example.com/backend/api/ai/chat`。
一般后端直接暴露在根路径，所以通常写 `https://api.example.com` 即可。

### 后端需要配合的两点（均为服务端配置，非代码改动）

1. **真实 IP**：代理会补 `X-Forwarded-For` / `X-Real-IP`（取自 Cloudflare 的 `CF-Connecting-IP`）。若后端 `MessageServiceImpl`、`AiChatLog` 等依赖 `getRemoteAddr()` 记录 IP，需要开启 `server.forward-headers-strategy=framework`（或 `native`），否则记到的是 Cloudflare 边缘节点地址。
2. **SSE 缓冲**：后端前面的 Nginx（若存在）必须对 `/api/ai/chat` 关闭 `proxy_buffering`（现有 `frontend/nginx.conf` 已按此配置）；Pages Functions 侧不做任何缓冲，直接透传上游 `ReadableStream`。

---

## 六、SSE 流式响应是怎么保证不缓冲的

`/api/ai/chat` 是 SseEmitter 长连接（后端超时 60s）。代理侧做了四件事：

1. 请求带 `Accept: text/event-stream` 或上游响应 `Content-Type` 含 `text/event-stream` 时不设总超时，只把浏览器的 abort 透传给上游 fetch——用户关闭页面即停止拉取，不会继续消耗后端额度；
2. 直接把 `upstream.body`（`ReadableStream`）交给 `new Response(...)`，**不** `await resp.text()`、不做任何聚合；
3. 强制补 `Cache-Control: no-cache, no-transform` 与 `X-Accel-Buffering: no`，并删除 `content-length` / `transfer-encoding`，避免中间层等待定长而攒包；
4. 删除上游 `content-encoding`：Workers 会自动解压上游 body，若沿用上游的 gzip 声明，浏览器会按 gzip 解码一段已解压的文本，表现为乱码或首帧即断。

非流式请求（普通 JSON 接口、`/uploads` 图片）设 30s 上游超时，超时返回 `504`，上游不可达返回 `502`，便于和"后端业务报错"区分。

---

## 七、本地联调 / 手动部署

```bash
cd frontend

# 本地起 Pages + Functions（模拟线上路由与代理），dist 需先构建
npm run build
# 首次联调先复制环境变量模板，再改成自己的后端地址（.dev.vars 已被 gitignore）
cp .dev.vars.example .dev.vars
npx wrangler pages dev dist --compatibility-date 2026-12-15

# 手动部署（需要本机已 npx 安装 wrangler，并设置 CLOUDFLARE_API_TOKEN / CLOUDFLARE_ACCOUNT_ID 环境变量）
npx wrangler pages deploy dist --project-name ai-tech-community --branch main
```

`wrangler pages dev` 会读取 `frontend/wrangler.toml` 与 `frontend/functions`，因此本地能直接验证 `/api/*` 代理、SPA 刷新、图片路径是否正常，不必等 CI 发布。

---

## 八、部署后验收清单

| # | 检查项 | 期望结果 |
| --- | --- | --- |
| 1 | `https://<域名>/` | 首页正常渲染，控制台无 404 资源 |
| 2 | `https://<域名>/article/<存在的 id>` 直接刷新 | 返回 `index.html` 并由 vue-router 渲染，不出现 404 页 |
| 3 | `https://<域名>/api/<只读接口>` | 返回后端 JSON（不是 Pages 的 404/500） |
| 4 | `https://<域名>/uploads/<存在的图片路径>` | 返回图片，`Content-Type` 正确 |
| 5 | 打开 AI 对话，观察是否逐字输出 | 逐帧流出，而不是等若干秒后一次性吐出 |
| 6 | 对话中途关闭标签页 | 后端日志中该次 SSE 连接在短时间内结束（说明 abort 已透传） |
| 7 | 上传一张图片 | 返回 `/uploads/yyyy/MM/xxx.ext`，把该路径直接贴进浏览器可访问 |
| 8 | `curl -I https://<域名>/api/not-exist` | 应是后端的 404/业务错误码，而非 Cloudflare 101 类错误 |

---

## 九、常见问题

| 现象 | 原因 / 处理 |
| --- | --- |
| 所有接口返回 `500`、body 带 `50001` | `BACKEND_ORIGIN` 未配置或不是合法 http(s) 地址；补配后重新部署 |
| 接口返回 `502` | 边缘连不上源站：域名解析失败、源站只监听内网、证书链不完整、源站防火墙拦截 Cloudflare 出口 IP |
| 接口返回 `504` | 上游 30s 未返回响应头：确认后端该接口是否同步耗时长（AI 首帧除外，SSE 不设超时） |
| 刷新子路由 404 | `dist/_redirects` 丢失：确认 `frontend/public/_redirects` 已提交且 `npm run build` 后 `dist/_redirects` 存在（工作流已加前置校验） |
| 图片 404 但后端能访问 | 检查 `/uploads/*` 是否被其它 Cache Rule 或 Worker 路由接管；确认 `functions/uploads/[[path]].ts` 未被误删 |
| AI 回答一次性出现 | 链路上有缓冲：优先查后端前置 Nginx 的 `proxy_buffering`、以及是否给 `/api/*` 配了缓存规则 |
| 部署报鉴权错误 | `CLOUDFLARE_API_TOKEN` 缺少 `Pages:Edit` 权限，或 `CLOUDFLARE_ACCOUNT_ID` 与项目不在同一账户 |
| 部署报"项目不存在" | 控制台项目名与 `wrangler.toml` / `CF_PAGES_PROJECT` 不一致；wrangler 会新建项目，需改名统一 |

---

## 十、与现有部署方式的关系

- 现有 Docker Compose + Nginx（`tc-frontend`，`http://localhost:8082`）**保持可用**，本次改动没有触碰其配置；Pages 是新增的第二条发布通道，两者可并行验证，确认无误后再决定域名切到哪一边。
- `ci.yml` 未改动，仍然承担契约漂移、类型漂移、单测、构建校验；`deploy-pages.yml` 只做构建 + 发布，因此 main 推送会同时跑两个工作流（校验失败不会阻断部署，如需"校验通过才部署"，可把 `deploy-pages.yml` 的触发改为 `workflow_run: workflows: [ci], types: [completed]` 并判断 `conclusion == 'success'`）。
