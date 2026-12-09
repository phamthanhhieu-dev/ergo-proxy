package com.ergoproxy.platform.model.dto.subtitle.opensubtitles;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class OpenSubtitlesDownloadResponseDTO {
    private String link;
    @JsonProperty("file_name")
    private String fileName;
    private Integer requests;
    private Integer remaining;
    private String message;
    @JsonProperty("reset_time")
    private String resetTime;
    @JsonProperty("reset_time_utc")
    private String resetTimeUtc;
}
