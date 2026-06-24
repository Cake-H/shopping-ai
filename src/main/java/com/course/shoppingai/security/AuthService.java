package com.course.shoppingai.security;

import com.course.shoppingai.common.BusinessException;
import com.course.shoppingai.dto.LoginRequest;
import com.course.shoppingai.dto.LoginResponse;
import com.course.shoppingai.dto.RegisterRequest;
import com.course.shoppingai.entity.SysUser;
import com.course.shoppingai.mapper.OrderMapper;
import com.course.shoppingai.mapper.UserMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Map<String, TokenSession> sessions = new ConcurrentHashMap<>();

    public AuthService(UserMapper userMapper, OrderMapper orderMapper) {
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
    }

    public LoginResponse login(LoginRequest request) {
        SysUser user = userMapper.findByUsername(request.username().trim());
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BusinessException(401, "账号或密码不正确");
        }
        return issueToken(user);
    }

    public LoginResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (userMapper.findByUsername(username) != null) {
            throw new BusinessException("账号已存在，请更换用户名");
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole("USER");
        user.setNickname(request.nickname() == null || request.nickname().isBlank() ? username : request.nickname().trim());
        user.setCustomerId(orderMapper.randomCustomerId());
        user.setStatus(1);
        userMapper.insert(user);
        return issueToken(userMapper.findByUsername(username));
    }

    public SysUser validateToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        TokenSession session = sessions.get(token);
        if (session == null || session.expireAt().isBefore(Instant.now())) {
            sessions.remove(token);
            return null;
        }
        return session.user();
    }

    public void logout(String token) {
        if (token != null) {
            sessions.remove(token);
        }
    }

    public LoginResponse currentUser(SysUser user) {
        return new LoginResponse(null, user.getUsername(), user.getNickname(),
                user.getRole(), user.getCustomerId());
    }

    private LoginResponse issueToken(SysUser user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new TokenSession(user, Instant.now().plusSeconds(86400)));
        return new LoginResponse(token, user.getUsername(), user.getNickname(),
                user.getRole(), user.getCustomerId());
    }

    private record TokenSession(SysUser user, Instant expireAt) {}
}
