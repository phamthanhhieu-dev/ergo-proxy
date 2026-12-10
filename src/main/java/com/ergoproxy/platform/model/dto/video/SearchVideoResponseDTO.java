package com.ergoproxy.platform.model.dto.video;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class SearchVideoResponseDTO {
    public static final String STATUS_SUCCESS = "SUCCESS";
    public static final String STATUS_EMPTY = "EMPTY";
    public static final String STATUS_FAILED = "FAILED";
    public static final String STATUS_TIMEOUT = "TIMEOUT";

    private String source;
    private List<VideoDTO> videos = new ArrayList<>();
    private String status;
}
