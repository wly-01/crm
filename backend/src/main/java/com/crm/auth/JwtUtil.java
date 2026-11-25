package com.crm.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Base64;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.Mac;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class JwtUtil {
    private final AuthMapper authMapper;
    @Value("${crm.jwt.secret:}")
    private String secret;

    @Value("${crm.jwt.expire-seconds:86400}")
    private long expireSeconds;

    @PostConstruct
    void initializeKey() {
        if (secret == null || secret.isBlank()) {
            byte[] random = new byte[48];
            new SecureRandom().nextBytes(random);
            secret = Base64.getEncoder().encodeToString(random);
            org.slf4j.LoggerFactory.getLogger(JwtUtil.class).warn("未配置 CRM_JWT_SECRET，使用本次进程的随机密钥；重启后需重新登录。生产环境请设置独立密钥。");
        }
        key(); // Fail startup for a configured key that is too short.
    }

    private String credentialTag(String passwordHash) {
        if (passwordHash == null) throw new IllegalArgumentException("员工不存在");
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key());
            return Base64.getUrlEncoder().withoutPadding().encodeToString(
                    mac.doFinal(("crm-session:" + passwordHash).getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.GeneralSecurityException e) { throw new IllegalStateException(e); }
    }

    public boolean currentCredentials(Claims claims, String passwordHash) {
        String tag = claims.get("credential", String.class);
        return passwordHash != null && tag != null && MessageDigest.isEqual(
                tag.getBytes(StandardCharsets.UTF_8), credentialTag(passwordHash).getBytes(StandardCharsets.UTF_8));
    }

    private SecretKey key() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String generate(Long employeeId, String employeeNo, String name) {
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .subject(String.valueOf(employeeId))
                .claim("employeeNo", employeeNo)
                .claim("name", name)
                .claim("credential", credentialTag(authMapper.findPasswordHashById(employeeId)))
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireSeconds * 1000))
                .signWith(key())
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parser().verifyWith(key()).build().parseSignedClaims(token).getPayload();
    }
}
