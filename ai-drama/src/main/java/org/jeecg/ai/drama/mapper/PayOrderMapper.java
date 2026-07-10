package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.ai.drama.entity.PayOrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PayOrderMapper extends BaseMapper<PayOrderEntity> {

    @Select("SELECT * FROM sys_pay_order WHERE id = #{orderId} AND user_id = #{userId}")
    PayOrderEntity findByOrderIdAndUserId(String orderId, String userId);
}
