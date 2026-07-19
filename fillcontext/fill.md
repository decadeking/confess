# **. ai-workflow-rules.md AI工作流规则**

这是整个 AI 开发工作流的核心总纲，用来定义「这个项目用什么原则做开发」。模板里只是写了一段填写说明 + 示例，不是最终规则。

修改示例（替换后）

本项目采用规范驱动的增量开发模式，所有实现严格以 context 目录下的规范文档为唯一依据，按进度追踪表拆分单元逐步交付。禁止脱离规范凭空臆造功能，所有需求变更先更新对应规范文档再落地代码。

Approach 段落中的示例描述



\-「When to Split Work」下的 3 个关注点占位   --任务拆分标准

\- \[Concern one — e.g. UI changes and background task changes]

\- \[Concern two — e.g. Multiple unrelated API routes]

\- \[Concern three — e.g. Behavior not clearly defined in

&#x20; the context files]

示例

前端界面改动 + 后端接口逻辑改动

多个互相独立的页面路由或功能模块

需求在规范文档中没有明确定义、存在歧义





\-「Protected Files」下的示例路径  --禁止触碰敏感文件

components/ui/\* — shadcn/ui 自动生成的基础组件

node\_modules/\* — 第三方依赖包

next.config.js — 项目核心配置文件



# **. code-standards.md 代码规范（编码执行层）**

\## General 下方的 3 条列表

定义项目通用的编码**顶层原则**。

替换示例（去掉括号，写真实规则）

markdown

\- 保持模块职责单一，单个文件只负责一类逻辑

\- 优先修复问题根因，禁止叠加临时补丁绕过问题

\- 禁止在单个组件/路由中混合业务逻辑、UI渲染、数据操作多类职责



##### \## TypeScript 下方的 3 条列表--Ts语法类型和约束规则

\- 项目全程启用严格模式（strict: true），禁止关闭类型检查

\- 禁止滥用 `any` 类型，所有数据必须定义明确的 interface 或 type

\- 所有外部输入（接口请求、本地读取）必须在系统边界做类型校验后再使用



##### \##框架规则

1\.章节标题要改 替换实际的前端框架名称 --e.g. next.js

2\.章节内 3 条约定  --对应框架的开发约定。

\- 默认使用服务端组件（Server Components）

\- 仅在需要浏览器交互能力时，才添加 `'use client'` 指令

\- 路由处理函数保持单一职责，不掺杂多类业务逻辑

##### 样式规范styling

两条统一的规则  e.g.

\- 统一使用 CSS 变量令牌，禁止硬编码色值、尺寸

\- 圆角、间距等尺寸规范遵循 `ui-context.md` 中定义的设计令牌

##### api接口规则区：   --接口路由规范

\- 所有请求参数必须先做校验解析，再执行业务逻辑

\- 执行数据修改操作前，必须先校验用户权限与数据归属

\- 所有接口返回统一的响应结构，格式保持可预测

##### Data and Storage 数据存储区  --分层规则

\- 元数据、关联关系存入关系型数据库

\- 大文件、生成的静态资源存入对象存储/本地文件系统

\- 禁止将大体积文本、文件内容直接存入数据库

##### File Organization 目录组织区    --定义项目每个核心目录的职责范围。

\- `app/` — 页面路由与服务端逻辑

\- `components/` — 可复用 UI 组件

\- `lib/` — 工具函数、数据操作封装

\- `types/` — 全局 TypeScript 类型定义



# **ui-context.md（视觉执行层）**

一、Theme 主题描述（整体设计语言占位）

占位位置：## Theme 下方第一行

原文占位内容：

plaintext

\[Describe the overall visual language — e.g. Dark only. No light mode. The design language is a dark technical workspace — near-black backgrounds, layered surfaces, and vivid accent colors for interactive elements.]

含义：定义项目整体的设计风格、明暗模式、视觉调性

二、Colors 色彩令牌（所有色值占位）

这里包含两类占位：规则说明占位 + 表格色值占位

规则说明占位

位置：色彩表格上方一行

原文：\[Define your color tokens as CSS custom properties. All components must use these tokens — no hardcoded hex values.]

含义：色彩使用规则的总约束说明

表格内色值占位（共 8 处）

位置：Colors 表格的 Value 列，所有 #\[hex] 都是占位

原文占位对应表：

表格

Role	CSS Variable	Value

Page background	--bg-base	#\[hex]

Surface	--bg-surface	#\[hex]

Primary text	--text-primary	#\[hex]

Muted text	--text-muted	#\[hex]

Primary accent	--accent-primary	#\[hex]

Border	--border-default	#\[hex]

Error	--state-error	#\[hex]

Success	--state-success	#\[hex]

含义：每个 CSS 变量对应的真实十六进制色值

替换示例：把 #\[hex] 直接换成真实色值，比如 #0f172a

三、Typography 字体规范（字体名称占位）

占位位置：Typography 表格的 Font 列，共 2 处

原文占位对应表：

表格

Role	Font	Variable

UI text	\[e.g. Geist Sans]	--font-sans

Code/mono	\[e.g. Geist Mono]	--font-mono

含义：正文、代码分别使用的字体名称

替换示例：把 \[e.g. Geist Sans] 换成 Inter，去掉方括号即可

四、Border Radius 圆角规范（圆角尺寸占位）

占位位置：Border Radius 表格的 Class 列，共 3 处

原文占位对应表：

表格

Context	Class

Inline / small UI	rounded-\[size]

Cards / panels	rounded-\[size]

Modals / overlays	rounded-\[size]

含义：不同场景下对应的 Tailwind 圆角类名

替换示例：把 rounded-\[size] 换成 rounded-sm、rounded-lg、rounded-xl 等真实尺寸

五、Component Library 组件库选型（整段占位）

占位位置：## Component Library 下方一行

原文占位内容：

plaintext

\[e.g. shadcn/ui on top of Tailwind. Components live in components/ui/. Use the CLI to add components rather than writing from scratch.]

含义：声明项目使用的组件库、存放路径、新增组件的方式

对应你提到的「组件库选型的具体描述」

六、Layout Patterns 布局模式（4 条列表占位）

占位位置：## Layout Patterns 下方的 4 条无序列表

原文占位内容：

markdown

\- \[Pattern — e.g. Editor: full-viewport split with left sidebar, center canvas, right sidebar]

\- \[Pattern — e.g. Sidebars: fixed width with border separator]

\- \[Pattern — e.g. Modals: centered overlay with backdrop blur]

\- \[Pattern — e.g. Navbar: top bar with bottom border]

含义：定义项目通用的页面布局范式

对应你提到的「布局模式的具体描述」

七、Icons 图标规范（图标库 + 尺寸占位）

占位位置：## Icons 下方一行

原文占位内容：

plaintext

\[e.g. Lucide React. Stroke-based icons only. Sizes: h-4 w-4 for inline, h-5 w-5 for buttons.]

含义：声明图标库选型、图标风格、不同场景的尺寸规范

对应你提到的「图标库选型与尺寸规范」



把整个方括号包裹的内容整块替换为项目真实约定，删除方括号本身

表格结构、CSS 变量名（--bg-base 等）、分类标题都保留不动

代码 / 路径 / 类名用反引号 ` 包裹，保持和原有格式一致



以下需要完全填充

**1. project-overview.md   项目总览（顶层）**

可复用：仅 6 大章节的结构框架（概述、目标、核心流程、功能、范围、成功标准）

必须全量修改：所有正文占位都是项目业务专属信息，没有通用可复用内容，需要完整填写项目的定位、用户、功能、边界。

**2. architecture.md   -- 架构总览(技术顶层)**

可复用：仅技术栈表格、系统边界、存储模型、鉴权模型、不变量的分类结构

必须全量修改：所有技术选型、目录职责、存储方案、权限规则、系统不变量，都是项目架构专属内容，必须按实际技术方案填写。

**3. progress-tracker.md  --进度追踪（状态同步）**

可复用：仅进度追踪的章节分类结构

必须全量修改：所有进度状态、目标、待办、问题、决策记录，都是项目动态更新的内容，属于纯模板占位，开发过程中需要实时维护更新。



