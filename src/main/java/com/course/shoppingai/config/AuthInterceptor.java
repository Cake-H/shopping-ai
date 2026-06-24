package com.course.shoppingai.config;

import com.course.shoppingai.common.BusinessException;
import com.course.shoppingai.common.RequireRole;
import com.course.shoppingai.entity.SysUser;
import com.course.shoppingai.security.AuthService;
import com.course.shoppingai.security.UserContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Arrays;
import java.util.Set;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private static final Set<String> PUBLIC_PATHS = Set.of(
            "/api/auth/login",
            "/api/auth/register"
    );

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        if (PUBLIC_PATHS.contains(path)) {
            return true;
        }
        if (!path.startsWith("/api/")) {
            return true;
        }

        String token = request.getHeader("Authorization");
        if (token != null && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        SysUser user = authService.validateToken(token);
        if (user == null) {
            throw new BusinessException(401, "未登录或登录已过期，请重新登录");
        }
        UserContext.set(user);

        if (handler instanceof HandlerMethod method) {
            RequireRole role = method.getMethodAnnotation(RequireRole.class);
            if (role == null) {
                role = method.getBeanType().getAnnotation(RequireRole.class);
            }
            if (role != null) {
                boolean allowed = Arrays.stream(role.value())
                        .anyMatch(r -> r.equalsIgnoreCase(user.getRole()));
                if (!allowed) {
                    throw new BusinessException(403, "无权限访问该资源");
                }
            }
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception ex) {
        UserContext.clear();
    }
}
