CREATE TABLE IF NOT EXISTS sys_user (
    id VARCHAR(64) PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    nickname VARCHAR(50),
    email VARCHAR(100),
    role VARCHAR(20) DEFAULT 'user',
    balance DECIMAL(10,2) DEFAULT 0.00,
    points INT DEFAULT 0,
    drama_ids TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_membership (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    username VARCHAR(50),
    plan VARCHAR(20),
    status VARCHAR(20) DEFAULT 'active',
    expire_at DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS sys_pay_order (
    id VARCHAR(64) PRIMARY KEY,
    type VARCHAR(20) NOT NULL,
    plan VARCHAR(20),
    user_id VARCHAR(64) NOT NULL,
    username VARCHAR(50),
    amount DECIMAL(10,2),
    aoid VARCHAR(128),
    qrcode TEXT,
    status VARCHAR(20) DEFAULT 'pending',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 积分兑换订单表
CREATE TABLE IF NOT EXISTS sys_points_order (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    item_id VARCHAR(50) NOT NULL,
    item_name VARCHAR(100),
    points_cost INT NOT NULL DEFAULT 0,
    idempotent_key VARCHAR(128) NOT NULL,
    status VARCHAR(20) DEFAULT 'completed',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE INDEX idx_points_order_idempotent (idempotent_key)
);

-- 短剧作品表
CREATE TABLE IF NOT EXISTS sys_drama (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    title VARCHAR(200),
    meta VARCHAR(200),
    prompt TEXT,
    script_content TEXT,
    scenes_json TEXT,
    scene_images_json TEXT,
    status VARCHAR(20) DEFAULT 'draft',
    likes_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 角色资产库（保存角色形象图片）
CREATE TABLE IF NOT EXISTS sys_asset (
    id VARCHAR(64) PRIMARY KEY,
    user_id VARCHAR(64) NOT NULL,
    name VARCHAR(100) NOT NULL,
    image_url TEXT NOT NULL,
    prompt TEXT,
    source VARCHAR(20) DEFAULT 'ai',
    drama_id VARCHAR(64),
    drama_title VARCHAR(200),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 点赞记录表
CREATE TABLE IF NOT EXISTS sys_drama_like (
    id VARCHAR(64) PRIMARY KEY,
    drama_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_drama_user (drama_id, user_id)
);

-- 秒杀商品表
CREATE TABLE IF NOT EXISTS sys_seckill_item (
    id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    original_price DECIMAL(10,2),
    stock INT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    start_time DATETIME,
    end_time DATETIME,
    status INT DEFAULT 0 COMMENT '0-未开始 1-进行中 2-已结束',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 秒杀订单表
CREATE TABLE IF NOT EXISTS sys_seckill_order (
    id VARCHAR(64) PRIMARY KEY,
    item_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    username VARCHAR(50),
    price DECIMAL(10,2),
    status INT DEFAULT 0 COMMENT '0-待支付 1-已支付 2-已取消',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_item_user (item_id, user_id)
);
