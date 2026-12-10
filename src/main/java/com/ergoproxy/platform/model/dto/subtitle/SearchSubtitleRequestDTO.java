package com.ergoproxy.platform.model.dto.subtitle;

import com.ergoproxy.platform.common.constant.Language;
import com.ergoproxy.platform.model.dto.PaginationDTO;
import lombok.Data;

@Data
public class SearchSubtitleRequestDTO extends PaginationDTO {
    private String source;
    private String movieName;
    private String language = Language.VIETNAM;
    private Integer seasonNumber;
    private Integer episodeNumber;
    private Integer year;
    private String type;
}
