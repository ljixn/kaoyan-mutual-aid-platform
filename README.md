# 考研互助平台

[![CI](https://github.com/ljixn/kaoyan-mutual-aid-platform/actions/workflows/ci.yml/badge.svg)](https://github.com/ljixn/kaoyan-mutual-aid-platform/actions/workflows/ci.yml)

考研资讯、经验分享、资料共享、二手交易、论坛和个性化推荐的一体化平台。

本阶段的重点不是换框架，而是让别人能**启动、操作、测试和核对**这个项目。管理端继续使用 Vue 2，用户端继续使用原生 HTML + Vue 2，后端保持 JDK 8 / Spring Boot 2.2.2。

## 界面展示

以下均为真实运行项目后截取的界面（后端连接 MySQL 并加载演示种子数据；支付为系统内模拟余额支付）：

| 用户端首页 | 资料共享与个性化推荐 |
| --- | --- |
| ![用户端首页](docs/screenshots/user-home.jpg) | ![资料列表与为你推荐](docs/screenshots/material-recommend.jpg) |
| 用户端首页（登录态导航与平台介绍） | 资料共享页「为你推荐」列表（学科主题封面与归一化匹配度） |

| 确认订单与模拟支付 | 支付成功后的我的订单 |
| --- | --- |
| ![确认订单页](docs/screenshots/order-confirm.png) | ![我的订单列表](docs/screenshots/orders-paid.png) |

| 管理端离线评估与推荐指标 | 管理端资料列表与审核状态 |
| --- | --- |
| ![推荐离线评估指标](docs/screenshots/admin-recommendation.png) | ![管理端资料列表](docs/screenshots/admin-material-list.png) |

本地复现步骤与演示账号见下方“最快验收”和“演示账号”，或查阅 [docs/ACCEPTANCE.md](docs/ACCEPTANCE.md)。

## 最快验收

### 方式一：Docker 一键启动（推荐）

只需要安装 Docker Desktop，不需要另外安装 MySQL、JDK 或 Node.js。

```powershell
Copy-Item .env.example .env
docker compose --env-file .env up --build -d
docker compose --env-file .env ps
```

等待 `app` 显示 healthy 后访问：

- 用户端：<http://localhost:8080/postgraduate/front/index.html>
- 管理端：<http://localhost:8080/postgraduate/backend/index.html>
- 用户端登录：<http://localhost:8080/postgraduate/front/pages/login/login.html>
- 备用登录页：<http://localhost:8080/postgraduate/login.html>

Compose 会创建隔离的 MySQL 8 数据库，执行完整建表脚本和脱敏演示数据，再启动后端。MySQL 仅保存在 Docker 数据卷中，不依赖电脑里原有的数据库。

```powershell
# 查看启动失败原因
docker compose --env-file .env logs app

# 停止；再加 -v 才会删除演示数据库
docker compose --env-file .env down
```

`.env.example` 中只有本地演示配置，不包含真实账号、邮箱、手机号或线上密钥。请勿将 `.env` 中的演示密码用于生产环境。

### 方式二：沿用本地 MySQL 重启后端

本地需要 JDK 8 或 JDK 21（已显式配置 Lombok 注解处理，两种环境均可编译）；Docker 构建固定使用 JDK 8。已有前三阶段数据库时，先备份，再使用 Flyway 自动升级，不需要删除原数据。数据库账号需要对目标库拥有建表和改表权限。

```powershell
$env:DB_URL='jdbc:mysql://localhost:3306/kaoyan_platform?characterEncoding=utf-8&serverTimezone=Asia/Shanghai&useSSL=false'
$env:DB_USERNAME='root'
$env:DB_PASSWORD='你的本地数据库密码'
mvn -f postgraduate_mutual_platform/pom.xml spring-boot:run
```

第一次启动会执行 `src/main/resources/db/migration` 中的版本化 SQL，后续重启只执行尚未应用的新版本。不要对同一数据库手工重复执行 `database/` 下的旧补丁。

`V3` 会为订单、地址、购物车及主要归属表补充角色列，使 `(用户ID, 角色)` 共同标识用户主体。旧数据会自动按账号表回填；若历史库存在学生与教师同 ID 的歧义数据行，默认优先归入 `student`，升级已有业务库前请先备份核对。

另开终端启动管理端开发服务器：

```powershell
Set-Location admin-ui
npm ci
npm run serve
```

管理端开发地址为 <http://localhost:8081/>。上传文件默认保存在启动目录的 `static/upload`，可用 `UPLOAD_DIR` 改为绝对路径。

## 演示账号

以下账号仅随 Docker 全新演示库提供，不会写入你已有的本地数据库。

| 角色 | 账号 | 密码 | 可以演示 |
| --- | --- | --- | --- |
| 管理员 | `demo_admin` | `DemoPass123!` | 内容审核、分类配置、推荐统计和离线指标 |
| 考生 | `demo_student` | `DemoPass123!` | 浏览资料、下单、模拟余额支付、收货地址 |
| 另一考生 | `demo_peer` | `DemoPass123!` | 越权访问、卖家视角、不同用户数据隔离 |
| 教师 | `demo_teacher` | `DemoPass123!` | 教师登录及共享业务 |

`demo_student` 有演示余额、收货地址和可购买商品。支付只是数据库内的余额变化，**不是真实微信支付或支付宝**。完整点击步骤见 [docs/ACCEPTANCE.md](docs/ACCEPTANCE.md)。

## 自动化验证

```powershell
# 不需要数据库：领域逻辑、权限、推荐算法等单元测试
mvn -f postgraduate_mutual_platform/pom.xml test

# 安装并启动 Docker Desktop 后：额外运行真实 MySQL Testcontainers 测试
mvn -f postgraduate_mutual_platform/pom.xml verify

# 单独运行推荐离线评估（包括固定 2,400 条交互规模样本）
mvn -f postgraduate_mutual_platform/pom.xml -Dtest=OfflineEvaluatorTest test

# 管理端代码检查及生产构建
Set-Location admin-ui
npm ci
npm run lint
npm run test:unit
npm run build

# Docker Compose 已启动时：真实浏览器登录与登出验证
npx playwright install chromium
npm run test:e2e
```

Testcontainers 会临时启动一个 MySQL 容器（也可用 `TEST_DB_URL`、`TEST_DB_USERNAME`、`TEST_DB_PASSWORD` 显式指向隔离测试库），覆盖他人地址越权、跨角色同 ID 隔离、重复下单、资料购买行为入库、余额不足回滚、并发购买以及推荐冷启动/候选边界。测试结束自动清理容器，不会修改本地数据库；没有 Docker 且未配置测试库地址时集成测试明确跳过，而不是伪造通过结果。

GitHub Actions 在 push / pull request 时执行后端测试、前端 lint、单元测试和构建，并通过 Compose 启动整套系统做 HTTP 冒烟检查和真实浏览器测试。配置位于 `.github/workflows/ci.yml`，本地 compose 冒烟脚本位于 `scripts/smoke-test.sh`。

Playwright 包含 6 条连真实后端的浏览器测试：管理端匿名路由拦截、管理端登录/登出与旧 Token 失效、管理端列表默认 `sort=id` 请求无 400 且正常渲染数据、用户端真实购买与同幂等键不重复扣款、用户端退出撤销服务端 Token、跨考生订单越权拒绝及购物车单选结算。运行时需要已启动的 Compose 演示后端（用户端默认访问 `http://localhost:8080/postgraduate`，可用 `FRONT_E2E_BASE_URL` 覆盖）。推荐评估规模测试使用固定生成的 120 名用户、240 个资源和 2,400 条交互，执行按时间切分的协同过滤与热门基线对比，并输出目录覆盖率和本机单用户推荐计算耗时。合成数据用于验证流程与可重复性，不代表线上用户效果；耗时也只适合在同一环境对比。

当前后端 54 个单元测试通过；19 个真实 MySQL 集成测试由 CI 的 Testcontainers（或本地 `TEST_DB_URL` 隔离库）执行；管理端 lint、CRUD 单元测试、生产构建和 6 条真实后端 Playwright 用例均已纳入自动化验证。

历史核验记录：提交 `30038ba` 的 [GitHub Actions 运行](https://github.com/ljixn/kaoyan-mutual-aid-platform/actions/runs/46572760153) 曾通过当时三项检查；最新提交的真实验证结果以 README 顶部 CI 徽章及 [GitHub Actions 列表](https://github.com/ljixn/kaoyan-mutual-aid-platform/actions/workflows/ci.yml) 为准。

## 架构与核心流程

```mermaid
flowchart LR
    U[考生 / 教师浏览器] --> F[静态用户端]
    A[管理员浏览器] --> V[Vue 2 管理端]
    F --> H[统一请求层 / Token]
    V --> H
    H --> S[Spring Security 鉴权]
    S --> C[Controller / Service]
    C --> T[事务、权限及幂等校验]
    T --> M[(MySQL 8)]
    C --> R[行为聚合与推荐]
    R --> M
    M --> L[Flyway 版本化迁移]
```

```mermaid
sequenceDiagram
    participant B as 买家
    participant API as 下单接口
    participant DB as MySQL 事务
    B->>API: 商品、数量、地址、幂等键
    API->>DB: 锁定商品和账户，检查地址归属
    alt 已存在相同幂等键
        DB-->>B: 返回原订单，不重复扣款
    else 余额或库存不足
        DB-->>B: 整笔回滚，不生成成功订单
    else 校验通过
        DB->>DB: 条件扣余额、扣库存、保存价格快照
        DB-->>B: 返回模拟支付订单
    end
```

推荐链路为“浏览/收藏/评分/购买行为 → 去重和时间衰减 → 协同过滤 → 冷启动热门补充 → 按批次发布”。后台只展示真实统计及时间切分离线评估，不编造提升率。

## 目录与配置

- `admin-ui`：Vue 2 + Element UI 管理端；包含公共请求层、路由鉴权和通用 CRUD 组件。
- `postgraduate_mutual_platform`：Spring Boot + MyBatis 后端及静态用户前台。
- `postgraduate_mutual_platform/src/main/resources/db/migration`：完整脱敏 DDL 和 Flyway 迁移。
- `database`：面向前三阶段旧库的补丁；新环境以 Flyway 为准。
- `.env.example`：可提交的环境变量模板；真实 `.env` 已被 `.gitignore` 排除。
- `compose.yml`：MySQL、迁移、后端、前端构建及健康检查的一键编排。

| 配置 | 默认值 / 说明 |
| --- | --- |
| `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` | MySQL 连接；普通运行模式必须显式设置，Compose 演示模式提供隔离数据库配置 |
| `MYSQL_DATABASE`、`MYSQL_ROOT_PASSWORD` | Compose 全新演示库名称与 root 密码 |
| `CORS_ALLOWED_ORIGINS` | 允许的前端源，多个源以逗号分隔 |
| `UPLOAD_DIR` | 上传目录，默认 `static/upload` |
| `DEMO_RECHARGE_ENABLED` | 测试充值开关，默认 `false`，生产禁止开启 |
| `RECOMMENDATION_TOP_K` 等 | 推荐条数、行为阈值、时间衰减和评估参数 |

新密码使用 BCrypt，长度至少 8 位；历史明文密码仅用于兼容登录，验证成功后会立即迁移为 BCrypt。学生、教师和管理员在各自端退出都会先请求服务端撤销 Token，再清理本地会话；受保护的登出接口不能匿名调用。订单、地址、购物车及主要归属校验同时使用用户 ID 与角色，避免跨角色分表 ID 相同时串数据。携带过期或无效 Token 访问公开浏览接口会按匿名用户处理，访问受保护接口仍返回 401。上传限制 5MB 并校验文件头，富文本经过白名单过滤。接口使用 HTTP 400/401/403/404/409/413 区分参数错误、未登录、越权、不存在、状态冲突和文件过大。

## 原项目与个人改动

原项目：<https://github.com/Qingshuai2001/Postgraduate-Entrance-Exam-Mutual-Aid-Platform->。原始代码提供基础前后台页面、CRUD、交易和内容模块。本仓库当前工作区在此基础上的个人改动如下，不将原项目功能声称为个人原创。

- **安全与数据一致性**：Token/RBAC、资源归属校验、服务端计价、订单幂等、库存与余额事务、上传及富文本校验。
- **推荐闭环**：行为去重、时间衰减、冷启动、批次发布和真实离线评估。
- **工程可验证性（本阶段）**：完整脱敏 SQL、Flyway、环境变量模板、Compose、Testcontainers、GitHub Actions 和验收文档。
- **前端可维护性（本阶段）**：统一请求与错误处理、路由鉴权、通用 CRUD 组件；保留 Vue 2，避免无收益重写。

## 在线 Demo / 录屏

当前尚未部署公网 Demo，也未附真实录屏，因此不提供虚构链接。可用 Docker 在本地完整演示，并按 [docs/DEMO_SCRIPT.md](docs/DEMO_SCRIPT.md) 录制约 3 分钟视频。发布后可在此处补充实际 URL 和录屏文件链接。

旧版 Spring Boot / Vue 2 等技术栈仍有版本包袱；本次没有为了“技术新”机械升级。生产部署前仍应单独规划依赖升级、真实支付、密钥管理和安全回归。
