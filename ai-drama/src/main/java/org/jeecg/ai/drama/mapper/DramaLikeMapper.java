package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.ai.drama.entity.DramaLikeEntity;

/**
 * 点赞记录 Mapper
 */
@Mapper
public interface DramaLikeMapper extends BaseMapper<DramaLikeEntity> {

    /** 查询用户是否已点赞 */
    @Select("SELECT COUNT(*) FROM sys_drama_like WHERE drama_id = #{dramaId} AND user_id = #{userId}")
    int countByDramaIdAndUserId(@Param("dramaId") String dramaId, @Param("userId") String userId);
}
