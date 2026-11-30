package com.ergoproxy.platform.model.dto.subtitle;

import lombok.Data;

import java.util.List;

@Data
public class FeatureDetailDTO {
    private Long featureId;
    private String featureType;
    private Integer year;
    private String title;
    private List<String> titleAka;
    private String movieName;
    private Long imdbId;
    private Long tmdbId;
}
