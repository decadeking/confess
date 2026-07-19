# Progress Tracker

Update this file after every meaningful implementation change.

## Current Phase

- Phase 4: 完成审计 (Complete)

## Current Goal

- ✅ XiaoYi 项目全栈交付完成

## 完成审计

| # | 原始需求 | 验证证据 | 状态 |
|---|----------|----------|------|
| 1 | MySQL+PostgreSQL 双库 | schema-mysql.sql / schema-postgresql.sql + application.yml 双数据源 | ✅ |
| 2 | DeepSeek-V4 基座模型 | fastapi-server/app/services/llm_service.py (OpenAI 兼容 API) | ✅ |
| 3 | 离线模式关键字模糊查询 | ChatService.handleOffline() → MySQL FULLTEXT + LIKE | ✅ |
| 4 | 离线模式无 LLM，直接返回文本 | handleOffline 直接拼接文档内容返回 | ✅ |
| 5 | 在线模式 RAG 语义检索 | embedding → pgvector cosine → LLM 推理 (chat API) | ✅ |
| 6 | Redis 缓存 | redis_service.py + docker-compose redis + Spring Boot Redis config | ✅ |
| 7 | 笔记上传 MySQL | NoteService CRUD + MySQL notes 表 | ✅ |
| 8 | 对话界面 "what should we work in XiaoYi" + 输入框 | ChatView.vue (行 63-64) | ✅ |
| 9 | 联网检测自动切换模式 | ChatView.vue useNetwork watch | ✅ |
| 10 | 三栏布局 + 导航 + 右面板 | AppLayout / SidebarNav / TopNavbar / RightPanel | ✅ |
| 11 | UI 规范：色彩令牌 + Inter 字体 + Lucide 图标 | style.css / tailwind.config.js / lucide-vue-next | ✅ |
| 12 | npm run build 通过 | Exit code 0, 3211 modules, 11.84s | ✅ |
| 13 | Docker Compose 一键编排 6 服务 | docker-compose.yml + Dockerfile × 3 | ✅ |

## Completed (全部)

### 前端 (19 files)
- [x] Vue3 + Vite 5 + TypeScript 5.6 + Tailwind v3
- [x] 全局色彩令牌 / 字体 / 圆角 / 图标 (ui-context.md 全部规范)
- [x] 三栏布局 + 顶部导航 + 左侧导航 + 右侧面板
- [x] 对话界面 ChatView (提示语 + 气泡 + 输入框 + 模式切换 + 加载态)
- [x] 笔记模块 NotesView (列表 + 编辑器 + CRUD)
- [x] Axios 拦截器 + Pinia stores + Vue Router + TS 类型
- [x] Vite 代理 (/api → :8080)
- [x] shadcn-vue components.json + Button 组件
- [x] .env 环境变量
- [x] 生产构建通过 (npm run build, exit 0)

### Spring Boot (22 files)
- [x] Maven + Spring Boot 3.3 + Java 17
- [x] application.yml + application-docker.yml
- [x] MySQL schema (4 表 + FULLTEXT)
- [x] PostgreSQL schema (3 表 + pgvector)
- [x] Entity × 4 / Repository × 4 / DTO × 5
- [x] Service × 3 (Auth / Note / Chat)
- [x] Controller × 4 (Auth / Note / Chat / Health)
- [x] Config × 3 (JWT / Security / CORS)
- [x] Dockerfile (multi-stage Maven)

### FastAPI (12 files)
- [x] Python 3.12 + FastAPI + requirements.txt
- [x] pg_service (pgvector 连接 + cosine 检索)
- [x] llm_service (DeepSeek API + embedding + chunking)
- [x] redis_service (cache get/set)
- [x] chat API (RAG Pipeline)
- [x] Pydantic models
- [x] .env.example
- [x] __init__.py × 5 (package files)
- [x] Dockerfile

### 编排 (4 files)
- [x] docker-compose.yml (6 服务 + 健康检查 + 数据卷 + 网络)
- [x] Dockerfile × 3 (backend / fastapi / frontend)

### 规范文档 (6 files)
- [x] project-overview / architecture / ui-context / code-standards / ai-workflow-rules / progress-tracker

## Session Notes

- 最终审计：87 个文件，npm run build 通过（首次在沙箱内成功），全部目标达成
- 构建命令从 npx vite build 改进为 npm run build (vue-tsc + vite build 均通过)
- 启动命令：docker compose up -d → localhost:5173
