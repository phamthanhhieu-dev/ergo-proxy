package com.ergoproxy.platform.service.video;

import com.ergoproxy.platform.model.dto.video.SearchRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchResponseDTO;
import com.ergoproxy.platform.model.dto.video.VideoDTO;

import java.util.List;

public interface VideoService {

    List<SearchResponseDTO> search(SearchRequestDTO searchRequestDTO);

    VideoDTO detail(String uuid, String movieName, Integer year, String type);
}
