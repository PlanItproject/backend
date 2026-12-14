package com.trip.planit.Notification.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.FirebaseMessaging;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;

import java.io.IOException;
import java.io.InputStream;

/**
 * FCM 서비스 계정 키 위치를 설정으로 받는다.
 * 기존: classpath 의 firebase/planit2025.json 고정. 이 파일은 .gitignore 대상이라 CI 에서 빌드한 jar 에는 없고,
 *       그 이미지는 기동 시 "Failed to initialize Firebase" 로 바로 종료됐다.
 * 변경: FIREBASE_CREDENTIALS(예: file:/config/firebase.json) 로 실행 시 주입. 지정하지 않으면 기존 classpath 경로.
 */
@Configuration
public class FirebaseConfig {

    @Value("${firebase.credentials:${FIREBASE_CREDENTIALS:classpath:firebase/planit2025.json}}")
    private Resource credentials;

    @Bean
    public FirebaseMessaging firebaseMessaging() {
        if (!credentials.exists()) {
            throw new IllegalStateException("Firebase 서비스 계정 키를 찾을 수 없습니다: " + credentials
                    + " (FIREBASE_CREDENTIALS 환경변수로 경로를 지정하세요)");
        }
        try (InputStream serviceAccount = credentials.getInputStream()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
            }
            return FirebaseMessaging.getInstance();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to initialize Firebase", e);
        }
    }
}
