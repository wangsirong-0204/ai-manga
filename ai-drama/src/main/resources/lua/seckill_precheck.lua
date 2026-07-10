-- 秒杀预检 Lua 脚本
-- KEYS[1] = seckill:stock:{itemId}   库存 key
-- KEYS[2] = seckill:users:{itemId}   已抢购用户 set key
-- ARGV[1] = 用户 ID
-- ARGV[2] = 最大库存
--
-- 返回: 1=通过, -1=已抢购, -2=库存不足

local stock = tonumber(redis.call('GET', KEYS[1]) or '0')
if stock <= 0 then
    return -2
end

local existed = redis.call('SISMEMBER', KEYS[2], ARGV[1])
if existed == 1 then
    return -1
end

return 1
