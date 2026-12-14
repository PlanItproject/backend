package com.trip.planit.community.mate.controller;

import com.trip.planit.community.mate.dto.MatePostRequestDTO;
import com.trip.planit.community.mate.dto.MatePostResponseDTO;
import com.trip.planit.community.mate.service.MateService;
import com.trip.planit.User.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;


import java.util.List;


@CrossOrigin(origins = "http://localhost:5173", allowCredentials = "true")
@RestController
@RequiredArgsConstructor
@RequestMapping("/mate")
@Validated
public class MateController {

    private final MateService postService;

    // 여행 메이트 게시글 작성 API

    @PostMapping("/create")
    public MatePostResponseDTO createMatePost(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestBody @Valid MatePostRequestDTO dto) {
        return postService.createPost(principal.getUserId(), dto);
    }

    // 특정 여행 메이트 게시글 조회 API

    @GetMapping("/{id}")
    public MatePostResponseDTO getMatePost(@PathVariable Long id) {
        return postService.getPostById(id);
    }

    // 여행 메이트 게시글 전체 조회 API

    @GetMapping("/all")
    public List<MatePostResponseDTO> getAllMatePosts(@RequestParam(required = false) Integer page,
                                                     @RequestParam(required = false) Integer size) {
        return postService.getAllPosts(page, size);
    }

    // 여행 메이트 게시글 수정 API

    @PutMapping("/{id}")
    public MatePostResponseDTO updateMatePost(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long id,
            @RequestBody @Valid MatePostRequestDTO dto) {
        return postService.updatePost(principal.getUserId(), id, dto);
    }

    // 여행 메이트 게시글 삭제 API

    @DeleteMapping("/{id}")
    public void deleteMatePost(
            @AuthenticationPrincipal CustomUserDetails principal,
            @PathVariable Long id) {
        postService.deletePost(principal.getUserId(), id);
    }
}