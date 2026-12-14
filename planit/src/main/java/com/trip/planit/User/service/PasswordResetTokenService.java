package com.trip.planit.User.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * 비밀번호 재설정용 1회용 토큰.
 * - 이메일 인증 코드 검증에 성공한 경우에만 발급한다.
 * - Redis 에는 토큰 원문이 아니라 SHA-256 해시를 키로 저장한다 (Redis 가 노출돼도 토큰 재사용 불가).
 * - 유효시간 10분, 사용 즉시 GETDEL 로 원자적으로 삭제해 재사용을 막는다 (Redis 6.2 이상).
 */
@Service
@RequiredArgsConstructor
public class PasswordResetTokenService {

    private static final String KEY_PREFIX = "pwd-reset:";
    static final Duration TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StringRedisTemplate redisTemplate;

    public String issue(String email) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        redisTemplate.opsForValue().set(KEY_PREFIX + sha256(token), email, TTL);
        return token;
    }

    /** 토큰이 유효하면 삭제하면서 발급 대상 이메일을 돌려준다. 한 번 쓰면 다시 쓸 수 없다. */
    public Optional<String> consume(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(redisTemplate.opsForValue().getAndDelete(KEY_PREFIX + sha256(token)));
    }

    private static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
