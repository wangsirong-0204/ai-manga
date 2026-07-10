package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.ai.drama.entity.SeckillOrderEntity;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 秒杀订单 Mapper
 */
@Mapper
public interface SeckillOrderMapper extends BaseMapper<SeckillOrderEntity> {

    /** 查询用户是否已抢购过该商品（一人一单） */
    @Select("SELECT COUNT(*) FROM sys_seckill_order WHERE item_id = #{itemId} AND user_id = #{userId}")
    int countByItemAndUser(@Param("itemId") String itemId, @Param("userId") String userId);

    /** 查询超时未支付的秒杀订单（15分钟前创建的待支付订单） */
    @Select("SELECT * FROM sys_seckill_order WHERE status = 0 AND created_at < #{deadline}")
    List<SeckillOrderEntity> findExpiredOrders(@Param("deadline") LocalDateTime deadline);

    /** 将订单标记为已取消 */
    @Update("UPDATE sys_seckill_order SET status = 2 WHERE id = #{id} AND status = 0")
    int cancelOrder(@Param("id") String id);
}
