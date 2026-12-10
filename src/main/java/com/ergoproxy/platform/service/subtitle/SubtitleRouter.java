package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SearchSubtitleRequestDTO;
import com.ergoproxy.platform.model.dto.subtitle.SubtitleDTO;

import java.util.List;

public interface SubtitleRouter {
    String getSource();

    List<SubtitleDTO> search(SearchSubtitleRequestDTO requestDTO);

    DownloadSubtitleResponseDTO download(Long fileId);
}
