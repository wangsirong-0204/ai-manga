package org.jeecg.ai.drama.controller;

import org.jeecg.ai.drama.common.R;
import org.jeecg.ai.drama.entity.UserEntity;
import org.jeecg.ai.drama.service.ReportService;
import org.jeecg.ai.drama.service.UserService;
import org.jeecg.ai.drama.util.JwtUtil;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证控制器 - 注册 / 登录 / 刷新 Token
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final JwtUtil jwtUtil;
    private final ReportService reportService;

    public AuthController(UserService userService, JwtUtil jwtUtil, ReportService reportService) {
        this.userService = userService;
        this.jwtUtil = jwtUtil;
        this.reportService = reportService;
    }

    /**
     * POST /api/auth/sendCode - 发送邮箱验证码
     */
    @PostMapping("/sendCode")
    public R<Void> sendCode(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        userService.sendVerifyCode(email);
        return R.ok("验证码已发送到邮箱", null);
    }

    /**
     * POST /api/auth/register - 注册
     */
    @PostMapping("/register")
    public R<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String nickname = body.get("nickname");
        String email = body.get("email");
        String code = body.get("code");

        if (username == null || password == null || email == null || code == null) {
            return R.badRequest("用户名、密码、邮箱、验证码不能为空");
        }
        if (username.length() < 3) {
            return R.badRequest("用户名至少3个字符");
        }
        if (password.length() < 6) {
            return R.badRequest("密码至少6个字符");
        }

        try {
            UserEntity user = userService.register(username, password, nickname, email, code);
            // 上报注册事件到 JeecgBoot
            reportService.reportRegister();
            Map<String, Object> result = new HashMap<>();
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("nickname", user.getNickname());
            userInfo.put("role", user.getRole());
            result.put("user", userInfo);
            result.put("accessToken", jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole()));
            result.put("refreshToken", jwtUtil.generateRefreshToken(user.getId()));
            return R.ok("注册成功", result);
        } catch (RuntimeException e) {
            return R.badRequest(e.getMessage());
        }
    }

    /**
     * POST /api/auth/login - 登录
     */
    @PostMapping("/login")
    public R<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");

        if (username == null || password == null) {
            return R.badRequest("用户名和密码不能为空");
        }

        try {
            UserEntity user = userService.login(username, password);
            Map<String, Object> result = new HashMap<>();
            Map<String, Object> userInfo = new HashMap<>();
            userInfo.put("id", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("nickname", user.getNickname());
            userInfo.put("role", user.getRole());
            result.put("user", userInfo);
            result.put("accessToken", jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole()));
            result.put("refreshToken", jwtUtil.generateRefreshToken(user.getId()));
            return R.ok("登录成功", result);
        } catch (RuntimeException e) {
            return R.unauthorized(e.getMessage());
        }
    }

    /**
     * POST /api/auth/refresh - 无感刷新 Token
     */
    @PostMapping("/refresh")
    public R<Map<String, String>> refresh(@RequestBody Map<String, String> body) {
        String refreshToken = body.get("refreshToken");
        if (refreshToken == null) {
            return R.badRequest("缺少 refreshToken");
        }

        try {
            io.jsonwebtoken.Claims claims = jwtUtil.parseRefreshToken(refreshToken);
            String userId = claims.getSubject();
            UserEntity user = userService.getById(userId);
            if (user == null) {
                return R.unauthorized("用户不存在");
            }

            Map<String, String> result = new HashMap<>();
            result.put("accessToken", jwtUtil.generateAccessToken(user.getId(), user.getUsername(), user.getRole()));
            result.put("refreshToken", jwtUtil.generateRefreshToken(user.getId()));
            return R.ok("刷新成功", result);
        } catch (io.jsonwebtoken.ExpiredJwtException e) {
            return R.unauthorized("登录已过期，请重新登录");
        } catch (Exception e) {
            return R.unauthorized("Refresh Token 无效");
        }
    }

    /**
     * GET /api/auth/me - 获取当前用户信息
     */
    @GetMapping("/me")
    public R<Map<String, Object>> me(@RequestAttribute String userId) {
        UserEntity user = userService.getById(userId);
        if (user == null) {
            return R.notFound("用户不存在");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("role", user.getRole());
        result.put("balance", user.getBalance() != null ? user.getBalance() : 0.0);
        result.put("points", user.getPoints() != null ? user.getPoints() : 0);
        return R.ok(result);
    }
}
