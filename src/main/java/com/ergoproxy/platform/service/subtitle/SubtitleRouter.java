package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SubtitleDTO;

import java.util.List;

public interface SubtitleRouter {
    String getSource();

    List<SubtitleDTO> search(String movieName, String language, Integer seasonNumber, Integer episodeNumber, Integer year, String type, Integer page, Integer size);

    DownloadSubtitleResponseDTO download(Long fileId);
}
