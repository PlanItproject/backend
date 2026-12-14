package com.trip.planit.User.config;

import com.trip.planit.User.security.JwtRequestFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.Http403ForbiddenEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import static org.springframework.security.config.Customizer.withDefaults;

@EnableWebSecurity
@Configuration
public class SecurityConfig {

    private final JwtRequestFilter jwtRequestFilter;

    public SecurityConfig(JwtRequestFilter jwtRequestFilter) {
        this.jwtRequestFilter = jwtRequestFilter;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // CSRF 비활성화 (stateless JWT 기반이므로)
        http.csrf(csrf -> csrf.disable());

        http
                .cors(withDefaults())
//                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED))

                // URL별 접근 권한 설정
                .authorizeHttpRequests(authorize -> authorize
                        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health").permitAll() // 배포 헬스체크
                        // WebSocket 엔드포인트(/ws/**)도 모두 허용
                        .requestMatchers("/ws/**").permitAll()

                        .requestMatchers("/index.html").permitAll()
                        .requestMatchers("/assets/**").permitAll()
                        .requestMatchers("/favicon.ico").permitAll()
                        .requestMatchers("/splash").permitAll()
                        .requestMatchers("/register").permitAll()
                        .requestMatchers("/login").permitAll()
                        .requestMatchers("/mypage").permitAll()

                        // 테스트 푸시 발송·전체 통계는 관리자 전용 (Role enum 이 ROLE_Admin 이라 hasRole("ADMIN") 은 매칭되지 않음)
                        .requestMatchers("/notifications/test-send/**").hasAuthority("ROLE_Admin")
                        .requestMatchers("/travel/recommend/statistics").hasAuthority("ROLE_Admin")
                        // 닉네임 → 내부 userId 조회는 관리자(테스트 발송) 전용. 기존: 누구나 사용자 ID 수집 가능
                        .requestMatchers("/notifications/nickname").hasAuthority("ROLE_Admin")
                        .requestMatchers("/admin/**").hasAuthority("ROLE_Admin")
                        .requestMatchers("/openchat/**", "/private/**").hasAnyRole("USER", "ADMIN") // ✅ 추가!
                        .requestMatchers("/user/**", "/chatrooms/**").hasAnyRole("USER", "ADMIN")
                        .requestMatchers("/public/users/**").permitAll()
                        .anyRequest().authenticated()
                )
                // 예외 처리 설정 (인증 실패 및 접근 거부)
                .exceptionHandling(exceptionHandling -> exceptionHandling
                        .authenticationEntryPoint(new Http403ForbiddenEntryPoint())
                        .accessDeniedHandler(accessDeniedHandler())
                );

        http.addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // swagger 클라이언트 쿠키 자동 저장하기 위한 메서드.
    // SecurityConfig에서만 CORS를 관리하도록 CorsConfigurationSource 빈 생성
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        // 허용할 Origin 목록 설정
        configuration.setAllowedOrigins(List.of("http://localhost:9090",
                "http://13.124.18.96:9090",
                "http://localhost:63342",
                "http://localhost:5173",
                "http://54.206.71.88:9090"
        ));
        // 허용할 HTTP 메서드 설정
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        // 모든 헤더 허용
        configuration.setAllowedHeaders(List.of("*"));
        // 쿠키(자격 증명) 전송 허용
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // 모든 경로에 대해 위 CORS 설정 적용
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    // 접근 거부 핸들러 빈 설정
    @Bean
    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.getWriter().write("Access Denied!");
        };
    }

    // 비밀번호 암호화 빈 설정 (BCrypt)
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
