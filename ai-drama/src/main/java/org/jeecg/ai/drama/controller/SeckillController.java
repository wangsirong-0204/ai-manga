package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.SeckillItemEntity;
import org.jeecg.ai.drama.service.SeckillService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 秒杀控制器
 */
@RestController
@RequestMapping("/api/seckill")
public class SeckillController {

    private final SeckillService seckillService;

    public SeckillController(SeckillService seckillService) {
        this.seckillService = seckillService;
    }

    /**
     * GET /api/seckill/items — 秒杀商品列表
     */
    @GetMapping("/items")
    public R<List<SeckillItemEntity>> items() {
        return R.ok(seckillService.listItems());
    }

    /**
     * GET /api/seckill/item/{itemId} — 商品详情
     */
    @GetMapping("/item/{itemId}")
    public R<SeckillItemEntity> item(@PathVariable String itemId) {
        SeckillItemEntity item = seckillService.getItem(itemId);
        if (item == null) {
            return R.notFound("商品不存在");
        }
        return R.ok(item);
    }

    /**
     * POST /api/seckill/{itemId}/do — 秒杀下单
     */
    @PostMapping("/{itemId}/do")
    public R<Map<String, Object>> doSeckill(@PathVariable String itemId,
                                            @RequestAttribute String userId,
                                            @RequestAttribute String username) {
        Map<String, Object> result = seckillService.seckill(itemId, userId, username);
        if ((boolean) result.getOrDefault("success", false)) {
            return R.ok(result);
        }
        return R.badRequest((String) result.get("message"));
    }

    /**
     * GET /api/seckill/{itemId}/result — 秒杀结果查询
     */
    @GetMapping("/{itemId}/result")
    public R<Map<String, Object>> result(@PathVariable String itemId,
                                         @RequestAttribute String userId) {
        return R.ok(seckillService.queryResult(itemId, userId));
    }
}
