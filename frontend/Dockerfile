# ============================================================
# 前端镜像（Task-E018）
# 两阶段：node 构建 dist → nginx 静态托管 + /api 反代
# 注意：API 走相对路径 `/api`（ai.ts 的 VITE_API_BASE_URL 默认值），
#       因此无需在前端镜像里注入后端地址，Nginx 层面统一反代到 backend:8080
# ============================================================

# ---------- 阶段 1：构建 ----------
FROM node:22-alpine AS build
WORKDIR /app

# 依赖层缓存：lock 未变则跳过 npm ci
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY . .
# vue-tsc 类型检查 + vite build 一起跑，构建失败即镜像失败（不把坏产物打进镜像）
RUN npm run build

# ---------- 阶段 2：运行 ----------
FROM nginx:1.27-alpine

ENV TZ=Asia/Shanghai
RUN apk add --no-cache tzdata \
 && ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
HEALTHCHECK --interval=15s --timeout=3s --start-period=10s --retries=5 \
    CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
