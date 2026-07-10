package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.ai.drama.common.VipPlanInfo;
import org.jeecg.ai.drama.entity.MembershipEntity;
import org.jeecg.ai.drama.mapper.MembershipMapper;
import org.jeecg.ai.drama.service.MembershipService;
import org.jeecg.ai.drama.entity.UserEntity;
import org.jeecg.ai.drama.service.UserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class MembershipServiceImpl extends ServiceImpl<MembershipMapper, MembershipEntity> implements MembershipService {

    private final UserService userService;

    public MembershipServiceImpl(UserService userService) {
        this.userService = userService;
    }

    @Override
    public Map<String, Object> getVipPlans() {
        Map<String, Object> plans = new LinkedHashMap<>();
        for (VipPlanInfo plan : VipPlanInfo.values()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", plan.getName());
            item.put("price", plan.getPrice());
            item.put("durationDays", plan.getDurationDays());
            item.put("icon", plan.getIcon());
            plans.put(plan.getCode(), item);
        }
        return plans;
    }

    @Override
    public MembershipEntity getMembership(String userId) {
        MembershipEntity m = baseMapper.findLatestByUserId(userId);
        if (m == null) return null;
        if (m.getExpireAt() != null && m.getExpireAt().isBefore(LocalDateTime.now())) {
            m.setStatus("expired");
            updateById(m);
        }
        return m;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MembershipEntity subscribe(String userId, String username, String plan, String payment) {
        VipPlanInfo planInfo = VipPlanInfo.fromCode(plan);
        if (planInfo == null) {
            throw new RuntimeException("无效的会员方案");
        }

        if ("balance".equals(payment)) {
            userService.deductBalance(userId, planInfo.getPrice());
        } else if (!"wechat".equals(payment)) {
            throw new RuntimeException("请选择有效的支付方式");
        }

        return activateVipInternal(userId, username, plan, planInfo);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MembershipEntity activateVip(String userId, String plan) {
        VipPlanInfo planInfo = VipPlanInfo.fromCode(plan);
        if (planInfo == null) return null;

        UserEntity user = userService.getById(userId);
        if (user == null) return null;

        return activateVipInternal(userId, user.getUsername(), plan, planInfo);
    }

    private MembershipEntity activateVipInternal(String userId, String username,
                                                  String plan, VipPlanInfo planInfo) {
        MembershipEntity membership = baseMapper.findLatestByUserId(userId);
        LocalDateTime now = LocalDateTime.now();

        if (membership != null) {
            LocalDateTime baseDate = "active".equals(membership.getStatus())
                    && membership.getExpireAt() != null
                    && membership.getExpireAt().isAfter(now)
                    ? membership.getExpireAt() : now;
            membership.setExpireAt(baseDate.plusDays(planInfo.getDurationDays()));
            membership.setPlan(plan);
            membership.setStatus("active");
            membership.setUpdatedAt(LocalDateTime.now());
            updateById(membership);
        } else {
            membership = new MembershipEntity();
            membership.setUserId(userId);
            membership.setUsername(username);
            membership.setPlan(plan);
            membership.setStatus("active");
            membership.setExpireAt(now.plusDays(planInfo.getDurationDays()));
            membership.setCreatedAt(now);
            membership.setUpdatedAt(now);
            save(membership);
        }

        return membership;
    }

}
