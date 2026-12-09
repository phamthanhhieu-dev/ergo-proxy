package com.ergoproxy.platform.model.dto.subtitle.opensubtitles;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class OpenSubtitlesDownloadRequestDTO {
    @JsonProperty("file_id")
    private Long fileId;
}
