package com.trip.planit.community.post.service;

import com.trip.planit.User.entity.User;
import com.trip.planit.global.auth.AuthUser;
import com.trip.planit.User.repository.UserRepository;
import com.trip.planit.community.post.dto.PostDto;
import com.trip.planit.community.post.entity.Image;
import com.trip.planit.community.post.entity.Post;
import com.trip.planit.community.post.repository.PostRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;

    @Value("${app.upload-dir:uploads}")
    private String uploadDir;

    // 모든 게시글 조회 (page/size 를 주면 페이지 단위)
    public List<PostDto> getAllPosts(Integer page, Integer size) {
        List<Post> posts = (page == null || size == null)
                ? postRepository.findAllWithAuthor()
                : postRepository.findPageWithAuthor(PageRequest.of(page, Math.min(size, 100))).getContent();
        return posts.stream().map(PostDto::fromEntity).toList();
    }

    public List<PostDto> getAllPosts() {
        return getAllPosts(null, null);
    }

    // 특정 게시글 조회
    public PostDto getPostById(Long id) {
        Post post = postRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new EntityNotFoundException("해당 게시글을 찾을 수 없습니다."));
        return PostDto.fromEntity(post);
    }

    // 팔로우한 유저들의 게시글
    public List<PostDto> getFollowedPosts(Long userId) {
        return postRepository.findFollowedFeed(userId).stream().map(PostDto::fromEntity).toList();
    }

    // 게시글 작성: 로그인 사용자를 작성자로 저장
    @Transactional
    public PostDto createPost(PostDto postDto, Long authorId) {
        List<String> imageUrls = null;
        if (postDto.getImages() != null && !postDto.getImages().isEmpty()) {
            imageUrls = postDto.getImages().stream()
                    .filter(file -> file != null && !file.isEmpty())
                    .map(this::uploadImageToLocal)
                    .toList();
        }
        Post post = postDto.toEntity(imageUrls);
        if (authorId != null) {
            User author = userRepository.getReferenceById(authorId);
            post.setAuthor(author);
        }
        return PostDto.fromEntity(postRepository.save(post));
    }

    @Transactional
    public Post updatePost(Long id, PostDto postDto, AuthUser user) {
        Post post = postRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new EntityNotFoundException("해당 게시글을 찾을 수 없습니다."));
        user.checkOwner(post.getAuthor() != null ? post.getAuthor().getUserId() : null); // 작성자만 수정 (아니면 403)

        post.setTitle(postDto.getTitle());
        post.setContent(postDto.getContent());
        post.setCategory(postDto.getCategory());
        post.setLocationName(postDto.getLocationName());
        post.setLatitude(postDto.getLatitude());
        post.setLongitude(postDto.getLongitude());

        if (postDto.getImages() != null && !postDto.getImages().isEmpty()) {
            post.getImages().clear();
            postDto.getImages().stream()
                    .filter(file -> file != null && !file.isEmpty())
                    .map(this::uploadImageToLocal)
                    .forEach(url -> post.addImage(Image.builder().imageUrl(url).build()));
        }
        return postRepository.save(post);
    }

    // 게시글 삭제
    @Transactional
    public void deletePost(Long id, AuthUser user) {
        Post post = postRepository.findByIdWithAuthor(id)
                .orElseThrow(() -> new EntityNotFoundException("해당 게시글이 존재하지 않아 삭제할 수 없습니다."));
        user.checkOwner(post.getAuthor() != null ? post.getAuthor().getUserId() : null); // 작성자만 삭제 (아니면 403)
        postRepository.delete(post);
    }

    /**
     * 업로드 디렉터리에 이미지를 저장하고 URL 을 반환.
     * 기존: 상대경로 File 에 transferTo → Tomcat 임시 작업 디렉터리 기준으로 해석되어 FileNotFoundException(500)
     * 변경: 절대경로로 변환 후 저장, 파일명 충돌 방지를 위해 UUID 사용
     */
    private String uploadImageToLocal(MultipartFile file) {
        try {
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            String original = file.getOriginalFilename() == null ? "image" : Paths.get(file.getOriginalFilename()).getFileName().toString();
            Path dest = dir.resolve(UUID.randomUUID() + "_" + original);
            file.transferTo(dest);
            return "/images/" + dest.getFileName();
        } catch (IOException e) {
            throw new RuntimeException("이미지 업로드에 실패하였습니다: " + e.getMessage(), e);
        }
    }

    public PostDto toDto(Post post) {
        return PostDto.fromEntity(post);
    }
}
