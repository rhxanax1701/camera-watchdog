package com.thedoctor.camerawatchdog;

import io.jsonwebtoken.Jwts;
import org.springframework.web.bind.annotation.*;
import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    static final String USERNAME = "admin";
    static final String PASSWORD = "changeme123";

    @PostMapping("/login")
    public Map<String, String> login(@RequestBody Map<String, String> body) {
        if (!USERNAME.equals(body.get("username")) || !PASSWORD.equals(body.get("password"))) {
            throw new RuntimeException("Invalid credentials");
        }
        String token = Jwts.builder()
            .subject(USERNAME)
            .issuedAt(new Date())
            .expiration(new Date(System.currentTimeMillis() + 86400000))
            .signWith(JwtFilter.KEY)
            .compact();
        return Map.of("token", token);
    }
}