# AI Workflow Rules

## Approach

本项目采用规范驱动的增量开发模式，所有实现严格以 context 目录下的规范文档为唯一依据，按进度追踪表拆分单元逐步交付。禁止脱离规范凭空臆造功能。

## Scoping Rules

- Work on one feature unit at a time
- Prefer small, verifiable increments over large
  speculative changes
- Do not combine unrelated system boundaries in a
  single implementation step

## When to Split Work

Split an implementation step if it combines:

-前端界面改动 + 后端接口逻辑改动

-多个互相独立的页面路由或功能模块

-需求在规范文档中没有明确定义、存在歧义


If a change cannot be verified end to end quickly,
the scope is too broad — split it.

## Handling Missing Requirements

- Do not invent product behavior not defined in the
  context files
- If a requirement is ambiguous, resolve it in the
  relevant context file before implementing
- If a requirement is missing, add it as an open question
  in `progress-tracker.md` before continuing

## Protected Files

Do not modify the following unless explicitly instructed:

- node\_modules/\*
 
## Keeping Docs in Sync

Update the relevant context file whenever implementation
changes:

- System architecture or boundaries
- Storage model decisions
- Code conventions or standards
- Feature scope

## Before Moving to the Next Unit

1. The current unit works end to end within its defined scope
2. No invariant defined in `architecture.md` was violated
3. `progress-tracker.md` reflects the completed work
4. `npm run build` passes

## skill清单

- 文件解析Skill：PDF、Word、TXT、Markdown自动分块、文本清洗，离线在线通用

- 网络检测Skill：自动识别网络连通性，路由至MySQL离线检索 / PostgreSQL向量RAG在线检索

- 校验Skill：在线模式答案幻觉校验、文档片段溯源校验；离线模式文本关键词匹配校验

- 上下文管控Skill：超长对话自动分段，新开会话自动加载全局规范文档
 
- 数据库Skill：双库区分调度，离线调用MySQL结构化查询、在线调用PostgreSQL向量检索
