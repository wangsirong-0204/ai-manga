package org.jeecg.ai.drama.service;

import org.jeecg.ai.drama.entity.UserEntity;

import java.util.List;

public interface UserService {

    /** 注册 */
    UserEntity register(String username, String password, String nickname, String email, String code);

    /** 登录 */
    UserEntity login(String username, String password);

    /** 根据ID查询 */
    UserEntity getById(String id);

    /** 发送邮箱验证码 */
    void sendVerifyCode(String email);

    /** 查询用户余额 */
    double getBalance(String userId);

    /** 扣减余额 */
    void deductBalance(String userId, double amount);

    /** 增加余额 */
    void addBalance(String userId, double amount);

    /** 查询积分 */
    int getPoints(String userId);

    /** 增加积分 */
    void addPoints(String userId, int points);

    /** 扣减积分 */
    void deductPoints(String userId, int points);

    /** 获取作品ID列表 */
    List<String> getDramaIds(String userId);

    /** 添加作品ID */
    void addDramaId(String userId, String dramaId);

    /** 移除作品ID */
    void removeDramaId(String userId, String dramaId);
}
