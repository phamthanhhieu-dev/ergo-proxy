package com.ergoproxy.platform.model.dto.video;

import com.ergoproxy.platform.model.dto.PaginationDTO;
import lombok.Data;

import java.util.List;

@Data
public class SearchVideoRequestDTO extends PaginationDTO {
    private String title;
    private List<String> source;
    private List<String> genre;
    private String season;
    private String format;
    private String status;
    private String country;
    private String audio;
    private String rating;
    private Integer year;
    private String sort;
    private List<String> tag;
    private String character;
    private String staff;
    private String studio;
}
