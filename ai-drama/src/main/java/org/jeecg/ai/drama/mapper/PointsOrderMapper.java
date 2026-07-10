package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.ai.drama.entity.PointsOrderEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PointsOrderMapper extends BaseMapper<PointsOrderEntity> {

    @Select("SELECT * FROM sys_points_order WHERE idempotent_key = #{key}")
    PointsOrderEntity findByIdempotentKey(String key);

    @Select("SELECT idempotent_key FROM sys_points_order")
    List<String> selectAllIdempotentKeys();
}
