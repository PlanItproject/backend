package com.trip.planit.User.security;

import com.trip.planit.User.entity.CookieRule;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.micrometer.common.lang.NonNull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Date;

/**
 * 쿠키의 access token 을 검증해 SecurityContext 를 채운다.
 * - 요청당 JWT 파싱(서명 검증) 1회 (기존 4~5회)
 * - 쿠키 값/토큰 등 민감정보를 stdout 으로 출력하던 System.out.println 제거
 */
@Slf4j
@Component
public class JwtRequestFilter extends OncePerRequestFilter {

    @Autowired
    @Qualifier("customUserDetailsService")
    private UserDetailsService userDetailsService;

    private final JwtUtil jwtUtil;
    private final CookieUtil cookieUtil;

    @Autowired
    public JwtRequestFilter(JwtUtil jwtUtil, CookieUtil cookieUtil) {
        this.jwtUtil = jwtUtil;
        this.cookieUtil = cookieUtil;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri.startsWith("/public/users/") || uri.startsWith("/swagger-ui/") || uri.startsWith("/v3/api-docs/");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {

        if (request.getCookies() != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String jwt = cookieUtil.resolveTokenFromCookie(request.getCookies(), CookieRule.ACCESS_TOKEN_NAME);
            if (jwt != null && !jwt.isEmpty()) {
                authenticate(jwt, request);
            }
        }
        filterChain.doFilter(request, response);
    }

    private void authenticate(String jwt, HttpServletRequest request) {
        try {
            Claims claims = jwtUtil.parseClaims(jwt); // 서명 + 만료 검증 (1회)
            String email = claims.getSubject();
            if (email == null || claims.getExpiration().before(new Date())) {
                return;
            }
            UserDetails userDetails = userDetailsService.loadUserByUsername(email);
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Invalid JWT: {}", e.getMessage());
        } catch (UsernameNotFoundException e) {
            log.debug("JWT subject not found: {}", e.getMessage());
        }
    }
}
