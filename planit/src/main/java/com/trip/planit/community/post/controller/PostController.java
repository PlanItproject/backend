package com.trip.planit.community.post.controller;

import com.trip.planit.global.auth.AuthUser;
import com.trip.planit.global.auth.LoginUser;
import com.trip.planit.community.post.dto.PostDto;
import com.trip.planit.community.post.entity.Post;
import com.trip.planit.community.post.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
@RestController
@RequestMapping("/community/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    // 모든 게시글 조회 (선택: ?page=0&size=20)
    @GetMapping
    public ResponseEntity<List<PostDto>> getAllPosts(@RequestParam(required = false) Integer page,
                                                     @RequestParam(required = false) Integer size) {
        return ResponseEntity.ok(postService.getAllPosts(page, size));
    }

    // 특정 게시글 조회
    @GetMapping("/{id}")
    public ResponseEntity<PostDto> getPostById(@PathVariable Long id) {
        return ResponseEntity.ok(postService.getPostById(id));
    }

    // 팔로우한 유저의 게시글 조회
    // 기존: @AuthenticationPrincipal User → principal 타입(CustomUserDetails) 불일치로 항상 null → 빈 배열 반환
    @GetMapping("/followed")
    public ResponseEntity<List<PostDto>> getFollowedPosts(@LoginUser AuthUser user) {
        return ResponseEntity.ok(postService.getFollowedPosts(user.id()));
    }

    // 게시글 생성 (다중 이미지 업로드)
    @PostMapping
    public ResponseEntity<String> createPost(@ModelAttribute PostDto postDto,
                                             @LoginUser AuthUser user) {
        postService.createPost(postDto, user.id());
        return ResponseEntity.ok("게시글이 성공적으로 작성되었습니다.");
    }

    // 게시글 수정
    @PutMapping("/{id}")
    public ResponseEntity<PostDto> updatePost(@PathVariable Long id, @RequestBody PostDto postDto,
                                              @LoginUser AuthUser user) {
        Post updatedPost = postService.updatePost(id, postDto, user);
        return ResponseEntity.ok(PostDto.fromEntity(updatedPost));
    }

    // 미리보기 (작성 및 수정시 동일 처리)
    @PostMapping("/preview")
    public ResponseEntity<PostDto> previewPost(@RequestBody PostDto postDto) {
        return ResponseEntity.ok(postDto);
    }

    // 게시글 삭제
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(@PathVariable Long id, @LoginUser AuthUser user) {
        postService.deletePost(id, user);
        return ResponseEntity.noContent().build();
    }
}
