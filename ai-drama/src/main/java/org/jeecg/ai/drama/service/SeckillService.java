package org.jeecg.ai.drama.service;

import org.jeecg.ai.drama.entity.SeckillItemEntity;

import java.util.List;
import java.util.Map;

/**
 * 秒杀服务
 */
public interface SeckillService {

    /** 获取秒杀商品列表 */
    List<SeckillItemEntity> listItems();

    /** 获取单个商品 */
    SeckillItemEntity getItem(String itemId);

    /** 秒杀下单 */
    Map<String, Object> seckill(String itemId, String userId, String username);

    /** 秒杀结果查询 */
    Map<String, Object> queryResult(String itemId, String userId);
}
