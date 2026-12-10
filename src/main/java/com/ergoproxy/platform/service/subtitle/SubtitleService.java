package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SearchSubtitleRequestDTO;
import com.ergoproxy.platform.model.dto.subtitle.SubtitleDTO;

import java.util.List;

public interface SubtitleService {

    List<SubtitleDTO> search(SearchSubtitleRequestDTO requestDTO);

    DownloadSubtitleResponseDTO download(String source, Long fileId);

}
