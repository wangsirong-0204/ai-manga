package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.ai.drama.entity.MembershipEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MembershipMapper extends BaseMapper<MembershipEntity> {

    @Select("SELECT * FROM sys_membership WHERE user_id = #{userId} ORDER BY created_at DESC LIMIT 1")
    MembershipEntity findLatestByUserId(String userId);

    @Select("SELECT * FROM sys_membership WHERE status = 'active' AND expire_at < NOW()")
    List<MembershipEntity> findExpiredMemberships();
}
