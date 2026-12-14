package com.trip.planit.User.security;

import com.trip.planit.User.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Date;

@Slf4j
@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String SECRET_KEY;

    private static final long EXPIRATION_TIME = 86400000; // 1일

    // 서명 키와 파서는 불변이므로 기동 시 1회만 생성해 재사용 (요청마다 Base64 디코딩/파서 생성 제거)
    private Key signingKey;
    private JwtParser parser;

    @PostConstruct
    void init() {
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET_KEY));
        this.parser = Jwts.parserBuilder().setSigningKey(signingKey).build();
    }

    // 토큰 생성 (이메일과 역할을 포함)
    public String generateToken(String email, Role role) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + EXPIRATION_TIME);
        return Jwts.builder()
                .setSubject(email)
                .claim("role", role.name())
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(signingKey, SignatureAlgorithm.HS512)
                .compact();
    }

    /**
     * 서명·만료를 한 번에 검증하고 클레임을 반환한다.
     * 서명이 틀리거나 만료되었으면 JwtException 을 던진다.
     */
    public Claims parseClaims(String token) {
        return parser.parseClaimsJws(token.replace("Bearer ", "")).getBody();
    }

    // 이메일 추출
    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    // 토큰에서 역할 추출 (생성 시 "role" 클레임으로 저장한 값 사용)
    public Role extractUserRole(String token) {
        return Role.valueOf((String) parseClaims(token).get("role"));
    }

    // 토큰 유효성 확인 (이메일 일치 및 만료 여부)
    public Boolean validateToken(String token, UserDetails userDetails) {
        Claims claims = parseClaims(token);
        return claims.getSubject().equals(userDetails.getUsername())
                && claims.getExpiration().after(new Date());
    }

    // 토큰 만료 시간 반환
    public Date getExpirationDateFromToken(String token) {
        return parseClaims(token).getExpiration();
    }
}
