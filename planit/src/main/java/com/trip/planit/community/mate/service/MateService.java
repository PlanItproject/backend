package com.trip.planit.community.mate.service;

import com.trip.planit.community.mate.dto.MatePostRequestDTO;
import com.trip.planit.community.mate.dto.MatePostResponseDTO;
import com.trip.planit.community.mate.entity.MatePost;
import com.trip.planit.community.mate.repository.MateRepository;
import com.trip.planit.User.entity.User;
import com.trip.planit.User.repository.UserRepository;
import com.trip.planit.User.apiPayload.code.status.ErrorStatus;
import com.trip.planit.User.apiPayload.exception.GeneralException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;
import java.util.Objects;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MateService {

    private final MateRepository postRepository;
    private final UserRepository userRepository;

    // 게시글 생성
    @Transactional
    public MatePostResponseDTO createPost(Long userId, MatePostRequestDTO dto) {
        User author = findUserById(userId);

        MatePost post = MatePost.builder()
                .title(dto.getTitle())
                .content(dto.getContent())
                .purpose(dto.getPurpose())
                .locationName(dto.getLocationName())
                .latitude(dto.getLatitude())
                .longitude(dto.getLongitude())
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .author(author)
                .build();

        MatePost savedPost = postRepository.save(post);

        return toResponseDTO(savedPost);
    }

    // 특정 게시글 조회
    public MatePostResponseDTO getPostById(Long id) {
        MatePost post = postRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new IllegalArgumentException("해당 ID의 게시글이 존재하지 않습니다."));
        return toResponseDTO(post);
    }

    // 전체 게시글 조회
    public List<MatePostResponseDTO> getAllPosts(Integer page, Integer size) {
        List<MatePost> posts = (page == null || size == null)
                ? postRepository.findAllWithAuthor()
                : postRepository.findPageWithAuthor(PageRequest.of(page, Math.min(size, 100))).getContent();
        return posts.stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    // 게시글 수정
    @Transactional
    public MatePostResponseDTO updatePost(Long userId, Long postId, MatePostRequestDTO dto) {

        MatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("해당 게시글이 존재하지 않습니다."));

        // 수정 권한 확인 (작성자만 수정 가능)
        if (post.getAuthor() == null || !Objects.equals(post.getAuthor().getUserId(), userId)) {
            throw new GeneralException(ErrorStatus.FORBIDDEN_RESOURCE);
        }

        // 게시글 내용 수정
        post.setTitle(dto.getTitle());
        post.setContent(dto.getContent());
        post.setPurpose(dto.getPurpose());
        post.setLocationName(dto.getLocationName());
        post.setLatitude(dto.getLatitude());
        post.setLongitude(dto.getLongitude());
        post.setStartDate(dto.getStartDate());
        post.setEndDate(dto.getEndDate());

        MatePost updatedPost = postRepository.save(post);

        return toResponseDTO(updatedPost);
    }

    //게시글 삭제
    @Transactional
    public void deletePost(Long userId, Long postId) {

        MatePost post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("해당 게시글이 존재하지 않습니다."));

        // 삭제 권한 확인 (작성자만 삭제 가능)
        if (post.getAuthor() == null || !Objects.equals(post.getAuthor().getUserId(), userId)) {
            throw new GeneralException(ErrorStatus.FORBIDDEN_RESOURCE);
        }

        postRepository.delete(post);
    }

    //사용자 조회
    private User findUserById(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("유저를 찾을 수 없습니다."));
    }

    // 게시글 Entity -> ResponseDTO 변환
     
    private MatePostResponseDTO toResponseDTO(MatePost post) {
        return MatePostResponseDTO.builder()
                .id(post.getId())
                .title(post.getTitle())
                .content(post.getContent())
                .purpose(post.getPurpose() != null ? post.getPurpose().name() : null)
                .locationName(post.getLocationName())
                .latitude(post.getLatitude())
                .longitude(post.getLongitude())
                .startDate(post.getStartDate())
                .endDate(post.getEndDate())
                .authorUserId(post.getAuthor() != null ? post.getAuthor().getUserId() : null)
                .build();
    }
}