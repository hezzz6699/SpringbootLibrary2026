-- SpringbootLibrary2026 数据库初始化脚本
-- 在 MySQL 8.x 中执行；如果使用已有 MySQL 实例，请按需修改用户名和密码。
-- 默认端口与 application.yml 一致：127.0.0.1:3307

CREATE DATABASE IF NOT EXISTS `library_db`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE USER IF NOT EXISTS 'library'@'%' IDENTIFIED BY 'library123';
ALTER USER 'library'@'%' IDENTIFIED BY 'library123';
GRANT ALL PRIVILEGES ON `library_db`.* TO 'library'@'%';
FLUSH PRIVILEGES;

-- 表结构由 Spring Boot 启动时 Hibernate ddl-auto=update 自动创建，
-- 也可直接参考 docs/schema.sql。
