package com.ergoproxy.platform.model.dto.video;

import lombok.Data;

@Data
public class DetailVideoRequestDTO {
    private String uuid;
    private String movieName;
    private Integer year;
    private String type;
}
