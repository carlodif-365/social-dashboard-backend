package com.socialdashboard.dto.request;

import com.socialdashboard.entity.Post;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.util.List;

@Data
public class PostRequest {
    @NotBlank(message = "Il contenuto non può essere vuoto") @Size(max = 2000)
    private String content;
    private Post.PostType   type       = Post.PostType.TEXT;
    private Post.Visibility visibility = Post.Visibility.PUBLIC;
    private List<String>    hashtags;
    private String          originalUrl;
}
