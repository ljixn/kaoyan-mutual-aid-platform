# 项目改进进度

> 更新日期：2026-12-24
> 记录口径：基于当前代码、README、Git 提交和本地验证结果；原项目已有的基础页面、CRUD 等功能不记作个人新增成果。

## 项目目标

把原有考研互助平台逐步改造成一个能运行、能演示、能验证且便于解释的全栈项目。当前重点是安全边界、交易数据一致性、推荐评估和自动化交付，而不是为了追新版本整体重写框架。

## 已完成改进

### 1. 登录、鉴权与安全

- 使用 Spring Security + 数据库存储的随机 Token 实现无状态请求认证，并按管理员、考生、教师角色控制路由权限。
- 在服务端校验资源归属，避免仅依靠前端隐藏按钮；补充未登录、无权限、资源不存在等明确 HTTP 状态响应。
- 新密码通过 BCrypt 保存，并设置密码长度要求；保留历史明文密码兼容路径，供本轮新增的登录迁移流程平滑升级。
- 管理员重置密码改为生成随机临时密码，密码哈希入库，仅在本次响应中展示，并设置 Cache-Control: no-store；更新失败时不返回临时密码。
- 上传功能限制文件大小并校验文件头；富文本通过白名单过滤。
- 清理已失效的 @IgnoreAuth 注解及无源码引用的 Shiro、Fastjson 依赖，减少鉴权实现歧义与不必要依赖。

### 2. 交易一致性与用户隔离

- 将下单校验和写入放进事务；服务端读取价格，检查地址归属、余额和库存。
- 使用幂等键处理重复提交，使相同请求不会重复创建订单或重复扣款；相同幂等键对应不同请求时拒绝处理。
- 通过库存、账户更新和事务回滚防止超卖、余额透支及失败订单残留。
- 增加卖家已完成订单查询及订单权限相关验证。
- 支付目前是系统内模拟余额变动，不是真实第三方支付。

### 3. 推荐链路与离线评估

- 构建行为采集、时间衰减、协同过滤、热门补位、推荐批次发布的基本闭环。
- 对重复行为设置去重窗口；新用户或协同结果不足时用热门资源补位。
- 推荐批次先完整生成再发布，避免新批次失败后清空旧推荐。
- 按行为时间进行训练/测试切分，比较协同过滤与热门基线；已报告 Precision@K、Recall@K、HitRate@K、NDCG@K，并显式处理冷启动与候选不足情况。
- 准备脱敏、可重复的推荐演示种子数据，支持从演示行为观察推荐结果。

### 4. 数据库与可启动性

- 新环境采用 Flyway 版本化迁移，提供完整脱敏建表脚本；保留旧库升级补丁并在文档中说明适用范围。
- 通过环境变量配置数据库连接；普通运行模式不再使用 root/123456 硬编码默认凭据。
- 提供 Docker Compose、隔离的 MySQL 演示库、健康检查、演示数据和环境变量模板。
- 提供本地验收说明、演示脚本及 HTTP 冒烟脚本；真实 .env 已加入忽略规则。

### 5. 前端可维护性

- 整理管理端公共请求和错误提示处理，统一处理 Token、超时、401/403 等结果。
- 增加管理端路由登录校验和权限检查；对订单动态路由权限做显式解析。
- 引入通用 CRUD 辅助组件/逻辑及对应单元测试，减少相似列表页重复代码。
- 用户端继续使用原项目技术栈，管理端继续使用 Vue 2；目前没有做无收益的大规模重写。

### 6. 工程化验证与文档

- 接入 GitHub Actions，运行后端测试、前端 lint/单测/构建、Compose 启动及 HTTP 冒烟检查。
- 后端使用 Testcontainers 编写真实 MySQL 集成场景，覆盖地址越权、重复下单、余额回滚、并发购买和推荐边界。
- 补充 README、验收清单、演示流程、环境变量说明及个人改造与原项目功能的区分。
- 清理无用导入和过期依赖，并在 README 中说明尚未部署公网 Demo、未接真实支付等边界。

## 本轮新增改进（2026-12-24）

### A. Token 登出闭环

- 学生、教师、管理员登出接口现在从请求上下文取得当前用户 ID，并调用 TokenService.revokeToken 删除该用户/角色的服务端 Token。
- 安全配置不再将登出路由放入匿名白名单；学生和教师登出分别要求对应角色，管理员登出由管理员路由规则保护。
- 管理端退出会先请求服务端撤销 Token，再清理浏览器本地会话并导航到登录页；服务端请求失败时提示用户，但仍清理本地状态。
- 删除已经被关闭且不再使用的学生/教师 autoLogin 路由，以及管理端对应的旧调用代码。
- 新增后端集成用例，覆盖匿名登出被拒绝、角色混用被拒绝以及三种角色登出后旧 Token 失效。

### B. 历史密码自动升级

- PasswordService 增加 BCrypt 哈希识别和是否需要迁移的判断。
- 三类账号成功通过旧明文密码校验后，先将密码重新编码为 BCrypt 并写回，再签发 Token；写回失败时不签发 Token。
- 已是 BCrypt 的账户不重复升级；新增密码服务和管理员登录迁移测试。

### C. 推荐规模指标

- 新增固定合成数据测试：120 名用户、240 个资源、2,400 条交互，按时间切分为 1,920 条训练交互和 480 条测试交互。
- 在现有推荐指标之外，增加目录覆盖率、推荐计算总耗时和平均单用户计算耗时；管理端离线评估页显示新增指标。
- 耗时仅是本机内存中推荐算法计算耗时，不含数据库和网络，不等同生产接口延迟。合成数据只验证流程与可复现性，不代表线上用户效果。

### D. 浏览器端端到端测试

- 引入 Playwright，新增管理端浏览器测试：验证匿名访问受保护页面会跳转登录页，以及登录、登出和旧 Token 失效流程。
- CI 在 Compose 系统启动后安装 Chromium 并运行浏览器测试；失败时上传测试 trace；同时将已有前端单测加入 CI。
- 将 Playwright 测试结果目录加入 .gitignore。

### E. 运行配置

- application.yml 中 DB_URL、DB_USERNAME、DB_PASSWORD 改为必需配置，移除本地数据库的弱口令默认值；Compose 演示环境仍显式注入隔离演示库连接。

## 本轮 P0 收尾（2026-12-24）

### F. 跨角色同 ID 数据隔离

- 新增 Flyway `V3__role_scoped_ownership.sql`（不修改已执行的 V1/V2），为订单、地址、购物车增加 `user_role`，为商品、资料、经验、资讯、帖子、收藏增加 `owner_role`；旧数据按学生/教师/管理员账号表回填。
- 订单幂等查询与唯一约束调整为 `(user_role, user_id, idempotency_key)`；下单、待支付支付、地址修改、退款均按订单买家角色定位账户，不再先查学生表再查教师表。
- “不能购买自己的商品”、卖家订单列表/详情、OwnershipService、内容未审核详情可见性与后台列表过滤同时校验角色。V3 历史歧义行默认优先归入 `student`，已在 README 说明。

### G. 用户端登出与过期 Token 行为闭环

- 用户端首页、学生中心、教师中心退出改为先调用服务端 `/student/logout` 或 `/teacher/logout` 撤销 Token，再清理本地会话并跳转；服务端请求失败也清理本地状态并给出提示。
- 修复用户端首页 `front/index.html` 漏引 `modules/config.js` 导致 Layui `http` 模块 404、退出按钮点击无请求的问题。
- TokenAuthenticationFilter 对无效/过期 Token 不再直接写死 401，而是清空上下文后按匿名用户交给 Spring Security 授权：公开浏览接口正常返回，受保护接口仍返回 401。

### H. 真实业务链路修复与用户端 E2E

- 修复 `UserBehaviorDao.countRecentDuplicate` 在 Java `@Select` 注解中误写 XML 实体 `&gt;` / `&lt;=` 导致资料购买记录行为时 SQL 语法错误、事务回滚 500 的问题（原集成测试只覆盖商品下单，漏掉了仅对 `material` 执行的去重查询）。
- 修复 `CartController.save` 未设置 `createdTime`、`delFlag` 且 `CartEntity` 缺少 `createdTime` 字段导致购物车插入违反非空约束 500 的问题。
- 确认订单页默认勾选首个地址；同一商品、数量、地址复用本地持久化的幂等键，成功后清除 `orderIdempotency` 和 `orderGoods`，防止刷新/重试生成新订单。
- 购物车改为明确单选商品结算，金额展示与选中商品一致；演示种子地址电话改为符合校验规则的 `13800000002`。
- 新增 `user-front-order.spec.js` 三条真实浏览器用例（页面购买与同键不重复扣款、用户端退出注销 Token、跨考生越权与购物车单选），加上原有用例共 5 条；HTTP 冒烟脚本增加过期 Token 公开/受保护接口状态断言。

## 验证记录

- 后端：`mvn -B -f postgraduate_mutual_platform/pom.xml clean verify` 在本机 MySQL 8.3 隔离库（通过 `TEST_DB_URL` 注入，0 跳过）执行成功：49 个单元测试、18 个真实 MySQL 集成测试全部通过。
- V3 老库回填验证：在仅执行 V1/V2 且预置学生、教师数据的临时库上执行 V3，确认角色列回填及 `(user_role,user_id,idempotency_key)` 唯一索引正确，临时库已清理。
- 前端：`npm run lint`、`npm run test:unit`、`npm run build` 均通过。
- Playwright：5 个用例在本机 Chrome 连接本机隔离演示库上的真实 Spring Boot 后端全部通过（无模拟 API）。
- git diff --check 通过。前端构建仍报告 Sass 弃用和打包体积偏大的既有警告，本轮没有扩展处理。

### I. README 真实界面截图与后台列表排序修复

- 使用本地独立演示库启动真实后端并截取 6 张界面图存入 `docs/screenshots/`，在 README 顶部新增“界面展示”板块（含首页、推荐资料列表、确认订单、已支付订单、离线评估指标、后台资料列表）。
- **修复后台列表普遍 400 的问题**：前端 20 个列表页（含通用 CRUD `crudParams`）默认请求携带 `sort: 'id'`，而多个后端分页/列表接口的 `RequestQuery.sanitize` 白名单漏了 `id`，导致 `material/list`、`orders/page`、`commodity/page` 等返回 400“排序字段不受支持”、页面显示“暂无数据”。现 `RequestQuery.sanitize` 统一放行主键 `id` 排序（其余列仍按白名单校验）。
- 新增三层防回归测试：`RequestQueryTest` 单测、MockMvc 多接口带 `sort=id` 集成测试、Playwright 管理员进入资料/订单/商品列表页无 4xx/5xx 且展示数据的用例（Playwright 总数增至 6 条）。
- 封面图本地化与路径修复：`PictureResolver` 默认封面改为项目自带的本地教材封面图（不再依赖外部图床 URL），`img/` 相对路径转为可跨层级访问的 `/postgraduate/front/img/...`；前端启用原本未被引用的 `commodity-picture.js` 修复订单确认页、订单列表、购物车与资料列表的相对路径封面裂图；管理端右上角头像增加本地默认图；后台 `/page` 接口统一规范化封面路径。
- 本轮最新验证：后端 54 个单元测试 + 19 个真实 MySQL 集成测试（本机隔离库，0 跳过）全部通过；6 条 Playwright 用例连本机真实后端全部通过；前端 lint/单测/构建通过。

### J. 推荐封面多样化与推荐分归一化展示

- 新增 `front/img/covers/` 下 12 张本地学科 SVG 矢量书封（数学、英语、政治、计算机、教育、文学、心理、管理等），替换原先外部图床或单一 PNG 兜底导致的“千篇一律”问题；无匹配学科时按标题哈希在 3 种通用封面间稳定分配。
- 推荐接口 `getMaterialRecommendations` 新增 `matchPercent`（按当前批次最高原始分归一化为 0–100% 整数，`score` 原始值保留不变），前端“为你推荐”卡片去掉星星图标和原始 `2.10` 分数展示，改为“协同匹配度：xx%”或“热门推荐”标签，并加小字注明“相对排序参考，非书籍评分”。
- 重新截取并替换 `docs/screenshots` 下全部 6 张展示图，后端新增 `PictureResolverTest` 和 `RecommendationServiceImplTest`（总计 54 个单测）。

### K. Docker 构建内 Maven 429 限流重试加固

- 现象：CI 宿主机 `mvn verify` 通过，但 Compose job 在镜像构建阶段 `dependency:go-offline` 下载父 POM 时遭遇 Maven Central HTTP 429；外层 `docker compose up` 重试失败层后缓存丢失、重新全量下载，导致连续两次触发 429。
- 修复：新增 `docker/maven-settings.xml`（`.dockerignore` 排除了 `.github`，因此为 Docker 构建提供独立配置）并 COPY 到镜像内；将 `go-offline` 与 `package` 的重试循环（最多 5 次、递增退避 20/40/60/80 秒）放入同一层 `RUN` 内部，保留已下载到 `/root/.m2` 的部分依赖。

## 当前限制与后续事项

- 本机未安装 Docker；真实数据库集成测试改用本机隔离 MySQL 8.3 完成，Docker Testcontainers 与 Docker Compose + Playwright 链路仍需由 GitHub Actions 验证。
- 跨角色复合归属已覆盖订单、地址、购物车及主要归属校验表；客服聊天和推荐行为明细仍按数字 `user_id` 关联，若后续允许历史同号跨角色数据共存需另行迁移。
- 推荐规模数据是合成数据，不应作为线上推荐效果或性能承诺。
- Spring Boot 2.2.2、Java 8、Vue 2 等技术栈仍有升级债务；建议后续分阶段升级并由现有测试保护。
- 项目尚无公网 Demo/真实录屏，也没有真实第三方支付接入。

## 本地复验命令

- 后端单元测试及构建：mvn -B -f postgraduate_mutual_platform/pom.xml verify
- 推荐离线评估（含固定规模样本）：mvn -f postgraduate_mutual_platform/pom.xml -Dtest=OfflineEvaluatorTest test
- 管理端：进入 admin-ui 后依次运行 npm ci、npm run lint、npm run test:unit、npm run build
- 浏览器端：先启动 Docker Compose 演示系统，再进入 admin-ui 运行 npx playwright install chromium 和 npm run test:e2e
