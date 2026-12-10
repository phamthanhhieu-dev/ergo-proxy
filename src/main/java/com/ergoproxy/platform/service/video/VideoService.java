package com.ergoproxy.platform.service.video;

import com.ergoproxy.platform.model.dto.video.DetailVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchVideoResponseDTO;
import com.ergoproxy.platform.model.dto.video.VideoDTO;

import java.util.List;

public interface VideoService {

    List<SearchVideoResponseDTO> search(SearchVideoRequestDTO searchVideoRequestDTO);

    VideoDTO detail(DetailVideoRequestDTO requestDTO);
}
