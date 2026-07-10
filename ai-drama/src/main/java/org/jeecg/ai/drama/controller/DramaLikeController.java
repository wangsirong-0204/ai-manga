package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.service.DramaLikeService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 点赞 & 排行榜控制器
 */
@RestController
@RequestMapping("/api/drama")
public class DramaLikeController {

    private final DramaLikeService dramaLikeService;

    public DramaLikeController(DramaLikeService dramaLikeService) {
        this.dramaLikeService = dramaLikeService;
    }

    /**
     * POST /api/drama/{dramaId}/like - 点赞
     */
    @PostMapping("/{dramaId}/like")
    public R<Map<String, Object>> like(@PathVariable String dramaId,
                                        @RequestAttribute String userId) {
        long likesCount = dramaLikeService.likeDrama(dramaId, userId);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("liked", true);
        result.put("likesCount", likesCount);
        return R.ok(result);
    }

    /**
     * POST /api/drama/{dramaId}/unlike - 取消点赞
     */
    @PostMapping("/{dramaId}/unlike")
    public R<Map<String, Object>> unlike(@PathVariable String dramaId,
                                          @RequestAttribute String userId) {
        long likesCount = dramaLikeService.unlikeDrama(dramaId, userId);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("liked", false);
        result.put("likesCount", likesCount);
        return R.ok(result);
    }

    /**
     * GET /api/drama/{dramaId}/liked - 查询当前用户是否已点赞
     */
    @GetMapping("/{dramaId}/liked")
    public R<Map<String, Object>> liked(@PathVariable String dramaId,
                                         @RequestAttribute String userId) {
        boolean hasLiked = dramaLikeService.hasLiked(dramaId, userId);
        long likesCount = dramaLikeService.getLikeCount(dramaId);
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("liked", hasLiked);
        result.put("likesCount", likesCount);
        return R.ok(result);
    }

    /**
     * GET /api/drama/public/leaderboard - 排行榜（公开）
     */
    @GetMapping("/public/leaderboard")
    public R<List<Map<String, Object>>> leaderboard(
            @RequestParam(defaultValue = "20") int topN) {
        if (topN <= 0) topN = 20;
        if (topN > 100) topN = 100;
        return R.ok(dramaLikeService.getLeaderboard(topN));
    }
}
