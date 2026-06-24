package com.course.shoppingai.controller;

import com.course.shoppingai.common.Result;
import com.course.shoppingai.dto.LoginRequest;
import com.course.shoppingai.dto.LoginResponse;
import com.course.shoppingai.dto.RegisterRequest;
import com.course.shoppingai.entity.SysUser;
import com.course.shoppingai.security.AuthService;
import com.course.shoppingai.security.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final Logger log = LoggerFactory.getLogger(AuthController.class);

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        log.info("调用 AuthService.login，用户登录，username={}", request.username());
        return Result.ok("登录成功", authService.login(request));
    }

    @PostMapping("/register")
    public Result<LoginResponse> register(@Valid @RequestBody RegisterRequest request) {
        log.info("调用 AuthService.register，用户注册，username={}", request.username());
        return Result.ok("注册成功", authService.register(request));
    }

    @GetMapping("/me")
    public Result<LoginResponse> me() {
        SysUser user = UserContext.get();
        log.info("调用 AuthService.currentUser，获取当前登录用户，username={}", user.getUsername());
        return Result.ok(authService.currentUser(user));
    }

    @PostMapping("/logout")
    public Result<Void> logout(HttpServletRequest request) {
        log.info("调用 AuthService.logout，用户退出登录");
        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            authService.logout(token.substring(7));
        }
        return Result.ok("已退出登录", null);
    }
}
