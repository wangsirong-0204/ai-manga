package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.jeecg.ai.drama.entity.DramaEntity;
import org.jeecg.ai.drama.entity.DramaLikeEntity;
import org.jeecg.ai.drama.entity.UserEntity;
import org.jeecg.ai.drama.mapper.DramaLikeMapper;
import org.jeecg.ai.drama.mapper.DramaMapper;
import org.jeecg.ai.drama.service.DramaLikeService;
import org.jeecg.ai.drama.service.UserService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DramaLikeServiceImpl implements DramaLikeService {

    private static final String RANKING_KEY = "drama:like:ranking";

    private final DramaLikeMapper dramaLikeMapper;
    private final DramaMapper dramaMapper;
    private final UserService userService;
    private final StringRedisTemplate redisTemplate;

    public DramaLikeServiceImpl(DramaLikeMapper dramaLikeMapper,
                                DramaMapper dramaMapper,
                                UserService userService,
                                StringRedisTemplate redisTemplate) {
        this.dramaLikeMapper = dramaLikeMapper;
        this.dramaMapper = dramaMapper;
        this.userService = userService;
        this.redisTemplate = redisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public long likeDrama(String dramaId, String userId) {
        // 幂等检查
        if (dramaLikeMapper.countByDramaIdAndUserId(dramaId, userId) > 0) {
            return getLikeCount(dramaId);
        }

        // 写入点赞记录
        DramaLikeEntity like = new DramaLikeEntity();
        like.setDramaId(dramaId);
        like.setUserId(userId);
        like.setCreatedAt(LocalDateTime.now());
        dramaLikeMapper.insert(like);

        // 更新作品点赞数字段
        dramaMapper.update(null, new UpdateWrapper<DramaEntity>()
                .setSql("likes_count = likes_count + 1")
                .eq("id", dramaId));

        // 更新 Redis ZSet
        redisTemplate.opsForZSet().incrementScore(RANKING_KEY, dramaId, 1);

        return getLikeCount(dramaId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public long unlikeDrama(String dramaId, String userId) {
        // 检查是否有点赞记录
        if (dramaLikeMapper.countByDramaIdAndUserId(dramaId, userId) == 0) {
            return getLikeCount(dramaId);
        }

        // 删除点赞记录
        dramaLikeMapper.delete(new QueryWrapper<DramaLikeEntity>()
                .eq("drama_id", dramaId)
                .eq("user_id", userId));

        // 更新作品点赞数字段
        dramaMapper.update(null, new UpdateWrapper<DramaEntity>()
                .setSql("likes_count = likes_count - 1")
                .eq("id", dramaId));

        // 更新 Redis ZSet
        Double score = redisTemplate.opsForZSet().incrementScore(RANKING_KEY, dramaId, -1);
        if (score != null && score <= 0) {
            redisTemplate.opsForZSet().remove(RANKING_KEY, dramaId);
        }

        long count = getLikeCount(dramaId);
        return Math.max(0, count);
    }

    @Override
    public boolean hasLiked(String dramaId, String userId) {
        return dramaLikeMapper.countByDramaIdAndUserId(dramaId, userId) > 0;
    }

    @Override
    public long getLikeCount(String dramaId) {
        Double score = redisTemplate.opsForZSet().score(RANKING_KEY, dramaId);
        if (score != null) {
            return score.longValue();
        }
        // Redis 中没有则从数据库查
        DramaEntity entity = dramaMapper.selectById(dramaId);
        return entity != null && entity.getLikesCount() != null ? entity.getLikesCount() : 0;
    }

    @Override
    public List<Map<String, Object>> getLeaderboard(int topN) {
        // 从 Redis ZSet 获取 Top N（按 score 降序）
        Set<ZSetOperations.TypedTuple<String>> tuples =
                redisTemplate.opsForZSet().reverseRangeWithScores(RANKING_KEY, 0, topN - 1);

        if (tuples == null || tuples.isEmpty()) {
            return new ArrayList<>();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        List<String> dramaIds = tuples.stream()
                .map(ZSetOperations.TypedTuple::getValue)
                .collect(Collectors.toList());

        // 批量查询作品信息
        List<DramaEntity> dramas = dramaMapper.selectBatchIds(dramaIds);
        Map<String, DramaEntity> dramaMap = dramas.stream()
                .collect(Collectors.toMap(DramaEntity::getId, d -> d));

        int rank = 1;
        for (ZSetOperations.TypedTuple<String> tuple : tuples) {
            String dramaId = tuple.getValue();
            DramaEntity drama = dramaMap.get(dramaId);
            if (drama == null) continue;

            // 填充作者昵称
            String nickname = "";
            try {
                UserEntity u = userService.getById(drama.getUserId());
                if (u != null) nickname = u.getNickname();
            } catch (Exception ignored) {}

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("rank", rank++);
            item.put("dramaId", dramaId);
            item.put("title", drama.getTitle());
            item.put("nickname", nickname);
            item.put("likesCount", tuple.getScore().longValue());
            result.add(item);
        }

        return result;
    }
}
