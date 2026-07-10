package org.jeecg.ai.drama;

import org.jeecg.ai.drama.entity.DramaEntity;
import org.jeecg.ai.drama.entity.SeckillItemEntity;
import org.jeecg.ai.drama.entity.UserEntity;
import org.jeecg.ai.drama.mapper.DramaMapper;
import org.jeecg.ai.drama.mapper.SeckillItemMapper;
import org.jeecg.ai.drama.mapper.UserMapper;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDateTime;
import java.util.List;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class AiDramaApplication implements CommandLineRunner {

    private final UserMapper userMapper;
    private final DramaMapper dramaMapper;
    private final SeckillItemMapper seckillItemMapper;
    private final StringRedisTemplate redisTemplate;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AiDramaApplication(UserMapper userMapper, DramaMapper dramaMapper,
                              SeckillItemMapper seckillItemMapper, StringRedisTemplate redisTemplate) {
        this.userMapper = userMapper;
        this.dramaMapper = dramaMapper;
        this.seckillItemMapper = seckillItemMapper;
        this.redisTemplate = redisTemplate;
    }

    public static void main(String[] args) {
        SpringApplication.run(AiDramaApplication.class, args);
        System.out.println("========================================");
        System.out.println("  AI 短剧工坊服务已启动");
        System.out.println("  地址: http://localhost:3002");
        System.out.println("========================================");
    }

    @Override
    public void run(String... args) {
        // 初始化默认管理员
        UserEntity admin = userMapper.findByUsername("admin");
        if (admin == null) {
            UserEntity user = new UserEntity();
            user.setId("u_001");
            user.setUsername("admin");
            user.setPassword(passwordEncoder.encode("admin123"));
            user.setNickname("管理员");
            user.setRole("admin");
            user.setBalance(0.0);
            user.setPoints(0);
            user.setCreatedAt(LocalDateTime.now());
            userMapper.insert(user);
            System.out.println("[初始化] 已创建默认用户: admin / admin123");
        }

        // 预热 Redis 排行榜数据
        warmLeaderboard();

        // 预热秒杀库存到 Redis
        warmSeckillStock();
    }

    private void warmLeaderboard() {
        String key = "drama:like:ranking";
        List<DramaEntity> dramas = dramaMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<DramaEntity>()
                        .gt("likes_count", 0));
        for (DramaEntity d : dramas) {
            if (d.getLikesCount() != null && d.getLikesCount() > 0) {
                redisTemplate.opsForZSet().addIfAbsent(key, d.getId(), d.getLikesCount());
            }
        }
        if (!dramas.isEmpty()) {
            System.out.println("[初始化] 已加载 " + dramas.size() + " 个作品点赞数据到排行榜");
        }
    }

    /** 预热秒杀商品库存到 Redis */
    private void warmSeckillStock() {
        List<SeckillItemEntity> items = seckillItemMapper.selectList(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<SeckillItemEntity>()
                        .eq("status", 1));
        for (SeckillItemEntity item : items) {
            if (item.getStock() != null && item.getStock() > 0) {
                String stockKey = "seckill:stock:" + item.getId();
                redisTemplate.opsForValue().setIfAbsent(stockKey, String.valueOf(item.getStock()));
            }
        }
        if (!items.isEmpty()) {
            System.out.println("[初始化] 已预热 " + items.size() + " 个秒杀商品库存到 Redis");
        }
    }
}
