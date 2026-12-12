# 数据库 E-R 图与表设计

> 图片版本：[er-diagram.png](er-diagram.png)  
> 完整建表 SQL：[schema.sql](schema.sql)  
> 初始化数据库：[init.sql](init.sql)

![E-R 图](er-diagram.png)

## 1. 实体关系（Mermaid）

```mermaid
erDiagram
    SYS_USER ||--o{ LOAN : "借阅"
    SYS_USER ||--o{ RESERVATION : "预约"
    SYS_USER ||--o{ NOTIFICATION : "接收"
    SYS_USER ||--o{ BOOK_COPY : "预约锁定"
    BOOK ||--o{ BOOK_COPY : "拥有副本"
    BOOK ||--o{ BOOK_ATTACHMENT : "相关图片"
    BOOK ||--o{ RESERVATION : "被预约"
    BOOK_COPY ||--o{ LOAN : "被借阅"
```

## 2. 表说明

| 表 | 说明 | 关键字段/约束 |
| --- | --- | --- |
| `sys_user` | 用户表，单表继承 Admin/Operator/Student/Teacher | `id` PK、`phone` UK、`user_type` 继承标识、`role` 角色 |
| `book` | 图书书目 | `id` PK、`title/author/type`、`stock` 可借库存、`total_copies` 总副本、`status` |
| `book_copy` | 图书副本，借还的最小单位 | `id` PK、`book_id` FK、`copy_code` UK、`is_borrowed`、`reserved_for_id` FK |
| `book_attachment` | 图书封面/相关图片附件 | `id` PK、`book_id` FK、`url`、`cover`、`sort_order` |
| `loan` | 借阅记录 | `id` PK、`book_copy_id` FK、`user_id` FK、`borrow_date/due_date/return_date`、`status` |
| `reservation` | 预约队列 | `id` PK、`book_id` FK、`user_id` FK、`status`、`reserve_time/ready_time/expire_time` |
| `notification` | 站内消息 | `id` PK、`user_id` FK、`type`、`is_read`、`link` |
| `operation_log` | AOP 操作日志 | `id` PK、`user_id` 逻辑关联、`action/uri/ip/duration_ms/success` |

## 3. 主要字段设计

### 3.1 `sys_user`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | char(36) | UUID 主键 |
| `name` | varchar(50) | 姓名 |
| `password` | varchar(100) | BCrypt 哈希，不保存明文 |
| `phone` | varchar(20) | 手机号，唯一，登录账号 |
| `role` | varchar(20) | ADMIN / OPERATOR / STUDENT / TEACHER |
| `major` | varchar(100) | 专业 |
| `user_type` | varchar(20) | JPA 单表继承 Discriminator |
| `enabled` | bit(1) | 是否启用 |
| `login_time` | datetime(6) | 最后登录时间 |
| `permission_level` / `entry_time` | int / date | 管理员特有 |
| `area` / `duty` | varchar | 图书管理员特有 |
| `grade` / `college` | varchar | 学生特有 |
| `college` / `title` | varchar | 教师特有 |

### 3.2 `book` 与 `book_copy`

- `book.stock` 表示**当前可借副本数**（不包含已被预约锁定的副本）。
- `book.total_copies` 表示副本总数。
- 借书时选择 `is_borrowed = false AND reserved_for_id IS NULL` 的副本，标记借出并重算库存。
- 还书时将副本恢复为可借；如果有等待预约，则把副本的 `reserved_for_id` 指向队列首位读者，库存不增加，避免被其他读者抢借。

### 3.3 `reservation`

状态流转：

```text
WAITING（排队中）
   │  副本归还 / 前一位取消或过期
   ▼
READY（待取书，保留 48 小时）
   ├── 读者借阅 → FULFILLED
   ├── 读者取消 → CANCELLED
   └── 超时未取 → EXPIRED → 顺延给下一位 WAITING
```

### 3.4 `book_attachment`

- 一张表同时保存封面和相关图片，`cover = true` 表示封面。
- 文件本身保存在 `uploads/`，表只保存 URL 和元数据，符合“附件表”的设计要求。
- 删除图书/图片时同步删除磁盘文件。

## 4. 索引与约束

- 所有表使用 UUID `char(36)` 主键。
- `sys_user.phone`、`book_copy.copy_code` 唯一索引。
- `book_id`、`user_id`、`book_copy_id`、`reserved_for_id` 外键索引。
- 预约/借阅状态字段用于列表筛选和定时任务扫描。
- `operation_log.user_id` 不做物理外键，避免删除用户时影响审计日志。

## 5. 设计说明

1. **借还粒度**：`Loan` 关联 `BookCopy` 而非 `Book`，可以准确记录具体哪一册被借走、哪一册归还。
2. **预约锁定**：通过 `BookCopy.reserved_for_id` 把“到书”落实为具体副本，避免通知后副本被其他读者借走。
3. **库存一致性**：`Book.stock` 是冗余统计字段，每次借还/预约锁定后按副本状态重新计算，兼顾查询性能与一致性。
4. **用户继承**：采用 JPA `SINGLE_TABLE` 继承，既符合作业 2 的实体继承结构，又避免多表连接；角色特有字段允许为空。
5. **日志审计**：AOP 统一记录操作，不侵入业务代码；密码等敏感字段不会写入日志。
