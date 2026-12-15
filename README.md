# 研舟研究生管理系统

现代 SaaS 风格的研究生招生与培养管理系统。技术栈：Vue 3、Spring Boot 3.5、Java 21、MySQL 8.0.46、Docker Compose。PRD 和后续维护指南见 [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md)。

## 快速启动

需要 Docker Desktop。复制 `.env.example` 为 `.env`，设置三个强随机配置值：`DB_PASSWORD`、`DB_ROOT_PASSWORD` 和 `INITIAL_PASSWORD`。实训数据库可设置 `DEMO=true` 加载虚构演示数据。随后执行：

```powershell
$env:APP_DOCKERFILE='Dockerfile'
docker compose up -d --build
```

默认通过 http://127.0.0.1:8260 访问。空数据库自动创建管理员账号 `admin`，初始密码是 `.env` 中的 `INITIAL_PASSWORD`。演示账号有 `teacher`、`student`、`candidate` 和 `office0`–`office3`，密码相同。已有数据卷不会覆盖已存在账号。

本机开发需要 Node.js 24、Java 21、Maven 3.9+ 和 Chrome：

```powershell
npm --prefix frontend ci
./deploy.ps1
npm --prefix frontend run dev
```

开发前端运行在 5260，API 经 Vite 转发到 8260。

## 架构与业务

系统分为 API、应用用例、领域模型与策略、仓储端口、基础设施实现。`domain/service/rules/` 按配置、招生、学籍、教务、学位、师资和研工维护业务规则。数据表保留开放字段模型，以便管理员配置学校专属字段。账号、记录、审计、消息、附件和流水分别持久化。

## 验证

```powershell
mvn -B -ntp -f backend/pom.xml clean test
npm --prefix frontend run check:architecture
npm --prefix frontend run build
```

Playwright 回归使用独立容器组和数据库卷，端口 8262，不读写演示卷：

```powershell
$env:PORT='8262'
$env:APP_DOCKERFILE='Dockerfile.runtime'
./deploy.ps1
$env:TEST_BASE_URL='http://127.0.0.1:8262'
$env:DEMO_PASS='<测试库初始密码>'
npm --prefix frontend test
```

首次测试前可用 `docker compose -p yanzhou-test up -d db` 创建测试库。更多分层说明、依赖方向及验收限制见 [架构说明](docs/ARCHITECTURE.md) 和 [验证记录](docs/VALIDATION.md)。

## 外部对接

为网关配置 `GATEWAY_URL` 和 `GATEWAY_TOKEN`。短信、邮件、校方数据中台、教务处、总务处、人事处、财务处、保卫处、图书馆及就业系统需在学校提供接口与测试环境后进行逐项联调。当前文件明确记录此验收边界。
