package org.jeecg.ai.drama.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.jeecg.ai.drama.entity.UserEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    UserEntity findByUsername(String username);

    @Select("SELECT * FROM sys_user WHERE email = #{email}")
    UserEntity findByEmail(String email);

    @Select("SELECT username FROM sys_user")
    List<String> selectAllUsernames();

    @Select("SELECT email FROM sys_user WHERE email IS NOT NULL")
    List<String> selectAllEmails();

    @Select("SELECT id FROM sys_user")
    List<String> selectAllUserIds();
}
