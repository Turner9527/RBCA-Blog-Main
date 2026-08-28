# RBCA-Blog —— 博客 + RBAC 后台管理系统

一个前后端分离的全栈项目：既有面向访客的**博客前台**（文章浏览、点赞、评论、个人主页），也有面向管理员的**后台管理系统**（用户 / 角色 / 菜单管理、文章审核）。后端拆分为**主服务**与**互动服务**两个 Spring Boot 应用：两者通过**共享 Redis** 实现跨服务登录态，通过 **HTTP 回调**实现服务间的数据互补。

## 目录

- [1. 项目组成](#1-项目组成)
- [2. 技术栈](#2-技术栈)
- [3. 系统架构](#3-系统架构)
- [4. 目录结构](#4-目录结构)
- [5. 环境要求](#5-环境要求)
- [6. 快速启动](#6-快速启动)
- [7. 核心流程详解](#7-核心流程详解)
  - [7.1 登录认证流程](#71-登录认证流程)
  - [7.2 RBAC 权限模型与校验](#72-rbac-权限模型与校验)
  - [7.3 文章发布 → 审核 → 公开](#73-文章发布--审核--公开)
  - [7.4 评论与点赞（跨服务）](#74-评论与点赞跨服务)
  - [7.5 个人主页与头像上传](#75-个人主页与头像上传)
- [8. 数据库设计](#8-数据库设计)
- [9. 端口与代理对照](#9-端口与代理对照)
- [10. 默认账号](#10-默认账号)
- [11. 主要接口速查](#11-主要接口速查)
- [12. 注意事项](#12-注意事项)

## 1. 项目组成

| 模块 | 目录 | 说明 | 端口 |
|---|---|---|---|
| 主后端 demo | `demo/` | 登录认证、RBAC 权限、文章、个人主页 | 8080（context-path `/dev-api`） |
| 前端 demo-vue | `demo-vue/` | Vue 3 单页应用（博客前台 + 管理后台） | 5173 |
| 互动服务 interaction-service | `interaction-service/` | 评论、点赞 | 8081 |

> 三个模块是三个独立的目录 / Git 仓库。本 README 位于**主后端（demo）**仓库中。

## 2. 技术栈

### 后端（demo / interaction-service）

| 技术 | 用途 |
|---|---|
| JDK 17 + Spring Boot（spring-boot-starter-parent 4.1.0） | 基础框架 |
| MyBatis-Plus（3.5.x） | ORM，自动填充 create_time / update_time |
| MySQL | 主库 `springboot-demo`，互动库 `interaction_db` |
| Redis | Sa-Token 会话存储 + 业务缓存工具 |
| Sa-Token | 登录认证 / 角色 / 权限校验 |
| Spring Security Crypto | BCrypt 密码加密 |
| flexmark | Markdown → HTML 渲染（表格、删除线、任务列表） |
| springdoc-openapi | Swagger 接口文档 |

### 前端（demo-vue）

| 技术 | 版本/说明 |
|---|---|
| Vue 3.5 + Vite 8 | 构建框架 |
| Element Plus 2.14 | UI 组件库（中文语言包） |
| Pinia | 状态管理（登录态、用户信息、权限、菜单） |
| Vue Router 5 | 路由 + 全局守卫 |
| Axios | HTTP 请求封装 |

## 3. 系统架构

```mermaid
flowchart LR
    U[浏览器用户] --> V[Vue 前端 :5173]
    V -->|"/dev-api 代理"| D[主后端 demo :8080/dev-api]
    V -->|"/interaction 代理"| I[互动服务 :8081]
    D --> M[(MySQL: springboot-demo)]
    D --> R[(Redis)]
    I --> MI[(MySQL: interaction_db)]
    I --> R[(Redis)]
    I -->|"RestTemplate 回调 /public/profile/{id}"| D
```

三个关键设计：

1. **前端代理**：开发环境下由 Vite 代理转发，`/dev-api/*` → 主后端，`/interaction/*` → 互动服务（转发时去掉 `/interaction` 前缀）。
2. **跨服务登录态**：两个后端连接同一个 Redis、使用相同的 Sa-Token 配置（token 名 `satoken`），主服务签发的 token 在互动服务同样有效，互动服务无需再建一套登录体系。
3. **服务间回调**：互动服务展示评论时，通过 `UserClient`（RestTemplate）回调主服务的公开接口 `/public/profile/{id}` 获取评论用户的昵称与头像。

## 4. 目录结构

```text
demo/                                   # 主后端
├── pom.xml / mvnw(.cmd)
├── src/main/java/com/example/demo/
│   ├── controller/    # Auth / Article / Profile / SysUser / SysRole / SysMenu / User
│   ├── service/       # 业务接口 + impl（含 StpInterfaceImpl 权限加载）
│   ├── mapper/        # MyBatis-Plus Mapper
│   ├── Entity/        # 实体（SysUser / SysRole / SysMenu / Article / User ...）
│   ├── dto/ vo/       # 请求 / 响应对象
│   ├── config/        # SaToken / Redis / MyBatisPlus / SpringDoc / Web / DataInitializer
│   ├── handler/       # 全局异常处理、字段自动填充
│   ├── aspect/        # 日志切面（LogAspect）
│   └── util/          # RedisUtil
├── src/main/resources/
│   ├── application.yaml / application-dev.yaml / application-prod.yaml
│   └── sql/           # init.sql、migration_avatar.sql、migration_profile.sql
└── uploads/avatar/    # 上传的头像（运行时生成）

demo-vue/                               # 前端
├── package.json / vite.config.js       # 依赖 / 开发代理
└── src/
    ├── main.js / App.vue
    ├── router/index.js                 # 路由 + 守卫
    ├── stores/user.js                  # Pinia：登录态
    ├── utils/request.js                # 主后端请求封装（带 satoken）
    ├── utils/interactionRequest.js     # 互动服务请求封装（带 satoken）
    ├── layout/                         # BlogLayout（博客）/ LayoutView（管理端）
    ├── views/                          # login / blog 前台 / system 后台 / profile
    └── components/

interaction-service/                    # 互动服务
├── pom.xml / mvnw(.cmd)
└── src/main/java/com/example/interaction/
    ├── controller/    # CommentController / LikeController
    ├── client/        # UserClient（回调主服务）
    ├── service/ mapper/ entity/ dto/ vo/
    ├── config/        # RestTemplateConfig、MyMetaObjectHandler
    └── resources/     # application.yaml、sql/schema.sql
```

## 5. 环境要求

- JDK 17+
- Maven（或直接使用项目自带的 `mvnw` / `mvnw.cmd`）
- Node.js `^22.18 || >=24.12`
- MySQL 8.x（本地 `root / 123456`，可自行修改配置）
- Redis（默认 `127.0.0.1:6379`）

## 6. 快速启动

前置条件：MySQL、Redis 已启动。

### 6.1 初始化数据库

```sql
-- 1) 主库：手动创建数据库（库名见 demo 的 application-dev.yaml）
CREATE DATABASE springboot-demo DEFAULT CHARACTER SET utf8mb4;
-- 然后执行 demo/src/main/resources/sql/init.sql 建表
-- 旧库升级：把 migration_avatar.sql、migration_profile.sql 里的 ALTER 语句补执行
```

```sql
-- 2) 互动库：直接执行 interaction-service/src/main/resources/sql/schema.sql
--    （脚本内含 CREATE DATABASE interaction_db 与建表语句）
```

### 6.2 启动两个后端

```bash
# 主后端（8080）
cd demo
mvnw.cmd spring-boot:run        # Windows；Linux/macOS 用 ./mvnw spring-boot:run

# 互动服务（8081）
cd interaction-service
mvnw.cmd spring-boot:run
```

> 主后端启动时会自动执行 `DataInitializer`，**幂等**地补齐默认用户 / 角色 / 菜单数据（admin、zhang、guest 等）。

### 6.3 启动前端

```bash
cd demo-vue
npm install
npm run dev
```

### 6.4 访问入口

| 入口 | 地址 |
|---|---|
| 博客前台 | http://localhost:5173/blog |
| 登录页 | http://localhost:5173/login（演示账号 zhang / 123456 已预填） |
| 管理后台 | 登录后自动进入 /home，或访问 /system/user 等 |
| 后端接口文档（Swagger） | http://localhost:8080/dev-api/swagger-ui.html |

## 7. 核心流程详解

### 7.1 登录认证流程

```mermaid
sequenceDiagram
    participant U as 浏览器
    participant F as Vue 前端
    participant D as 主后端 demo
    participant R as Redis
    U->>F: 输入账号密码
    F->>D: POST /auth/login { username, password }
    D->>D: 查 sys_user → BCrypt 校验 → 检查 status
    D->>R: StpUtil.login(userId)，token 写入 Redis
    D-->>F: 返回 tokenValue
    F->>F: localStorage 存 token，再调 /auth/info、/auth/menus
    D-->>F: 用户信息 + 权限列表 + 角色列表 + 菜单树
    Note over F,D: 后续请求由 axios 拦截器自动携带 satoken 请求头
```

要点：

- **登录**：`AuthController#login` 按用户名查 `sys_user`，用 `BCryptPasswordEncoder` 校验密码，校验通过后 `StpUtil.login(userId)` 签发 token（存 Redis），返回 `tokenValue`。
- **token 传递**：前端 `utils/request.js` / `interactionRequest.js` 的请求拦截器从 `localStorage` 读 token，放入 `satoken` 请求头。
- **全局鉴权**：`SaTokenConfig` 的 `SaServletFilter` 对 `/**` 统一执行 `StpUtil.checkLogin()`，放行以下路径：
  - `/auth/login`、`/auth/isLogin`（登录相关）
  - `/public/**`（公开接口：文章列表 / 详情、个人主页）
  - `/swagger-ui/**`、`/v3/api-docs/**`（接口文档）
- **登录状态接口**：`/auth/info` 返回用户信息 + 权限列表 + 角色列表；`/auth/menus` 返回当前用户的菜单树（前端据此渲染侧边栏）。
- **前端守卫**：`router/index.js` 的 `beforeEach` 根据 `localStorage` 里的 token 和 roles 判断：未登录访问管理端 → 跳登录页；非 admin 访问管理端 → 跳博客；已登录访问登录页 → 自动跳转。
- **401 处理**：主后端请求的响应拦截器发现 401 会清除 token 并跳转 `/login`。

### 7.2 RBAC 权限模型与校验

```mermaid
erDiagram
    sys_user ||--o{ sys_user_role : "拥有"
    sys_role ||--o{ sys_user_role : "被分配"
    sys_role ||--o{ sys_role_menu : "拥有"
    sys_menu ||--o{ sys_role_menu : "被分配"
```

五张表：`sys_user`（用户）、`sys_role`（角色）、`sys_menu`（菜单/权限点）、`sys_user_role`（用户-角色）、`sys_role_menu`（角色-菜单）。

权限加载（`StpInterfaceImpl`）：

1. 按 `userId` 查 `sys_user_role` 得到角色 id 列表；
2. 按角色 id 查 `sys_role_menu` 得到菜单 id 列表；
3. 按菜单 id 查 `sys_menu`，取出 `perms` 字段（如 `system:user:list`）作为权限标识，`role_key` 作为角色标识。

代码中的校验方式：

| 注解 / API | 示例 | 说明 |
|---|---|---|
| `@SaCheckRole("admin")` | 文章审核接口 | 需要 admin 角色 |
| `@SaCheckPermission("system:user:list")` | 用户管理分页 | 需要具体权限点 |
| `StpUtil.hasRole("admin")` | 文章删除 | 代码内判断角色 |

初始化数据（`DataInitializer`，启动时幂等补齐）：

- 用户：`admin/123456`（管理员）、`zhang/123456`（张三）、`guest/123456`（访客，不分配角色）
- 角色：`admin`（超级管理员）、`common`（普通用户）
- 菜单：系统管理 → 角色管理 / 菜单管理 / 用户管理（各含查询/新增/修改/删除四个权限点），全部菜单分配给 admin 角色；admin、zhang 都绑定 admin 角色

### 7.3 文章发布 → 审核 → 公开

```mermaid
stateDiagram-v2
    [*] --> PENDING: 作者发布
    PENDING --> APPROVED: 管理员审核通过
    PENDING --> REJECTED: 管理员审核驳回
    REJECTED --> PENDING: 作者编辑后重新提交
    APPROVED --> [*]
```

- **发布**：作者在 `/blog/write` 写作 → `POST /article` 保存，状态 `PENDING`（待审核）。写作页支持 Markdown 预览（`POST /article/preview`）和本地草稿（localStorage `article_draft`）。
- **我的文章**：`GET /article/my` 只返回当前作者的文章（状态含待审核/已通过/被驳回）。
- **审核**：管理员在 `/article/audit` 查看审核列表（可按状态过滤）→ `PUT /article/{id}/audit` 通过（`APPROVED`）或驳回（`REJECTED`，附审核意见），并记录 `audit_time`。
- **公开**：博客前台 `GET /public/article`（已通过列表）与 `GET /public/article/{id}`（已通过详情）只展示 `APPROVED` 的文章，详情正文由 flexmark 渲染为 HTML（`contentHtml`）。
- **编辑**：`PUT /article/{id}`，**仅作者本人、且仅 `REJECTED` 状态可编辑**，编辑后状态重置为 `PENDING` 重新进入审核。
- **删除**：`DELETE /article/{id}`，作者本人或 admin 可删除。

前端页面对应：`/blog`（列表）、`/blog/articles/:id`（详情+点赞+评论）、`/blog/write`（写作）、`/blog/my`（我的文章）、`/article/audit`（审核，admin）。

### 7.4 评论与点赞（跨服务）

互动服务独立部署（8081），拥有自己的数据库 `interaction_db`（`comment`、`like_record` 两张表）。前端通过 `/interaction` 代理访问。

```mermaid
sequenceDiagram
    participant F as Vue 前端
    participant I as 互动服务 :8081
    participant R as Redis
    participant D as 主后端 demo :8080
    F->>I: POST /comment（带 satoken 请求头）
    I->>R: StpUtil.getLoginIdAsLong() 校验登录态（共享 Redis）
    I->>I: 保存 comment
    I->>D: 查询评论时回调 /public/profile/{id} 取昵称头像
    D-->>I: userInfo { nickname, avatar }
    I-->>F: 评论列表（含昵称、头像、点赞数、是否已赞）
```

- **评论**：`POST /comment`（需登录）发表；`GET /comment/list` 分页查询，返回时通过 `UserClient` 回调主服务补齐昵称 / 头像，并统计点赞数与当前用户是否已赞。
- **点赞**：`POST /like/toggle` 点赞 / 取消（`like_record` 有 `(user_id, target_type, target_id)` 唯一键，点赞即插入、取消即删除）；`GET /like/count`、`GET /like/counts`（批量）、`GET /like/status` 查询点赞状态。`target_type` 支持 `ARTICLE` 与 `COMMENT`。
- **跨服务登录态**：两个服务配置相同的 Sa-Token（`token-name: satoken`）且共用同一个 Redis，因此互动服务能识别主服务签发的 token。若部署时 Redis 不一致，互动接口会提示未登录。
- **服务间调用**：`UserClient` 用 RestTemplate 调 `interaction.main-service-url`（默认 `http://localhost:8080/dev-api`）下的 `/public/profile/{id}`。

### 7.5 个人主页与头像上传

| 接口 | 说明 |
|---|---|
| `GET /public/profile/{id}` | 公开个人主页：用户资料 + 该用户已通过审核的文章列表（免登录） |
| `PUT /user/profile` | 修改个人资料（bio / github_url / bilibili_url），需登录 |
| `POST /user/avatar` | 上传头像：仅允许图片、≤5MB，保存到 `uploads/avatar/`，返回路径并写入 `sys_user.avatar` |

- 前端 `/blog/user/:id` 展示个人主页；本人访问时可编辑资料、上传头像。
- 头像文件通过 `WebConfig` 的静态资源映射暴露：`/uploads/**` → `{项目目录}/uploads/`。
- 评论 / 文章列表中展示的头像、昵称都来自 `sys_user` 表（公开主页接口或文章作者信息）。

## 8. 数据库设计

### 主库 `springboot-demo`（`sql/init.sql`）

| 表 | 关键字段 | 说明 |
|---|---|---|
| `sys_user` | id、username(唯一)、password(BCrypt)、nickname、bio、github_url、bilibili_url、avatar、status(1正常/0禁用)、create_time、update_time | 系统用户（登录/鉴权主体） |
| `sys_role` | id、role_name、role_key(唯一)、sort_order、status、remark | 角色 |
| `sys_menu` | id、parent_id、menu_name、menu_type(M目录/C菜单/F按钮)、path、component、perms、icon、sort_order、status | 菜单与权限点 |
| `sys_user_role` | user_id、role_id（联合主键） | 用户-角色 |
| `sys_role_menu` | role_id、menu_id（联合主键） | 角色-菜单 |
| `article` | id、title、content、author_id、status(PENDING/APPROVED/REJECTED)、audit_comment、audit_time、create_time、update_time | 文章 |

另有遗留示例表 `user`（`User` 实体 / `UserController` 使用，字段：id、name、age、email、create_time、update_time），`init.sql` 未包含，需自行建表。

### 互动库 `interaction_db`（`sql/schema.sql`）

| 表 | 关键字段 | 说明 |
|---|---|---|
| `comment` | id、article_id、user_id、content、create_time | 评论 |
| `like_record` | id、user_id、target_type(ARTICLE/COMMENT)、target_id、create_time，唯一键 `(user_id, target_type, target_id)` | 点赞记录 |

## 9. 端口与代理对照

| 服务 | 端口 | 说明 |
|---|---|---|
| demo-vue（前端） | 5173 | 开发服务器 |
| demo（主后端） | 8080 | context-path：dev=`/dev-api`，prod=`/api` |
| interaction-service | 8081 | 互动服务 |

前端开发代理（`vite.config.js`）：

| 前端请求 | 代理目标 |
|---|---|
| `/dev-api/**` | `http://localhost:8080/dev-api/**` |
| `/interaction/**` | `http://localhost:8081/**`（重写时去掉 `/interaction` 前缀） |

## 10. 默认账号

| 账号 | 密码 | 角色 | 说明 |
|---|---|---|---|
| admin | 123456 | admin | 超级管理员，拥有全部权限 |
| zhang | 123456 | admin | 管理员（登录页默认预填的演示账号） |
| guest | 123456 | 无 | 访客，未分配角色，用于测试无权限场景 |

> 密码通过 BCrypt 加密存储，以上初始账号由 `DataInitializer` 在启动时创建（已存在则跳过）。

## 11. 主要接口速查

### 认证与用户

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/auth/login` | 登录，返回 token | 公开 |
| GET | `/auth/isLogin` | 当前会话是否登录 | 公开 |
| GET | `/auth/info` | 当前用户信息 + 权限 + 角色 | 登录 |
| GET | `/auth/menus` | 当前用户菜单树 | 登录 |
| POST | `/auth/logout` | 退出登录 | 登录 |

### 文章

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/public/article` | 已通过文章分页 | 公开 |
| GET | `/public/article/{id}` | 已通过文章详情 | 公开 |
| POST | `/article` | 发布文章（PENDING） | 登录 |
| GET | `/article/my` | 我的文章 | 登录 |
| GET | `/article/{id}` | 自己文章的原始内容 | 作者 |
| PUT | `/article/{id}` | 编辑（仅 REJECTED） | 作者 |
| DELETE | `/article/{id}` | 删除 | 作者或 admin |
| GET | `/article/audit` | 审核列表 | admin |
| PUT | `/article/{id}/audit` | 审核通过/驳回 | admin |
| POST | `/article/preview` | Markdown 预览 | 登录 |

### 个人资料

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET | `/public/profile/{id}` | 公开个人主页 | 公开 |
| PUT | `/user/profile` | 修改资料 | 登录 |
| POST | `/user/avatar` | 上传头像 | 登录 |

### 系统管理（RBAC）

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| GET/POST/PUT/DELETE | `/system/user/**` | 系统用户管理（分页/新增/修改/删除/角色分配） | `system:user:*` |
| GET/POST/PUT/DELETE | `/system/role/**` | 角色管理 | `system:role:*` |
| GET/POST/PUT/DELETE | `/system/menu/**` | 菜单管理 | `system:menu:*` |

### 互动服务（评论 / 点赞）

| 方法 | 路径 | 说明 | 权限 |
|---|---|---|---|
| POST | `/comment` | 发表评论 | 登录 |
| GET | `/comment/list` | 评论分页列表 | 登录/公开读取 |
| POST | `/like/toggle` | 点赞 / 取消 | 登录 |
| GET | `/like/count` | 点赞数 | 公开 |
| GET | `/like/counts` | 批量点赞数 | 公开 |
| GET | `/like/status` | 当前用户是否已赞 | 登录/匿名 |

## 12. 注意事项

1. **Redis 必须一致**：两个后端必须连接同一个 Redis，Sa-Token 才能跨服务识别登录态。修改 Redis 地址时，`demo` 与 `interaction-service` 的 `application.yaml` 要同步修改。
2. **服务地址耦合**：`interaction-service` 通过 `interaction.main-service-url`（默认 `http://localhost:8080/dev-api`）回调主服务，改端口或 context-path 时需同步修改。
3. **数据库凭据**：配置里的 `root / 123456` 仅为本地开发；仓库公开前请确认不包含真实密码 / 密钥（参考 `.gitignore` 与上传前检查）。
4. **头像上传限制**：仅允许 `image/*`，大小 ≤5MB，保存到 `uploads/avatar/`。`uploads/` 为运行时产物，目前仓库里提交了两张示例头像，正式使用建议加入 `.gitignore` 并从版本库移除。
5. **文章编辑限制**：只有被驳回的文章才能编辑，编辑后重新进入 `PENDING` 审核。
6. **互动服务异常处理**：互动服务未配置全局异常处理器，未登录调用评论 / 点赞接口时由 Sa-Token 抛出异常按默认方式返回，前端 `interactionRequest` 也未做 401 跳转，后续可补充统一处理。
7. **Swagger**：接口文档已放行（`/swagger-ui/**`、`/v3/api-docs/**`），生产环境建议关闭或加权限。
8. **生产配置**：`application-prod.yaml` 的 context-path 为 `/api`，切换环境时注意与前端代理、`interaction.main-service-url` 保持一致。
