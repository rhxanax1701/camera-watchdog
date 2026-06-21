package com.thedoctor.camerawatchdog;

import io.jsonwebtoken.Jwts;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.util.Base64;
import java.util.List;

@Component
public class JwtFilter implements Filter {
    static final String SECRET = "change_this_to_a_long_random_secret_key_min_32_bytes_xyz";
    static SecretKey KEY = new SecretKeySpec(SECRET.getBytes(), "HmacSHA256");

    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain) throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) req;
        String path = httpReq.getRequestURI();
        if (path.equals("/api/auth/login")) { chain.doFilter(req, res); return; }

        String header = httpReq.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            try {
                Jwts.parser().verifyWith(KEY).build().parseSignedClaims(header.substring(7));
                SecurityContextHolder.getContext().setAuthentication(
                    new UsernamePasswordAuthenticationToken("user", null, List.of()));
                chain.doFilter(req, res);
                return;
            } catch (Exception e) { /* falls through to 401 */ }
        }
        ((HttpServletResponse) res).sendError(401, "Unauthorized");
    }
}