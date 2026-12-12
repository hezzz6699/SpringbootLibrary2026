# SpringbootLibrary2026 · 云栖图书馆信息管理系统

> 课程作业 3：Spring Boot + Spring Data JPA + MySQL 实现图书馆信息管理系统  
> GitHub：<https://github.com/hezzz6699/SpringbootLibrary2026>

![数据概览](docs/screenshots/03-dashboard.png)

## 1. 项目简介

本项目是一个**前后端分离**的图书馆信息管理系统。后端使用 Spring Boot 3、Spring Data JPA、MySQL 8，前端使用原生 HTML / CSS / JavaScript 构建单页应用（未使用 JSP），通过 REST API 与后端通信。

系统包含图书管理、图书副本管理、图书封面与相关图片、借阅/归还、预约排队、到书 SSE 实时通知、用户与角色管理、服务端分页与多条件查询、AOP 操作日志、数据统计、登录拦截等完整功能。首次启动会自动写入 18 本图书、9 个用户、借阅/预约/通知等演示数据。

## 2. 作业要求对照

| 题目要求 | 实现位置 |
| --- | --- |
| 1. Maven 创建 Spring Boot 项目，名为 SpringbootLibrary2026 | `pom.xml`，`artifactId=SpringbootLibrary2026` |
| 2. 新建代码仓并 push，答案放仓库地址 | GitHub：<https://github.com/hezzz6699/SpringbootLibrary2026> |
| 3. 集成 Spring Data JPA + MySQL 保存数据 | `spring-boot-starter-data-jpa`、`mysql-connector-j`、`application.yml`、`entity/`、`repository/` |
| 4. 前端技术不限、禁用 JSP、界面美观、逻辑与作业 2 一致 | `frontend/` 原生 SPA，无 JSP；登录、注册、借还、查询、管理逻辑完整 |
| 5. 前后端分离 | 前端只通过 `/api/**` REST 接口访问后端，代码目录独立为 `frontend/` |
| 6. 实现登录的拦截 | `security/AuthInterceptor.java` + `TokenService.java`，所有 `/api/**`（除登录/注册/SSE）校验 Bearer Token |
| 7. 用户功能、图书功能、统计查询（选做） | `AuthController`、`UserController`、`BookController`、`LoanController`、`StatisticsController` |
| 8. 服务端分页、多条件组合查询、默认 10 条 | 所有列表接口使用 `Pageable` + `Specification`；`size` 默认 10，前端分页器 |
| 9. 封面/相关图片上传、附件表设计 | `FileStorageService`、`BookAttachment`、`book_attachment` 表；封面 + 多图上传/预览/删除 |
| 10. 预约 + 有副本时推送前端 | `ReservationService` 队列与副本锁定；`NotificationService` + SSE `/api/notifications/stream` |
| 11. AOP 记录每种操作日志 | `aop/LogOperation.java`、`aop/OperationLogAspect.java`、`operation_log` 表 |
| 12. 数据库 E-R 图 | [docs/ER.md](docs/ER.md)，图片 [docs/er-diagram.png](docs/er-diagram.png) |
| 13. 每完成一个功能 push，体现逐步实现 | 仓库按“项目骨架 → 实体/仓储 → 业务服务 → 接口/AOP → 前端 → 文档测试”分阶段提交 |
| 14. 打 Jar 包，依赖与代码分离 | `target/SpringbootLibrary2026.jar` + `target/lib/`，Manifest 的 `Class-Path` 指向 `lib/` |
| 15. 本机运行 jar、局域网访问、录制视频 | 见第 8、9 节和 [docs/演示脚本.md](docs/演示脚本.md) |

> 说明：题目截图中写的是 Gitee，按你的要求本仓库已推送到 GitHub。如果老师强制要求 Gitee，可以在 Gitee 选择“从 GitHub 导入仓库”，再把 Gitee 地址填到答案区。

## 3. 技术栈

| 层次 | 技术 |
| --- | --- |
| 后端框架 | Spring Boot 3.3.5、Spring MVC |
| 数据访问 | Spring Data JPA、Hibernate 6、MySQL 8.4 |
| 安全 | BCrypt 密码哈希、自实现 HS256 Token、HandlerInterceptor 登录拦截 |
| 切面 | Spring AOP，记录操作人/动作/URI/IP/耗时/结果 |
| 实时通知 | Server-Sent Events（SseEmitter） |
| 前端 | HTML5、CSS3、原生 JavaScript（无 JSP、无构建依赖） |
| 测试 | JUnit 5、MockMvc、H2（测试环境） |
| 打包 | Maven，thin jar + `lib/` 依赖目录 |

## 4. 功能清单

- **认证**：手机号 + 密码登录、学生/教师注册、BCrypt 加密、Token 过期校验、退出登录。
- **登录拦截**：未登录访问 API 返回 401；停用账号不能登录；角色权限在后端再次校验。
- **图书**：新增、编辑、删除/废弃、按书名/作者/出版社搜索、类型/状态/库存组合筛选、服务端分页。
- **副本**：一本书多个副本，自动生成副本编号；借还以副本为单位；库存实时更新。
- **封面与图片**：上传封面、批量上传相关图片、查看大图、删除图片、封面切换；附件独立表。
- **借阅**：借书、还书、借阅上限、重复借阅校验、应还日期按 `days` 计算、逾期自动标记。
- **预约**：无库存时预约、排队位置、按先来后到锁定副本、48 小时保留、超时释放并顺延。
- **实时推送**：副本归还后，队列首位读者通过 SSE 收到“预约到书通知”，同时写入站内消息。
- **用户**：用户查询（姓名/手机号/专业/角色/状态）、管理员新增/编辑/停用/删除、个人资料与密码修改。
- **统计**：馆藏/副本/用户/在借/逾期/预约/今日借阅，近 6 个月借阅趋势，热门图书，最近借阅。
- **AOP 日志**：登录、注册、图书维护、上传、借还、预约、用户维护等自动记录；管理员可查询。
- **消息中心**：未读角标、消息列表、全部已读、点击跳转。

## 5. 演示账号

| 角色 | 手机号 | 密码 | 说明 |
| --- | --- | --- | --- |
| 系统管理员 | `13800000000` | `admin123` | 全部功能、用户管理、操作日志 |
| 图书管理员 | `13800000001` | `operator123` | 图书/借还/预约/读者查询 |
| 学生 | `13800000002` | `student123` | 借阅、预约、个人借阅 |
| 教师 | `13800000005` | `teacher123` | 借阅、预约、个人借阅 |

> 其他演示用户（`13800000003` ~ `13800000008`）密码均为 `student123`（教师账号为 `teacher123`）。

## 6. 快速开始

### 6.1 环境

- JDK 17
- Maven 3.9+
- MySQL 8.x（本地默认端口 `3307`，可在 `application.yml` 或环境变量中修改）
- IntelliJ IDEA（推荐）或命令行

### 6.2 准备数据库

**方式 A：使用本项目专用 MySQL 实例（Windows，推荐用于本机演示）**

```powershell
# 在项目根目录执行；会启动 3307 端口的独立实例，不影响已有的 3306 服务
powershell -ExecutionPolicy Bypass -File scripts/start-local-db.ps1
```

首次启动后，用 Navicat / MySQL Workbench / mysql 客户端执行 [`docs/init.sql`](docs/init.sql)，创建 `library_db` 和 `library` 用户。

**方式 B：使用你已有的 MySQL 8**

```sql
SOURCE docs/init.sql;
```

然后修改 `src/main/resources/application.yml` 中的连接信息，或使用环境变量：

```powershell
$env:DB_URL="jdbc:mysql://127.0.0.1:3306/library_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai&characterEncoding=utf8"
$env:DB_USERNAME="root"
$env:DB_PASSWORD="你的密码"
```

表结构由 Hibernate 的 `ddl-auto=update` 自动创建；首次启动 `DataInitializer` 会在空库中写入演示数据。完整表结构参考 [`docs/schema.sql`](docs/schema.sql)。

### 6.3 用 IntelliJ IDEA 运行

1. `File → Open` 选择项目根目录（含 `pom.xml`）。
2. 等待 Maven 导入完成，`Project SDK` 选择 JDK 17。
3. 打开 `src/main/java/com/hejingbo/library/LibraryApplication.java`，点击运行。
4. 浏览器访问 <http://localhost:8080>。

> 前端源码在 `frontend/`，构建时会自动复制到 jar 的 `static/` 目录；IDEA 直接运行时，`application.yml` 的 `file:./frontend/` 会让它读取源码目录，无需额外构建前端。

### 6.4 命令行运行

```powershell
mvn clean package -DskipTests
java -jar target/SpringbootLibrary2026.jar
```

**注意**：本项目采用“代码与依赖分离”打包，`target/SpringbootLibrary2026.jar` 必须和 `target/lib/` 放在同一目录结构下，不能只拷贝 jar。发布时把 `target/` 下的 `SpringbootLibrary2026.jar` 和 `lib/` 一起拷贝。

也可以直接使用：

```powershell
powershell -ExecutionPolicy Bypass -File scripts/package-thin.ps1
powershell -ExecutionPolicy Bypass -File scripts/start-app.ps1
```

## 7. 局域网演示

1. 启动应用（默认监听 `0.0.0.0:8080`）。
2. 在 PowerShell 执行 `ipconfig`，找到本机局域网 IPv4，例如 `192.168.1.23`。
3. 同一 Wi-Fi 下的手机/电脑访问 `http://192.168.1.23:8080`。
4. 如果无法访问，在 Windows 防火墙中允许 Java 或放行 TCP 8080。

`scripts/start-app.ps1` 会自动打印本机和局域网访问地址。

## 8. 打包说明（依赖与代码分离）

`pom.xml` 中关闭了 Spring Boot 默认的 fat jar repackage，并使用：

- `maven-jar-plugin`：生成只包含项目 class 和资源的 `SpringbootLibrary2026.jar`，Manifest 写入 `Main-Class` 和 `Class-Path: lib/...`。
- `maven-dependency-plugin`：把所有 runtime 依赖复制到 `target/lib/`。

打包结果：

```text
target/
├── SpringbootLibrary2026.jar     # 约 200 KB，只有业务代码、配置、前端静态资源
└── lib/                          # Spring Boot、Hibernate、MySQL 驱动等依赖
```

启动：

```powershell
java -jar target/SpringbootLibrary2026.jar
```

## 9. 接口概览

统一响应：

```json
{ "code": 200, "message": "success", "data": {} }
```

除登录、注册、健康检查、SSE 外，请求头需携带：

```http
Authorization: Bearer <token>
```

| 模块 | 方法 | 路径 | 说明 |
| --- | --- | --- | --- |
| 认证 | POST | `/api/auth/login` | 登录 |
| 认证 | POST | `/api/auth/register` | 学生/教师注册 |
| 认证 | GET | `/api/auth/me` | 当前用户 |
| 图书 | GET | `/api/books` | 分页/多条件查询（`page,size,keyword,type,status,available`） |
| 图书 | GET | `/api/books/{id}` | 详情（含副本、附件） |
| 图书 | POST/PUT/DELETE | `/api/books...` | 图书维护（管理员/馆员） |
| 图书 | POST | `/api/books/{id}/cover` | 上传封面 |
| 图书 | POST | `/api/books/{id}/attachments` | 批量上传相关图片 |
| 借阅 | POST | `/api/loans/borrow` | 借书 |
| 借阅 | POST | `/api/loans/{id}/return` | 还书 |
| 借阅 | GET | `/api/loans/my`、`/api/loans` | 我的/全部借阅（分页） |
| 预约 | POST | `/api/reservations` | 预约 |
| 预约 | GET | `/api/reservations/my`、`/api/reservations` | 我的/全部预约 |
| 预约 | DELETE | `/api/reservations/{id}` | 取消预约 |
| 用户 | GET | `/api/users` | 用户查询（分页/多条件） |
| 用户 | POST/PUT/DELETE | `/api/users...` | 用户维护（管理员） |
| 通知 | GET | `/api/notifications` | 消息列表 |
| 通知 | GET | `/api/notifications/stream?token=...` | SSE 实时消息 |
| 统计 | GET | `/api/statistics/overview` 等 | 概览/趋势/热门/最近借阅 |
| 日志 | GET | `/api/logs` | AOP 操作日志（管理员） |

完整字段和请求示例可参考控制器源码；数据库设计见 [docs/ER.md](docs/ER.md)。

## 10. 数据库设计

![E-R 图](docs/er-diagram.png)

- 用户采用**单表继承**：`sys_user.user_type` 区分 `ADMIN / OPERATOR / STUDENT / TEACHER`，公共字段在一张表，角色特有字段可空。
- `book` 与 `book_copy` 一对多；`loan` 关联具体副本，保证借还粒度正确。
- `book_attachment` 独立保存封面与相关图片，`cover` 标记封面。
- `reservation` 记录排队状态；`book_copy.reserved_for_id` 锁定到书副本，避免被其他读者借走。
- `notification` 保存站内消息；`operation_log` 由 AOP 写入，`user_id` 为逻辑关联。

## 11. 测试

```powershell
mvn test
```

测试使用 H2 内存数据库（`src/test/resources/application-test.yml`），覆盖：

- Spring 上下文与演示数据初始化；
- 未登录请求被拦截；
- 管理员登录、图书分页查询、统计接口；
- 学生访问用户管理返回 403。

前端已使用 Playwright + Chrome 做登录、分页、借还、预约、上传、用户维护、SSE 到书通知的端到端冒烟测试，截图在 `docs/screenshots/`。

## 12. 演示视频

作业要求录制运行视频。建议按 [docs/演示脚本.md](docs/演示脚本.md) 的顺序录制 3~5 分钟，包含：

1. 本机 `java -jar` 启动、局域网地址；
2. 登录、分页/多条件查询；
3. 图书新增 + 封面上传 + 相关图片；
4. 借书/还书、库存变化；
5. 无库存预约 → 归还 → SSE 到书通知；
6. 用户查询、AOP 操作日志；
7. E-R 图讲解。

## 13. 目录结构

```text
SpringbootLibrary2026/
├── frontend/                      # 前后端分离的前端源码（原生 SPA）
│   ├── index.html
│   ├── css/app.css
│   ├── js/{config,api,ui,app}.js
│   └── assets/covers/             # 本地 SVG 封面
├── src/main/java/com/hejingbo/library/
│   ├── aop/                       # @LogOperation + 日志切面
│   ├── common/                    # 统一响应、分页、异常
│   ├── config/                    # Web/CORS/PasswordEncoder
│   ├── controller/                # REST 接口
│   ├── dto/                       # 请求/响应对象
│   ├── entity/                    # JPA 实体
│   ├── init/                      # 演示数据初始化
│   ├── repository/                # Spring Data JPA + Specification
│   ├── security/                  # Token、登录拦截、用户上下文
│   └── service/                   # 业务逻辑
├── src/main/resources/application.yml
├── src/test/                      # MockMvc + H2 测试
├── docs/                          # ER 图、表结构、截图、演示脚本
├── scripts/                       # MySQL / 打包 / 启动脚本
└── pom.xml
```

## 14. 说明

- 上传文件默认保存到项目根目录 `uploads/`，数据库只保存 URL；可通过 `UPLOAD_DIR` 修改。
- Token 默认 12 小时过期，可通过 `JWT_EXPIRE_HOURS` 修改；生产环境请修改 `JWT_SECRET`。
- 预约保留时间默认 48 小时，可通过 `RESERVATION_HOLD_HOURS` 修改。
- 为方便课程演示，首次启动自动初始化演示数据；如果数据库已有用户则不会重复初始化。
- 如果要清空演示数据重新开始，删除 `library_db` 后重启即可（会重新建表并初始化）。

---

如果这个项目对你有帮助，欢迎 Star。祝作业顺利。
