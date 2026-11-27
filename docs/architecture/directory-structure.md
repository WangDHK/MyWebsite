# 项目目录结构导读

> 目的：让你快速看懂「东西放哪、为什么这么放、改功能先动哪」。  
> 互补文档：API / 模块能力见 [architecture.md](./architecture.md)；验收清单见 [../ops/delivery-checklist.md](../ops/delivery-checklist.md)。

---

## 1. 先建立心智模型

本仓库是**前后端分离的个人平台**，按**垂直业务切片（module）**组织代码，而不是按「所有页面放一起、所有 API 放一起」堆叠。

```
浏览器
  → frontend（Vue 3）          路由 / UI / 模块 services
  → HTTP /api/*                统一前缀
  → backend/demo（Spring Boot） Controller → Service → Repository → Entity
  → MySQL jasper_platform
```

**三条铁律（决定目录长什么样）：**

| 原则 | 含义 | 目录上的体现 |
|------|------|----------------|
| 垂直切片 | 一个业务一块文件夹，前后端各自对齐 | `frontend/src/modules/<name>/` ↔ `backend/.../{entity,controller,service,...}` |
| 公开读 / 登录写 | 游客可浏览；改数据要 JWT | 路由 `meta.requiresAuth` + `SecurityConfig` 白名单 GET |
| 壳与内容分离 | 顶栏/侧栏全局共用；页面只关心自己 | `layouts/` + `components/app/` + `config/nav.ts` |

**改功能时的默认路径：**

1. 想改页面长什么样 → `frontend/src/modules/<模块>/views/`
2. 想改接口字段 / 业务规则 → `backend/.../service/` + `dto/` + 对应前端 `services/` + `types/`
3. 想加侧栏入口 → `frontend/src/config/nav.ts` + `router/index.ts`
4. 想改谁能访问 → `SecurityConfig.java` + 路由 `meta`

---

## 2. 仓库顶层一览

```
MyWebsite/
├── README.md                 # 怎么跑、有什么能力、文档索引
├── .env.example              # Docker 密钥模板（复制为 .env，勿提交真实密钥）
├── .gitignore
├── docker-compose.yml        # 本地一键栈：mysql → backend → nginx(:8088)
├── backend/                  # Spring Boot 工程（实际代码在 demo/）
├── frontend/                 # Vue 3 + Vite 工程
├── docs/                     # 规划、架构、运维、SQL 参考
├── scripts/                  # 运维脚本（如 MySQL 备份）
└── backups/                  # 本地 dump 输出目录（一般不入库或仅留样例）
```

| 路径 | 写什么 | 为什么这样放 |
|------|--------|----------------|
| `backend/` / `frontend/` | 两个独立工程 | 技术栈不同、可分别构建/部署；Compose 只负责把它们串起来 |
| `docs/` | 人类可读的决策与手册 | 代码说「怎么实现」，文档说「为什么、怎么验收」 |
| `scripts/` | 可重复执行的运维动作 | 和业务代码解耦，避免把备份逻辑塞进 Java/Vue |
| `docker-compose.yml` 在根目录 | 编排整站 | 一眼能看到「整站依赖」；路径相对 `backend/demo`、`frontend` |
| `backend/demo/` | Spring Initializr 默认工程名 | 历史遗留命名；**业务包已是 `com.jasper.platform`**，不必为「demo」字面意思纠结。若日后改名，需同步 Dockerfile / Compose `context` |

---

## 3. 前端 `frontend/`

### 3.1 工程根（配置与构建）

| 路径 | 作用 |
|------|------|
| `package.json` | 依赖与脚本（`dev` / `build` / lint） |
| `vite.config.ts` | 开发服务器、别名 `@`、`/api` 代理到 `:8080` |
| `index.html` | SPA 入口壳 |
| `env.d.ts` / `tsconfig*.json` | TS 与 Vite 类型 |
| `.env.development` / `.env.production` | 如 `VITE_API_BASE` |
| `Dockerfile` + `nginx.conf` | 生产镜像：构建 `dist`，Nginx 托管静态资源并反代 `/api` |
| `e2e/` | Playwright 烟测（脚手架级，非业务覆盖重点） |
| `public/` | 不经打包处理的静态资源（如 favicon） |

### 3.2 源码总览 `frontend/src/`

```
src/
├── main.ts                 # 创建 app：Pinia、Router、挂载
├── App.vue                 # 根组件：包一层 AppShell，里面 <RouterView />
├── assets/main.css         # 全局样式 + 设计 token + page-shell 等页面铬
├── layouts/AppShell.vue    # 顶栏 + 侧栏 + 主内容区布局
├── components/app/         # 仅壳相关组件（Topbar / Sidebar）
├── config/nav.ts           # 侧栏与落地页链接配置（单一真相）
├── router/index.ts         # 全部路由 + 登录守卫
├── services/http.ts        # Axios 单例：baseURL、Bearer、401 清会话
└── modules/                # ★ 所有业务模块（垂直切片）
```

**为什么拆成这样：**

- **`layouts` + `components/app`**：壳只出现一次；换主题/改导航不必进每个业务页。
- **`config/nav.ts`**：菜单与「页面是否存在」解耦——增删侧栏项改配置即可，避免在 Sidebar 里写死一长串。
- **`services/http.ts`**：鉴权头、401 处理只写一处；业务 service 只关心 URL 与类型。
- **`modules/*`**：每个功能自带 `views` / `services` / `types`（必要时 `utils` / `config`），新增模块时复制一套结构即可，**不污染全局**。

> `architecture.md` 里提到的共享 `src/types`、`src/stores` 目前几乎不用：共享状态主要在 `modules/auth/stores`；类型跟模块走。这是刻意的——个人站规模下「模块内聚」比「全局 types 仓库」更清晰。

### 3.3 壳与公共层（改 UI 框架时看这里）

| 文件 | 职责 | 典型修改场景 |
|------|------|----------------|
| `App.vue` | 挂载壳 | 几乎不动 |
| `layouts/AppShell.vue` | 页面骨架 | 改栅格、主区宽度、是否隐藏侧栏 |
| `components/app/AppTopbar.vue` | 顶栏品牌 / 登录态 | 改标题、登录入口文案 |
| `components/app/AppSidebar.vue` | 读 `nav.ts` 渲染侧栏 | 改侧栏外观；**加菜单优先改 nav.ts** |
| `config/nav.ts` | `sidebarNav`、落地页 featured 链接 | 新模块上线 / 改名 / 排序 |
| `assets/main.css` | CSS 变量、`page-shell`、`surface-card` 等 | 全站视觉对齐、间距色板 |
| `router/index.ts` | path ↔ 组件；`requiresAuth` | 新路由、守卫逻辑 |
| `services/http.ts` | HTTP 横切 | 超时、错误码、token 头 |

### 3.4 业务模块 `modules/`（一一对应产品能力）

每个**有后端的内容模块**通常长这样：

```
modules/<name>/
├── views/
│   ├── XxxView.vue          # 公开列表/展示
│   └── XxxAdminView.vue     # 需登录的管理（CRUD + trash）
├── services/xxxService.ts   # 只调 /api，不写 DOM
└── types/xxx.ts             # 与后端 DTO 对齐的 TS 类型
```

| 模块目录 | 路由（公开 / 管理） | 后端大致对应 | 备注 |
|----------|---------------------|--------------|------|
| `home/` | `/` | 读 `GET /api/about` | 品牌落地页；无独立表 |
| `desk/` | `/desk` | 组合 About + Notes 等 | 个人看板；`utils/deskMath.ts` 算工作日等；无独立 Desk 表 |
| `navigation/` | `/navigation` · `/navigation/admin` | Navigation + NavCategory | 分类树 + 链接；有 trash |
| `projects/` | `/projects` · `.../admin` | Project | 作品列表 |
| `resources/` | `/resources` · `.../admin` | TechResource | 技术资源 |
| `share/` | `/share` · `.../admin` | ShareItem | 分享条目 |
| `bookmarks/` | `/bookmarks` · `.../admin` | Bookmark | 书签 |
| `notes/` | `/notes` · `/notes/:slug` · `.../admin` | Note | Markdown；前端 `utils/markdown.ts`（marked + DOMPurify） |
| `about/` | `/about` · `/about/admin` | AboutProfile | 个人简介；Home/Desk 也会读 |
| `tools/` | `/tools` · 子工具页 | 多数无后端；进货单 OCR 需 JWT | `config/toolsCatalog.ts` + `utils/`；OCR → `POST /api/tools/purchase-orders/ocr` |
| `auth/` | `/login` | AuthController | `stores/auth`、`utils/tokenStorage` |
| `admin/` | `/admin` | — | 管理入口 hub，链到各 `/*/admin` |

**特例说明：**

- **`tools`**：没有 `services/` 调 API——刻意做成「浏览器本地工具」，降低后端面。
- **`desk` / `home`**：编排型页面，数据来自其它模块 API，避免再造一套「首页专用后端」。
- **`admin`**：只有 views，不重复实现 CRUD——真正编辑在各模块 AdminView。

### 3.5 前端「我要改 X」速查

| 你想… | 优先打开 |
|-------|----------|
| 加一个侧栏菜单 | `config/nav.ts` → `router/index.ts` → 新 `modules/...` |
| 改公开列表样式 | `modules/<m>/views/*View.vue` + 必要时 `assets/main.css` |
| 改管理页字段 | AdminView + `types` + `services` + 后端 DTO/Entity |
| 改登录后跳转 / 未登录拦截 | `router/index.ts` + `modules/auth/` |
| 改全站字体色板 | `assets/main.css` |
| 加一个纯前端小工具 | `modules/tools/`（catalog + view + utils） |

---

## 4. 后端 `backend/demo/`

### 4.1 工程壳

| 路径 | 作用 |
|------|------|
| `pom.xml` | Maven 依赖（Web、JPA、Security、MySQL…） |
| `mvnw` / `mvnw.cmd` | 无本地 Maven 也能构建 |
| `Dockerfile` | 多阶段构建可执行 jar |
| `src/main/resources/application.yml` | 端口、数据源、JPA、JWT、管理员默认值 |
| `src/test/...` | 基础启动测试 |

### 4.2 包结构 `com.jasper.platform`

```
com.jasper.platform/
├── PlatformApplication.java     # 启动类
├── common/                      # 跨模块：全局异常处理等
├── config/                      # Security + 各模块 DataInitializer（种子数据）
├── security/                    # JWT 滤镜、JwtService、UserDetails
├── controller/                  # HTTP 入口（薄）
├── service/                     # 业务规则、软删/恢复、排序
├── repository/                  # Spring Data JPA
├── entity/                      # 表映射 + 枚举（PublishStatus 等）
└── dto/                         # 入参/出参 record，不把 Entity 直接甩给前端
```

**为什么按层而不是按模块分子包？**

当前体量下，**按技术层平铺 + 文件名带业务前缀**（如 `BookmarkController`）已经够清晰；前后端模块名对齐即可。若模块暴增，可再演进为 `bookmark/controller` 等子包——现在不必提前拆。

| 层 | 职责 | 不要放什么 |
|----|------|------------|
| `controller` | 路由、鉴权由 Security 管、调用 service、返回 DTO | 复杂业务、直接操作 Repository（除非极简） |
| `service` | 校验、状态机（ACTIVE/INACTIVE）、trash/restore | HTTP 细节 |
| `repository` | 查询方法 | 业务分支 |
| `entity` | 表字段与枚举 | API 形状（用 DTO） |
| `dto` | 前后端契约 | 持久化注解 |
| `config/*DataInitializer` | 空库时灌样例 | 运行时业务逻辑 |
| `security` + `config/SecurityConfig` | JWT、哪些 GET 匿名 | 具体 CRUD 规则 |

### 4.3 与前端模块的对应关系

| 前端 modules | 后端主要类（命名线索） |
|--------------|------------------------|
| navigation | `Navigation*`、`NavCategory*` |
| projects | `Project*` |
| resources | `TechResource*` / `Resource*` |
| share | `ShareItem*` / `Share*` |
| bookmarks | `Bookmark*` |
| notes | `Note*` |
| about | `About*`（含 `DeskVisibility` 等与 Desk 相关字段） |
| auth | `Auth*`、`AdminUser*`、`security/*` |
| （基础设施） | `HealthController` |

**软删除惯例：** 多数内容实体用状态字段（如 `INACTIVE`）表示进回收站；对应 `GET .../trash` + `POST .../restore`。改「删除行为」时看对应 `*Service`，不要只改前端。

**匿名可读白名单：** 只在 `SecurityConfig` 里放行必要的 `GET`。新增公开列表 API 时，**必须同时改这里**，否则前端游客会收到 401。

### 4.4 后端「我要改 X」速查

| 你想… | 优先打开 |
|-------|----------|
| 加一张业务表 | `entity` → `repository` → `dto` → `service` → `controller` →（可选）`*DataInitializer` → `docs/sql/schema.sql` |
| 改校验 / 排序 / 软删 | `service` |
| 改 JSON 字段名 | `dto` + 前端 `types` + `services` |
| 允许游客读新接口 | `SecurityConfig` |
| 改默认管理员 / JWT | `application.yml` 与 Docker `.env` |
| 改首次启动样例数据 | 对应 `config/*DataInitializer` |

---

## 5. 文档与运维

### 5.1 `docs/`

```
docs/
├── plan/                 # 产品与工程规划（怎么做、做到哪）
│   ├── 项目要求.md       # ★ 总执行规则（任务节奏、禁止事项）
│   ├── 01–10-*.md        # 早期规划与教案（过程文档，现状以仓库为准）
│   ├── 11-界面与Desk要求.md  # 当前 UI/Desk 已确认决断
│   └── README.md         # 规划索引 +「你现在在哪」
├── architecture/         # 技术真相
│   ├── architecture.md   # 模块与 API 清单
│   └── directory-structure.md  # 本文：目录与改动路径
├── ops/                  # 怎么跑、怎么备份、怎么上云、怎么验收
│   ├── local-setup.md
│   ├── docker.md
│   ├── server-deploy.md  # Ubuntu VPS + HTTPS + 发布习惯
│   ├── caddy.Caddyfile.example
│   ├── backup.md
│   ├── delivery-checklist.md
│   └── README.md
└── sql/schema.sql        # 表结构参考（运行时以 JPA update + 种子为准）
```

| 文档类型 | 何时读 |
|----------|--------|
| `项目要求.md` | 让 AI/自己执行任务前的规则 |
| `11-界面与Desk要求.md` | 改壳、Home、Desk、导航信息架构 |
| `architecture.md` | 查「有没有这个 API / 表」 |
| **本文** | 查「文件在哪、为什么、改哪」 |
| `ops/*` | 端口打不通、Compose、上云、备份、验收勾选 |

### 5.2 Docker / 脚本 / 环境

| 路径 | 作用 |
|------|------|
| `docker-compose.yml` | `mysql` → `backend` → `nginx`；默认对外 **8088** |
| `.env.example` | Compose 变量模板 |
| `frontend/nginx.conf` | 容器内静态站 + `/api` 反代 |
| `scripts/deploy.sh` | 云主机：`git pull` + rebuild + health |
| `scripts/backup-mysql.sh` | Linux mysqldump（可 cron） |
| `scripts/backup-mysql.ps1` | Windows mysqldump |
| `backups/*` | 本地/服务器备份产物（gitignore） |

IDE 日常开发：**Vite :5173 + Spring :8080 + 本机 MySQL**。  
Compose：**只暴露 8088**，适合「整站像上线一样」验证；云上见 `docs/ops/server-deploy.md`。

---

## 6. 一张图：请求怎么穿过目录

以「游客打开书签页」为例：

```
BookmarksView.vue
  → bookmarkService.ts
    → services/http.ts          （无 token 也行）
      → GET /api/bookmarks
        → BookmarkController
          → BookmarkService       （只返回 ACTIVE）
            → BookmarkRepository
              → MySQL bookmark
```

以「管理员软删一条」为例：

```
BookmarksAdminView.vue
  → bookmarkService.delete(...)
    → http + Bearer token
      → DELETE /api/bookmarks/{id}   （需认证，见 SecurityConfig）
        → Service 标 INACTIVE
```

---

## 7. 新增一个业务模块的推荐顺序

按这个顺序改，目录会保持干净：

1. **后端**：Entity → Repository → DTO → Service → Controller →（可选）DataInitializer  
2. **安全**：若公开列表，在 `SecurityConfig` 增加对应 `GET` permitAll  
3. **前端**：`modules/<name>/{types,services,views}`  
4. **路由**：`router/index.ts`（公开 + `meta.requiresAuth` 的 admin）  
5. **导航**：`config/nav.ts`；需要的话 `AdminHubView` 加入口  
6. **文档**：`architecture.md` 补一节；必要时更新 delivery-checklist / schema.sql  
7. **验收**：公开可读、登录可写、trash/restore（若采用同一惯例）

纯前端工具（像 Tools）：跳过 1–2，只做 3–5（挂在 `modules/tools`）。

---

## 8. 刻意不做（避免目录长歪）

- 不把业务 Vue 塞进 `components/` 根下——业务进 `modules/`。
- 不在 View 里直接 `axios`——走 `services` + 共享 `http`。
- 不把 Entity 当 API 返回——用 `dto`。
- 不在没确认前引入微服务 / 多仓拆分——单仓前后端已够长期扩展。

---

## 9. 建议你怎么用这份文档

1. **第一次**：只读第 1、2、3.2、4.2、7 节，建立地图。  
2. **动手改功能**：用第 3.5 / 4.4 速查表跳文件。  
3. **加新模块**：按第 7 节清单打勾。  
4. **查接口细节**：回到 [architecture.md](./architecture.md)。

当你改完一个模块后，若发现「目录约定」有新惯例，把惯例补进本文第 3.4 或第 7 节——让文档和仓库一起长。
