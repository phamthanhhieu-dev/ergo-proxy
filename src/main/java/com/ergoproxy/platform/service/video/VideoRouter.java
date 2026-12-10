package com.ergoproxy.platform.service.video;

import com.ergoproxy.platform.model.dto.video.SearchVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.VideoDTO;

import java.util.List;

public interface VideoRouter {
    String getSource();

    List<VideoDTO> search(SearchVideoRequestDTO searchVideoRequestDTO);
}
