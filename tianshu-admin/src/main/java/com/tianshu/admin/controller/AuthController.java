package com.tianshu.admin.controller;

import com.tianshu.common.result.Result;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 用户认证控制器
 */
@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    // 硬编码的用户名和密码
    private static final String VALID_USERNAME = "tianshu";
    private static final String VALID_PASSWORD = "tianshu";

    /**
     * 用户登录
     * @param loginRequest 登录请求（包含 username 和 password）
     * @return 登录结果
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> loginRequest) {
        String username = loginRequest.get("username");
        String password = loginRequest.get("password");

        logger.info("[Auth] 收到登录请求，用户名: {}", username);

        // 验证用户名和密码
        if (VALID_USERNAME.equals(username) && VALID_PASSWORD.equals(password)) {
            // 登录成功，生成 token
            String token = UUID.randomUUID().toString().replace("-", "");
            
            Map<String, Object> data = new HashMap<>();
            data.put("username", username);
            data.put("token", token);
            
            logger.info("[Auth] 用户 {} 登录成功", username);
            return Result.success("登录成功", data);
        } else {
            logger.warn("[Auth] 用户 {} 登录失败，用户名或密码错误", username);
            return Result.error("用户名或密码错误");
        }
    }
}
