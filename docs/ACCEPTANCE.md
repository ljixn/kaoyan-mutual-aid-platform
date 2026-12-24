# 第四阶段验收清单

建议先执行 README 中的 Docker 一键启动。以下账号只存在于全新的演示数据库。

## 1. 启动与健康检查

1. 执行 `docker compose --env-file .env ps`，确认 MySQL 和后端 healthy。
2. 打开 `http://localhost:8080/postgraduate/front/index.html`，能看到用户端首页。
3. 打开 `http://localhost:8080/postgraduate/backend/index.html`，能看到管理端登录页。
4. 查看应用和迁移日志，不应包含数据库连接失败。

## 2. 登录和权限

1. 使用 `demo_admin / DemoPass123!` 登录管理端，检查资料分类、推荐统计和离线指标。
2. 退出后使用 `demo_student / DemoPass123!` 登录用户端，查看个人中心、地址和余额。
3. 未登录访问个人中心，应跳回登录；使用考生 Token 请求管理员接口，应返回 403，而不是只隐藏菜单。
4. 用户端和管理端退出都会先请求服务端撤销 Token，再清除本地 Token；退出后携带旧 Token 请求受保护接口应返回 401，携带过期 Token 浏览公开商品列表仍可正常返回。

## 3. 下单与异常回滚

1. 从商品或资料详情进入确认订单页，选择演示地址并提交。
2. 成功后余额、库存和订单状态同步变化，订单保留下单时的商品名和价格。
3. 确认订单页针对同一商品、数量和地址的重复提交/刷新重试会复用幂等键（订单成功后清除该键），不应重复扣款或生成第二笔订单；更换地址或发起新购买会使用新键。
4. 余额不足、购买自己的商品、使用他人地址、购买库存不足的商品，应看到明确错误；数据库不能出现“钱扣了但订单没生成”。

## 4. 自动化测试

```powershell
mvn -f postgraduate_mutual_platform/pom.xml clean verify
Set-Location admin-ui
npm ci
npm run lint
npm run build
```

- 单元测试验证权限判断、订单状态、推荐算法、上传策略等纯逻辑。
- Testcontainers MySQL 测试验证真实 SQL、唯一约束、事务回滚及并发，不是只 Mock 数据库。
- Playwright 共 6 条真实浏览器用例，覆盖管理端路由/登出、管理端列表默认排序加载、用户端下单幂等、退出注销、跨考生越权和购物车单选。
- 管理端构建产物输出到后端 `static/backend`，后端重启即可提供管理页面。
- 查看 GitHub 仓库 Actions 页面，可核对远端每次提交是否通过相同检查。

## 5. 重启验收

先正常停止后端，再使用原来的启动命令重启。Flyway 会识别已执行版本，不清空业务表、不重复插入演示数据。只有主动执行 `docker compose down -v` 才会删除 Docker 演示数据库。

## 验收边界

- 本项目的余额支付是模拟支付，不产生真实资金交易。
- Docker 和 Testcontainers 需要 Docker Desktop 正在运行。没有 Docker 时，本地单元测试仍可执行，集成测试会明确跳过。
- 线上 Demo 和真实录屏目前未提供；演示脚本不能冒充已发布的视频。
