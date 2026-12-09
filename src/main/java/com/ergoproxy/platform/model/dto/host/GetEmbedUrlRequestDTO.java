package com.ergoproxy.platform.model.dto.host;

import lombok.Data;

@Data
public class GetEmbedUrlRequestDTO {
    private String source;
    private Long anilistId;
    private Integer episode;
    private String movieName;
}
