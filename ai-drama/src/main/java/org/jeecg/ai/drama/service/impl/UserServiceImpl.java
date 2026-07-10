package org.jeecg.ai.drama.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.ai.drama.common.Constants;
import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.UserEntity;
import org.jeecg.ai.drama.mapper.UserMapper;
import org.jeecg.ai.drama.service.BloomFilterService;
import org.jeecg.ai.drama.service.UserService;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, UserEntity> implements UserService {

    private final JavaMailSender mailSender;
    private final org.jeecg.ai.drama.config.MailConfig mailConfig;
    private final BloomFilterService bloomFilterService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /** 验证码缓存: email -> { code, expires, sentAt } */
    private final Map<String, VerifyCodeRecord> verifyCodes = new ConcurrentHashMap<>();

    public UserServiceImpl(JavaMailSender mailSender,
                           org.jeecg.ai.drama.config.MailConfig mailConfig,
                           BloomFilterService bloomFilterService) {
        this.mailSender = mailSender;
        this.mailConfig = mailConfig;
        this.bloomFilterService = bloomFilterService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserEntity register(String username, String password, String nickname, String email, String code) {
        // 校验验证码
        VerifyCodeRecord record = verifyCodes.get(email);
        if (record == null || !record.code.equals(code)) {
            throw new RuntimeException("验证码错误");
        }
        if (System.currentTimeMillis() > record.expires) {
            verifyCodes.remove(email);
            throw new RuntimeException("验证码已过期，请重新发送");
        }

        // 检查重复 — Bloom filter 守卫
        if (bloomFilterService.mightContainUsername(username)
                && baseMapper.findByUsername(username) != null) {
            throw new RuntimeException("用户名已存在");
        }
        if (bloomFilterService.mightContainEmail(email)
                && baseMapper.findByEmail(email) != null) {
            throw new RuntimeException("邮箱已注册");
        }

        // 验证码校验通过后清除
        verifyCodes.remove(email);

        // 创建用户
        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setEmail(email);
        user.setRole("user");
        user.setBalance(0.0);
        user.setPoints(0);
        user.setCreatedAt(LocalDateTime.now());
        save(user);

        // 新增数据同步到 Bloom filter
        bloomFilterService.putUsername(user.getUsername());
        if (user.getEmail() != null) {
            bloomFilterService.putEmail(user.getEmail());
        }
        bloomFilterService.putUserId(user.getId());

        return user;
    }

    @Override
    public UserEntity login(String username, String password) {
        // Bloom filter 守卫：用户名肯定不存在则直接短路
        if (!bloomFilterService.mightContainUsername(username)) {
            throw new RuntimeException("用户名或密码错误");
        }
        UserEntity user = baseMapper.findByUsername(username);
        if (user == null) {
            throw new RuntimeException("用户名或密码错误");
        }
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new RuntimeException("用户名或密码错误");
        }
        return user;
    }

    @Override
    public UserEntity getById(String id) {
        // Bloom filter 守卫：用户 ID 肯定不存在则直接返回 null
        if (!bloomFilterService.mightContainUserId(id)) {
            return null;
        }
        return baseMapper.selectById(id);
    }

    @Override
    public void sendVerifyCode(String email) {
        if (email == null || !email.contains("@")) {
            throw new RuntimeException("请输入有效的邮箱地址");
        }

        // 检查用户是否存在 — Bloom filter 守卫
        if (bloomFilterService.mightContainEmail(email)
                && baseMapper.findByEmail(email) != null) {
            throw new RuntimeException("该邮箱已注册");
        }

        // 频率限制（60秒）
        VerifyCodeRecord last = verifyCodes.get(email);
        if (last != null && System.currentTimeMillis() - last.sentAt < 60_000) {
            throw new RuntimeException("验证码已发送，请 60 秒后再试");
        }

        // 生成6位验证码
        SecureRandom random = new SecureRandom();
        String code = String.valueOf(100000 + random.nextInt(900000));

        verifyCodes.put(email, new VerifyCodeRecord(code,
                System.currentTimeMillis() + 600_000, System.currentTimeMillis()));

        // 发送邮件
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(mailConfig.getFrom());
        msg.setTo(email);
        msg.setSubject("AI短剧工坊 - 邮箱验证码");
        msg.setText("您的验证码是：" + code + "，10分钟内有效，请勿泄露给他人。");
        mailSender.send(msg);
    }

    @Override
    public double getBalance(String userId) {
        UserEntity user = getById(userId);
        return user != null ? (user.getBalance() != null ? user.getBalance() : 0.0) : 0.0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductBalance(String userId, double amount) {
        UserEntity user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        double bal = user.getBalance() != null ? user.getBalance() : 0.0;
        if (bal < amount) {
            throw new RuntimeException("余额不足");
        }
        user.setBalance(Math.round((bal - amount) * 100) / 100.0);
        updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addBalance(String userId, double amount) {
        UserEntity user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        double bal = user.getBalance() != null ? user.getBalance() : 0.0;
        user.setBalance(Math.round((bal + amount) * 100) / 100.0);
        updateById(user);
    }

    @Override
    public int getPoints(String userId) {
        UserEntity user = getById(userId);
        return user != null ? (user.getPoints() != null ? user.getPoints() : 0) : 0;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addPoints(String userId, int points) {
        if (points <= 0) return;
        UserEntity user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        int cur = user.getPoints() != null ? user.getPoints() : 0;
        user.setPoints(cur + points);
        updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deductPoints(String userId, int points) {
        if (points <= 0) return;
        UserEntity user = getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }
        int cur = user.getPoints() != null ? user.getPoints() : 0;
        if (cur < points) {
            throw new RuntimeException("积分不足");
        }
        user.setPoints(cur - points);
        updateById(user);
    }

    @Override
    public List<String> getDramaIds(String userId) {
        UserEntity user = getById(userId);
        if (user == null) return new java.util.ArrayList<>();
        String ids = user.getDramaIds();
        if (ids == null || ids.trim().isEmpty()) return new java.util.ArrayList<>();
        String[] parts = ids.split(",");
        java.util.List<String> list = new java.util.ArrayList<>();
        for (String p : parts) {
            p = p.trim();
            if (!p.isEmpty()) list.add(p);
        }
        return list;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addDramaId(String userId, String dramaId) {
        UserEntity user = getById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        String ids = user.getDramaIds();
        java.util.List<String> list = new java.util.ArrayList<>();
        if (ids != null && !ids.trim().isEmpty()) {
            list.addAll(java.util.Arrays.asList(ids.split(",")));
        }
        String trimmed = dramaId.trim();
        if (!list.contains(trimmed)) {
            list.add(trimmed);
        }
        user.setDramaIds(String.join(",", list));
        updateById(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeDramaId(String userId, String dramaId) {
        UserEntity user = getById(userId);
        if (user == null) throw new RuntimeException("用户不存在");
        String ids = user.getDramaIds();
        if (ids == null || ids.trim().isEmpty()) return;
        java.util.List<String> list = new java.util.ArrayList<>();
        for (String p : ids.split(",")) {
            if (!p.trim().equals(dramaId.trim())) {
                list.add(p.trim());
            }
        }
        user.setDramaIds(String.join(",", list));
        updateById(user);
    }

    /** 验证码记录 */
    public static class VerifyCodeRecord {
        public final String code;
        public final long expires;
        public final long sentAt;

        public VerifyCodeRecord(String code, long expires, long sentAt) {
            this.code = code;
            this.expires = expires;
            this.sentAt = sentAt;
        }
    }
}
