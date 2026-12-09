package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;

import java.util.List;

public interface SubtitleService {

    List<?> search(String source, String movieName, String language, Integer seasonNumber, Integer episodeNumber, Integer year, String type, Integer page, Integer size);

    DownloadSubtitleResponseDTO download(String source, Long fileId);

}
