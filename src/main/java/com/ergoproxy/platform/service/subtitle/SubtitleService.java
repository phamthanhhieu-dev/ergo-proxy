package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SubtitleDTO;

import java.util.List;

public interface SubtitleService {

    List<SubtitleDTO> search(String source, String movieName, String language, Integer seasonNumber, Integer episodeNumber, Integer year, String type, Integer page, Integer size);

    DownloadSubtitleResponseDTO download(String source, Long fileId);

}
