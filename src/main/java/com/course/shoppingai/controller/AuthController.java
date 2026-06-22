package com.course.shoppingai.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final Map<String, String> users = new ConcurrentHashMap<>();

    public AuthController() {
        users.put("管理员", "123456");
    }

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> payload) {
        String username = payload.getOrDefault("username", "").trim();
        String password = payload.getOrDefault("password", "");
        if (!users.containsKey(username) || !users.get(username).equals(password)) {
            return response(false, username, "", "账号或密码不正确，请重新输入。");
        }
        String role = "管理员".equals(username) ? "管理员" : "分析员";
        return response(true, username, role, "登录成功，演示系统已进入" + role + "角色。");
    }

    @PostMapping("/register")
    public Map<String, Object> register(@RequestBody Map<String, String> payload) {
        String username = payload.getOrDefault("username", "").trim();
        String password = payload.getOrDefault("password", "");
        if (username.isBlank() || password.length() < 6) {
            return response(false, username, "", "账号不能为空，密码至少六位。");
        }
        if (users.containsKey(username)) {
            return response(false, username, "", "账号已存在，请换一个名称。");
        }
        users.put(username, password);
        return response(true, username, "分析员", "注册成功，请使用新账号登录。");
    }

    private Map<String, Object> response(boolean success, String username, String role, String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", success);
        result.put("username", username);
        result.put("role", role);
        result.put("message", message);
        return result;
    }
}
