package org.jeecg.ai.drama.service;

import java.util.List;
import java.util.Map;

/**
 * 点赞服务
 */
public interface DramaLikeService {

    /** 点赞，返回当前点赞数 */
    long likeDrama(String dramaId, String userId);

    /** 取消点赞，返回当前点赞数 */
    long unlikeDrama(String dramaId, String userId);

    /** 是否已点赞 */
    boolean hasLiked(String dramaId, String userId);

    /** 获取作品点赞数 */
    long getLikeCount(String dramaId);

    /** 获取排行榜 Top N */
    List<Map<String, Object>> getLeaderboard(int topN);
}
