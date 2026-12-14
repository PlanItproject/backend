package com.trip.planit;

import com.google.firebase.messaging.FirebaseMessaging;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

// CI 에서 외부 DB·FCM 없이 컨텍스트를 띄우도록 test 프로필(H2) 사용
// 기존: 기본 프로필로 운영 RDS 접속을 시도해 CI 에서 항상 실패 → 워크플로가 테스트를 건너뛰고 있었음
@SpringBootTest
@ActiveProfiles("test")
class PlanitApplicationTests {

	@MockitoBean
	FirebaseMessaging firebaseMessaging;

	@Test
	void contextLoads() {
	}

}
