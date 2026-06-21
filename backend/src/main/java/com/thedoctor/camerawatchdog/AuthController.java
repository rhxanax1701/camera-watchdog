package com.thedoctor.camerawatchdog;

import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Value("${app.auth.username}")
    private String username;

    @Value("${app.auth.password}")
    private String password;

    @Autowired
    private JwtFilter jwtFilter;

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Map<String, String> body) {
        if (!username.equals(body.get("username")) || !password.equals(body.get("password"))) {
            throw new RuntimeException("Invalid credentials");
        }
        String token = Jwts.builder()
            .subject(username)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 86400000))
            .signWith(jwtFilter.key)
            .compact();
        return Map.of("token", token);
    }
}