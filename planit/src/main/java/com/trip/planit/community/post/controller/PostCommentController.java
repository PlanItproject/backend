package com.trip.planit.community.post.controller;

import com.trip.planit.community.post.dto.PostCommentRequestDTO;
import com.trip.planit.community.post.dto.PostCommentResponseDTO;
import com.trip.planit.community.post.service.PostCommentService;
import com.trip.planit.User.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;


@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
@RestController
@RequiredArgsConstructor
@RequestMapping("/post/comments")
public class PostCommentController {

    private final PostCommentService commentService;

    // 댓글 생성 API

    @PostMapping("/{postId}")
    public PostCommentResponseDTO createComment(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long postId,
            @RequestBody @Valid PostCommentRequestDTO requestDTO) {
        return commentService.createComment(principal.getUserId(), postId, requestDTO);
    }

    // 특정 게시글의 댓글 리스트 조회 API

    @GetMapping("/{postId}")
    public List<PostCommentResponseDTO> getCommentsByPostId(@PathVariable Long postId) {
        return commentService.getCommentsByPostId(postId);
    }

    // 댓글 수정 API

    @PutMapping("/{commentId}")
    public PostCommentResponseDTO updateComment(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long commentId,
            @RequestBody @Valid PostCommentRequestDTO requestDTO) {
        return commentService.updateComment(principal.getUserId(), commentId, requestDTO);
    }

    // 댓글 삭제 API

    @DeleteMapping("/{commentId}")
    public void deleteComment(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long commentId) {
        commentService.deleteComment(principal.getUserId(), commentId);
    }
}