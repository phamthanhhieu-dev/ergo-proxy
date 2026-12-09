package com.ergoproxy.platform.model.dto.subtitle;

import lombok.Data;

@Data
public class DownloadSubtitleResponseDTO {
    private String link;
    private String fileName;
    private Integer requests;
    private Integer remaining;
    private String message;
    private String resetTime;
    private String resetTimeUtc;
}
