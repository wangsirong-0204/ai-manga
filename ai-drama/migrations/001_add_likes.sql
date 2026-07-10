-- 纪念：点赞与排行榜功能
-- 执行日期：2026-07-08

-- 1. sys_drama 表增加点赞数字段
ALTER TABLE sys_drama ADD COLUMN likes_count INT DEFAULT 0;

-- 2. 新建点赞记录表
CREATE TABLE IF NOT EXISTS sys_drama_like (
    id VARCHAR(64) PRIMARY KEY,
    drama_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_drama_user (drama_id, user_id)
);
