package org.jeecg.ai.drama.service;

import org.jeecg.ai.drama.entity.MembershipEntity;

import java.util.Map;

public interface MembershipService {

    /** 获取会员方案列表 */
    Map<String, Object> getVipPlans();

    /** 查询会员状态 */
    MembershipEntity getMembership(String userId);

    /** 开通/续期会员 */
    MembershipEntity subscribe(String userId, String username, String plan, String payment);

    /** 处理支付成功后的会员开通 */
    MembershipEntity activateVip(String userId, String plan);
}
