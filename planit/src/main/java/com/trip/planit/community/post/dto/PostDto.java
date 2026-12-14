package com.trip.planit.community.post.dto;

import com.trip.planit.community.post.entity.Image;
import com.trip.planit.community.post.entity.Post;
import com.trip.planit.community.post.entity.PostCategory;
import lombok.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@NoArgsConstructor // 기본 생성자 (추가)
@AllArgsConstructor // 모든 파라미터를 포함한 생성자 (Optional)
@Builder
@Getter
@Setter
public class PostDto {
    private Long id; // 게시글 ID
    private String title; // 제목
    private String content; // 본문
    private PostCategory category; // 카테고리
    private String locationName; // 장소 이름
    private Double latitude; // 위도
    private Double longitude; // 경도
    private List<MultipartFile> images; // 다중 이미지 데이터
    private List<String> imageUrls;
    private LocalDateTime createdAt; // 작성 시간 추가
    private String author; // 사용자의 닉네임 저장

    public Post toEntity(List<String> imageUrls) {
        Post post = Post.builder()
                .title(this.title)
                .content(this.content)
                .category(this.category)
                .locationName(this.locationName)
                .latitude(this.latitude)
                .longitude(this.longitude)
                .build();

        if (imageUrls != null) {
            for (String imageUrl : imageUrls) {
                post.addImage(Image.builder().imageUrl(imageUrl).build());
            }
        }
        return post;
    }

    // Entity -> DTO 변환 (작성자 닉네임/작성시간 포함)
    public static PostDto fromEntity(Post post) {
        PostDto dto = new PostDto();
        dto.setId(post.getId());
        dto.setTitle(post.getTitle());
        dto.setContent(post.getContent());
        dto.setCategory(post.getCategory());
        dto.setLocationName(post.getLocationName());
        dto.setLatitude(post.getLatitude());
        dto.setLongitude(post.getLongitude());
        dto.setCreatedAt(post.getCreatedAt());
        dto.setAuthor(post.getAuthor() != null ? post.getAuthor().getNickname() : null);
        dto.setImageUrls(post.getImages().stream().map(Image::getImageUrl).toList());
        return dto;
    }
}
