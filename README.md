[README.md](https://github.com/user-attachments/files/29873757/README.md)
# AI 短剧工坊

AI 短剧工坊（AI Short Drama Workshop）—— 一个完整的 AI 短剧生成与管理平台。

用户输入一句话创意，AI 自动生成完整剧本（角色、场景、对白），支持分镜图生成、角色肖像管理、会员订阅、积分商城、作品广场、点赞排行榜等完整业务链路。

---

## 快速开始

### 环境要求

- Java 8+
- Maven 3.6+
- MySQL 8.0+
- Redis 7.0+
- （可选）Docker + Docker Compose

### 本地开发

```bash
# 1. 创建数据库并执行建表脚本
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS aidrama DEFAULT CHARSET utf8mb4;"
mysql -uroot -p aidrama < src/main/resources/sql/schema.sql

# 2. 修改配置
#    编辑 src/main/resources/application.properties:
#    - spring.datasource.username/password  改成你的 MySQL 配置
#    - spring.redis.host                    改成你的 Redis 配置

# 3. 启动服务
mvn spring-boot:run
```

服务启动后访问 `http://localhost:3002`，默认管理员账号 `admin / admin123`。

---

## Docker 部署

### 首次部署

```bash
# 1. 将项目传到服务器
scp -r ./* root@你的IP:/app/ai-drama/

# 2. SSH 到服务器，构建并启动
ssh root@你的IP
cd /app/ai-drama
docker-compose up -d --build
```

### 更新版本

```bash
# 本地改完代码后
mvn clean package -DskipTests
scp -r ./* root@IP:/app/ai-drama/
ssh root@IP "cd /app/ai-drama && docker-compose up -d --build"
```

### 数据库迁移

每次修改数据库结构，在 `migrations/` 新建 SQL 文件。部署时手动执行：

```bash
docker exec -i aidrama-mysql mysql -uroot -p密码 aidrama < migrations/001_add_likes.sql
```

环境变量配置（docker-compose 中使用）：

| 变量名 | 说明 | 默认值 |
|---|---|---|
| `DB_HOST` | MySQL 地址 | `mysql`（Docker 内） |
| `DB_PORT` | MySQL 端口 | `3306` |
| `DB_NAME` | 数据库名 | `aidrama` |
| `DB_USER` | 数据库用户 | `root` |
| `DB_PASS` | 数据库密码 | `root` |
| `REDIS_HOST` | Redis 地址 | `redis`（Docker 内） |
| `REDIS_PORT` | Redis 端口 | `6379` |
| `MAIL_HOST` | SMTP 地址 | `smtp.yourmail.com` |
| `MAIL_USER` | 邮箱账号 | — |
| `MAIL_PASS` | 邮箱密码/授权码 | — |
| `XORPAY_AID` | XorPay 商户 ID | — |
| `XORPAY_SECRET` | XorPay 密钥 | — |
| `APP_PORT` | 应用端口 | `3002` |

---

## 技术栈

### 后端

| 分类 | 技术 |
|---|---|
| 基础框架 | Spring Boot 2.7.18 |
| JDK 版本 | Java 8（兼容 17/21） |
| ORM | MyBatis-Plus 3.5.3 |
| 数据库 | MySQL 8.0（生产）、H2（开发） |
| 缓存 | Redis 7.0（排行榜） |
| 认证 | JWT（jjwt 0.12.6）双 Token 无感刷新 |
| 密码加密 | BCrypt |
| AI 集成 | DeepSeek API（剧本生成）、pollinations.ai（图片生成） |
| 支付 | XorPay 微信扫码支付 |
| 构建 | Maven |

### 前端

单页应用（SPA），单个 `index.html`，原生 JavaScript + CSS，无框架依赖。玻璃拟态暗色设计，HarmonyOS Sans SC 字体。

---

## 功能模块

### 1. 用户认证
- 邮箱注册 + 邮箱验证码
- 用户名/密码登录
- JWT 双 Token 无感刷新
- IP 封禁防暴力破解

### 2. AI 短剧生成
- DeepSeek 集成，一句话生成完整剧本
- 自动生成角色、场景、对白、分镜
- 自定义 prompt + 推荐 prompt 模板
- JSON 自动纠错（尾随逗号、代码块剥离等）

### 3. 分镜图片生成
- 按场景独立生成分镜图
- 角色肖像作为参考图
- 支持 AI 生成和本地上传
- 混合模式（部分自定义 + 部分 AI）

### 4. 作品管理与广场
- 作品保存、编辑、删除
- 发布到作品广场
- 作品广场浏览其他人作品
- **点赞功能**：对作品点赞/取消点赞，一人一赞
- **排行榜**：按点赞数排序，Redis ZSet 实现

### 5. 会员体系
- 月卡 / 季卡 / 年卡
- 余额支付 + 微信扫码支付
- 会员有效期管理

### 6. 积分商城
- 充值赠送积分
- 积分兑换商品

### 7. 角色资产库
- 保存和管理角色肖像
- 支持 AI 生成和本地上传
- 在剧本中引用已有角色形象

### 8. 秒杀系统
- 管理员创建秒杀商品
- 限时抢购

### 9. 系统安全与优化
- Guava BloomFilter 布隆过滤器
- IP 封禁滑动窗口
- 统一异常处理 + 统一响应体
- CORS 跨域配置

---

## API 文档

### 公开接口（无需登录）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/auth/register` | 注册 |
| POST | `/api/auth/login` | 登录 |
| POST | `/api/auth/sendCode` | 发送邮箱验证码 |
| POST | `/api/auth/refresh` | 刷新 Token |
| GET | `/api/vip/plans` | 会员方案列表 |
| GET | `/api/drama/public` | 作品广场列表 |
| GET | `/api/drama/public/{id}` | 作品详情 |
| **GET** | **`/api/drama/public/leaderboard`** | **点赞排行榜（默认 top 20）** |
| GET | `/api/points/shop` | 积分商城商品 |
| POST | `/api/track/pv` | PV 上报 |
| POST | `/api/pay/notify` | 支付回调 |

### 需登录接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/auth/me` | 当前用户信息 |
| POST | `/api/drama/generate` | AI 生成剧本 |
| POST | `/api/drama/save` | 保存作品 |
| PUT | `/api/drama/update` | 更新作品 |
| GET | `/api/drama/list` | 我的作品列表 |
| GET | `/api/drama/get` | 作品详情 |
| DELETE | `/api/drama/delete` | 删除作品 |
| POST | `/api/drama/publish` | 发布作品 |
| **POST** | **`/api/drama/{dramaId}/like`** | **点赞** |
| **POST** | **`/api/drama/{dramaId}/unlike`** | **取消点赞** |
| **GET** | **`/api/drama/{dramaId}/liked`** | **查询是否已赞** |
| POST | `/api/drama/uploadSceneImage` | 上传分镜图 |
| POST | `/api/vip/subscribe` | 开通会员 |
| GET | `/api/vip/status` | 会员状态 |
| POST | `/api/pay/create` | 创建支付订单 |
| POST | `/api/asset/create` | 创建角色资产 |
| GET | `/api/asset/list` | 资产列表 |
| POST | `/api/points/exchange` | 积分兑换 |

（加粗为本轮新增接口）

---

## 数据库表

| 表名 | 说明 |
|---|---|
| `sys_user` | 用户表 |
| `sys_membership` | 会员表 |
| `sys_pay_order` | 支付订单表 |
| `sys_points_order` | 积分兑换表 |
| `sys_drama` | 短剧作品表 |
| `sys_drama_like` | 点赞记录表 |
| `sys_asset` | 角色资产库 |
| `sys_seckill_goods` | 秒杀商品表（如有） |

---

## 项目结构

```
ai-drama/
├── index.html                       # 前端 SPA
├── Dockerfile                       # Docker 构建文件
├── docker-compose.yml               # Docker 编排
├── pom.xml                          # Maven 配置
├── migrations/                      # 数据库迁移记录
│   ├── README.md
│   └── 001_add_likes.sql
├── src/main/java/org/jeecg/ai/drama/
│   ├── AiDramaApplication.java      # 启动类
│   ├── common/                      # R 统一响应体、常量
│   ├── config/                      # WebMvc、JWT、邮件等配置
│   ├── interceptor/                 # JWT 认证、IP 封禁拦截器
│   ├── controller/                  # REST 控制器
│   ├── service/                     # 业务接口 + 实现
│   ├── mapper/                      # MyBatis-Plus Mapper
│   ├── entity/                      # 数据实体
│   └── util/                        # 工具类
└── src/main/resources/
    ├── application.properties       # 配置
    └── sql/schema.sql               # DDL 建表脚本
```
