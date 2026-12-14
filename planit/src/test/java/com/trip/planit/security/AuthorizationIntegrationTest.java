package com.trip.planit.security;

import com.google.firebase.messaging.FirebaseMessaging;
import com.trip.planit.Chat.entity.ChatParticipant;
import com.trip.planit.Chat.entity.OpenChatRoom;
import com.trip.planit.Chat.repository.ChatParticipantRepository;
import com.trip.planit.Chat.repository.ChatRoomRepository;
import com.trip.planit.Notification.entity.NotificationEntity;
import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.Notification.repository.NotificationRepository;
import com.trip.planit.User.entity.*;
import com.trip.planit.User.repository.UserRepository;
import com.trip.planit.community.bookmark.entity.SavedPost;
import com.trip.planit.community.bookmark.repository.SavedPostRepository;
import com.trip.planit.community.post.entity.Post;
import com.trip.planit.community.post.entity.PostComment;
import com.trip.planit.community.post.repository.PostCommentRepository;
import com.trip.planit.community.post.repository.PostRepository;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * "사용자 B 가 사용자 A 의 리소스에 접근" 시나리오.
 * 수정 전(main)에는 모두 성공(200/204)했고, 수정 후에는 403 이어야 하며 A 의 데이터는 바뀌지 않아야 한다.
 * 같은 요청을 리소스 주인 A 가 보내면 성공해야 한다 (과잉 차단 방지).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthorizationIntegrationTest {

    private static final String PASSWORD = "Passw0rd!";

    @Autowired MockMvc mvc;
    @Autowired UserRepository userRepository;
    @Autowired PostRepository postRepository;
    @Autowired PostCommentRepository commentRepository;
    @Autowired NotificationRepository notificationRepository;
    @Autowired SavedPostRepository savedPostRepository;
    @Autowired ChatRoomRepository chatRoomRepository;
    @Autowired ChatParticipantRepository participantRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired com.trip.planit.User.repository.EmailVerificationRepository emailVerificationRepository;
    @Autowired com.trip.planit.recommend.repository.DestinationRecommendationResultRepository recommendationRepository;

    @MockitoBean FirebaseMessaging firebaseMessaging; // 외부 FCM 호출 차단

    User a;
    User b;
    Cookie cookieA;
    Cookie cookieB;

    @BeforeEach
    void setUp() throws Exception {
        recommendationRepository.deleteAll();
        emailVerificationRepository.deleteAll();
        participantRepository.deleteAll();
        chatRoomRepository.deleteAll();
        savedPostRepository.deleteAll();
        notificationRepository.deleteAll();
        commentRepository.deleteAll();
        postRepository.deleteAll();
        userRepository.deleteAll();
        a = userRepository.save(user("a@test.com", "userA"));
        b = userRepository.save(user("b@test.com", "userB"));
        cookieA = login("a@test.com");
        cookieB = login("b@test.com");
    }

    @Test
    @DisplayName("게시글: 남의 글 수정·삭제는 403, 작성자는 가능")
    void post_update_delete() throws Exception {
        Post post = postRepository.save(Post.builder().title("A의 글").content("c").author(a).build());
        String body = "{\"title\":\"HACKED\",\"content\":\"x\"}";

        mvc.perform(put("/community/posts/" + post.getId()).cookie(cookieB).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/community/posts/" + post.getId()).cookie(cookieB)).andExpect(status().isForbidden());
        assertThat(postRepository.findById(post.getId())).get().extracting(Post::getTitle).isEqualTo("A의 글");

        mvc.perform(put("/community/posts/" + post.getId()).cookie(cookieA).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("댓글: 남의 댓글 수정은 500이 아니라 403")
    void comment_update_is_403() throws Exception {
        Post post = postRepository.save(Post.builder().title("t").content("c").author(a).build());
        PostComment comment = commentRepository.save(PostComment.builder().content("A 댓글").post(post).author(a).build());

        mvc.perform(put("/post/comments/" + comment.getId()).cookie(cookieB)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"content\":\"x\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("알림: 남의 알림 조회·읽음 처리 403, 목록은 본인 것만")
    void notifications_scoped_to_owner() throws Exception {
        NotificationEntity n = notificationRepository.save(NotificationEntity.builder()
                .user(a).message("A에게 온 알림").isRead(false).type(NotificationType.REPLY).createdAt(LocalDateTime.now()).build());

        mvc.perform(get("/notifications/unread/" + a.getUserId()).cookie(cookieB)).andExpect(status().isForbidden());
        mvc.perform(patch("/notifications/" + n.getId() + "/read").cookie(cookieB)).andExpect(status().isForbidden());
        mvc.perform(get("/notifications").cookie(cookieB)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));

        mvc.perform(get("/notifications").cookie(cookieA)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        assertThat(notificationRepository.findById(n.getId())).get().extracting(NotificationEntity::isRead).isEqualTo(false);
    }

    @Test
    @DisplayName("FCM 토큰: 남의 userId 로 토큰 변경 403 (알림 가로채기 차단)")
    void fcm_token_hijack() throws Exception {
        mvc.perform(post("/notifications/update-fcm-token").cookie(cookieB).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"userId\":" + a.getUserId() + ",\"fcmToken\":\"ATTACKER_DEVICE\"}"))
                .andExpect(status().isForbidden());
        assertThat(userRepository.findById(a.getUserId())).get().extracting(User::getFcmToken).isEqualTo("token-a@test.com");
    }

    @Test
    @DisplayName("테스트 푸시 발송은 일반 사용자 403")
    void test_send_admin_only() throws Exception {
        mvc.perform(post("/notifications/test-send/reply").cookie(cookieB)
                        .param("userId", String.valueOf(a.getUserId())).param("message", "phishing"))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("북마크: 남의 북마크 조회·삭제 403")
    void bookmark_owner_only() throws Exception {
        SavedPost saved = new SavedPost();
        saved.setUser(a);
        saved = savedPostRepository.save(saved);

        mvc.perform(get("/bookmark").param("username", String.valueOf(a.getUserId())).cookie(cookieB)).andExpect(status().isForbidden());
        mvc.perform(delete("/bookmark/" + saved.getId()).cookie(cookieB)).andExpect(status().isForbidden());
        assertThat(savedPostRepository.existsById(saved.getId())).isTrue();

        mvc.perform(get("/bookmark").cookie(cookieA)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("오픈채팅: 참여하지 않은 방의 메시지 조회 403")
    void openchat_messages_participants_only() throws Exception {
        OpenChatRoom room = OpenChatRoom.builder().roomName("A의 방").creatorId(a.getUserId()).build();
        room.setCreatedAt(LocalDateTime.now());
        room = chatRoomRepository.save(room);
        participantRepository.save(ChatParticipant.builder().chatRoom(room).user(a).nickname("방장").joinedAt(LocalDateTime.now()).build());

        mvc.perform(get("/openchat/rooms/" + room.getId() + "/messages").cookie(cookieB)).andExpect(status().isForbidden());
        mvc.perform(get("/openchat/rooms/" + room.getId() + "/messages").cookie(cookieA)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("추천: A의 추천 결과가 B의 이력에 보이지 않음")
    void recommendation_history_scoped() throws Exception {
        String survey = "{\"budget\":\"~150만\",\"housingType\":\"자유로운 현지 라이프\",\"seasonType\":\"따뜻하고 더운 날씨\",\"safetyLevel\":\"대부분 안전\"}";
        mvc.perform(post("/travel/recommend").cookie(cookieA).contentType(MediaType.APPLICATION_JSON).content(survey))
                .andExpect(status().isOk());

        mvc.perform(get("/travel/recommend/history").cookie(cookieB)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/travel/recommend/history").cookie(cookieA)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    @DisplayName("닉네임으로 사용자 ID 조회는 일반 사용자 403")
    void nickname_lookup_admin_only() throws Exception {
        mvc.perform(get("/notifications/nickname").param("nickname", "userA").cookie(cookieB)).andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("내 오픈채팅방 목록 응답에 다른 참가자의 이메일이 없음")
    void my_rooms_no_email() throws Exception {
        OpenChatRoom room = OpenChatRoom.builder().roomName("방").creatorId(a.getUserId()).build();
        room.setCreatedAt(LocalDateTime.now());
        room = chatRoomRepository.save(room);
        participantRepository.save(ChatParticipant.builder().chatRoom(room).user(a).nickname("방장").joinedAt(LocalDateTime.now()).build());
        participantRepository.save(ChatParticipant.builder().chatRoom(room).user(b).nickname("b").joinedAt(LocalDateTime.now()).build());

        String body = mvc.perform(get("/openchat/rooms/my").cookie(cookieB)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(body).contains("\"nickname\":\"방장\"").doesNotContain("a@test.com").doesNotContain("\"email\"");
    }

    @Test
    @DisplayName("만료된 인증 코드는 500이 아니라 400")
    void expired_code_is_400() throws Exception {
        emailVerificationRepository.save(EmailVerification.builder().user(a).verificationCode(123456).verifiedEmail(false)
                .createTime(LocalDateTime.now().minusMinutes(10)).expirationTime(LocalDateTime.now().minusMinutes(5)).build());
        mvc.perform(post("/public/users/find/email/verify").param("email", "a@test.com").param("verificationCode", "123456"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("없는 가입 대상의 인증 요청은 500이 아니라 400 (@ResponseStatus 존중)")
    void bad_request_exception_is_400() throws Exception {
        mvc.perform(post("/public/users/register/email/verify").param("email", "nobody@test.com").param("verificationCode", "1"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/public/users/find/email/verify").param("email", "nobody@test.com").param("verificationCode", "1"))
                .andExpect(status().isBadRequest());
    }

    private User user(String email, String nickname) {
        return User.builder()
                .email(email).password(passwordEncoder.encode(PASSWORD)).nickname(nickname)
                .role(Role.ROLE_USER).mbti(MBTI.INTJ).gender(Gender.MALE).platform(Platform.APP)
                .language(Language.KOREAN).active(true).fcmToken("token-" + email)
                .build();
    }

    private Cookie login(String email) throws Exception {
        MvcResult res = mvc.perform(post("/public/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk()).andReturn();
        String header = res.getResponse().getHeader("Set-Cookie");
        String token = header.substring(header.indexOf('=') + 1, header.indexOf(';'));
        return new Cookie(CookieRule.ACCESS_TOKEN_NAME.getValue(), token);
    }
}
