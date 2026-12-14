package com.trip.planit.community.post.service;

import com.trip.planit.Notification.model.NotificationType;
import com.trip.planit.Notification.service.NotificationDispatcher;
import com.trip.planit.User.entity.User;
import com.trip.planit.User.repository.UserRepository;
import com.trip.planit.community.post.dto.PostCommentRequestDTO;
import com.trip.planit.community.post.dto.PostCommentResponseDTO;
import com.trip.planit.community.post.entity.Post;
import com.trip.planit.community.post.entity.PostComment;
import com.trip.planit.community.post.repository.PostCommentRepository;
import com.trip.planit.community.post.repository.PostRepository;
import com.trip.planit.User.apiPayload.code.status.ErrorStatus;
import com.trip.planit.User.apiPayload.exception.GeneralException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostCommentService {

    private final NotificationDispatcher notificationDispatcher;
    private final PostCommentRepository commentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    // 댓글 생성
    @Transactional
    public PostCommentResponseDTO createComment(Long userId, Long postId, PostCommentRequestDTO requestDTO) {
        User user = findUserById(userId);
        Post post = postRepository.findByIdWithAuthor(postId)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다."));

        PostComment savedComment = commentRepository.save(PostComment.builder()
                .content(requestDTO.getContent())
                .post(post)
                .author(user)
                .build());

        // 자신의 게시글이 아닐 때만 알림 (비동기, 실패해도 댓글 작성은 성공)
        User postAuthor = post.getAuthor();
        if (postAuthor != null && !Objects.equals(postAuthor.getUserId(), user.getUserId())) {
            notificationDispatcher.dispatch(
                    String.format("%s님이 회원님의 게시글에 댓글을 달았습니다.", user.getNickname()),
                    postAuthor.getUserId(), NotificationType.REPLY);
        }
        return toResponseDTO(savedComment);
    }

    // 특정 게시글의 댓글 리스트 조회
    public List<PostCommentResponseDTO> getCommentsByPostId(Long postId) {
        if (!postRepository.existsById(postId)) {
            throw new IllegalArgumentException("게시글을 찾을 수 없습니다.");
        }
        return commentRepository.findByPostIdWithAuthor(postId).stream()
                .map(this::toResponseDTO)
                .toList();
    }

    // 댓글 수정
    @Transactional
    public PostCommentResponseDTO updateComment(Long userId, Long commentId, PostCommentRequestDTO requestDTO) {
        PostComment comment = findCommentById(commentId);
        User author = comment.getAuthor();
        if (!Objects.equals(author.getUserId(), userId)) {
            throw new GeneralException(ErrorStatus.FORBIDDEN_RESOURCE);
        }
        comment.updateContent(requestDTO.getContent());

        User postAuthor = comment.getPost().getAuthor();
        if (postAuthor != null && !Objects.equals(postAuthor.getUserId(), userId)) {
            notificationDispatcher.dispatch(
                    String.format("%s님이 회원님의 게시글의 댓글을 수정했습니다.", author.getNickname()),
                    postAuthor.getUserId(), NotificationType.REPLY);
        }
        return toResponseDTO(comment);
    }

    // 댓글 삭제
    @Transactional
    public void deleteComment(Long userId, Long commentId) {
        PostComment comment = findCommentById(commentId);
        if (!Objects.equals(comment.getAuthor().getUserId(), userId)) {
            throw new GeneralException(ErrorStatus.FORBIDDEN_RESOURCE);
        }
        commentRepository.delete(comment);
    }

    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("사용자를 찾을 수 없습니다."));
    }

    private PostComment findCommentById(Long commentId) {
        return commentRepository.findByIdWithAuthorAndPost(commentId)
                .orElseThrow(() -> new IllegalArgumentException("댓글을 찾을 수 없습니다."));
    }

    private PostCommentResponseDTO toResponseDTO(PostComment comment) {
        return PostCommentResponseDTO.builder()
                .id(comment.getId())
                .content(comment.getContent())
                .authorId(comment.getAuthor().getUserId())
                .authorName(comment.getAuthor().getNickname())
                .build();
    }
}
