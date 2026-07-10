package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.ai.drama.entity.SeckillItemEntity;

/**
 * 秒杀商品 Mapper — 含 CAS 乐观锁扣减
 */
@Mapper
public interface SeckillItemMapper extends BaseMapper<SeckillItemEntity> {

    /** 乐观锁（CAS）扣减库存：stock > 0 且 version 匹配时更新 */
    @Update("UPDATE sys_seckill_item SET stock = stock - 1, version = version + 1 " +
            "WHERE id = #{id} AND stock > 0 AND version = #{version}")
    int casDeductStock(@Param("id") String id, @Param("version") Integer version);

    /** 释放库存（CAS 回补）：超时未支付时恢复 */
    @Update("UPDATE sys_seckill_item SET stock = stock + 1, version = version + 1 " +
            "WHERE id = #{id} AND version = #{version}")
    int casReleaseStock(@Param("id") String id, @Param("version") Integer version);
}
