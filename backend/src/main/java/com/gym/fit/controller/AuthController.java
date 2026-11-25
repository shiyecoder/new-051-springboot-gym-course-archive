package com.gym.fit.controller;

import com.gym.fit.common.Result;
import com.gym.fit.common.UserContext;
import com.gym.fit.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/** 认证：登录 / 注册 / 资料 / 改密（需求文档 5.2） */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired private AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        return Result.ok(authService.login(body.get("username"), body.get("password")));
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        return Result.ok(authService.register(body));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        authService.logout();
        return Result.ok();
    }

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(authService.profile(UserContext.id()));
    }

    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(@RequestBody Map<String, String> body) {
        authService.updateProfile(UserContext.id(), body);
        return Result.ok(authService.profile(UserContext.id()));
    }

    @PutMapping("/password")
    public Result<Void> password(@RequestBody Map<String, String> body) {
        authService.changePassword(UserContext.id(), body.get("oldPassword"), body.get("newPassword"));
        return Result.ok();
    }
}
