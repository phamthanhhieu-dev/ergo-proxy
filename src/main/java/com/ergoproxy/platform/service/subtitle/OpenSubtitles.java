package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.common.configuration.properties.OpenSubtitlesProperties;
import com.ergoproxy.platform.common.constant.Const;
import com.ergoproxy.platform.common.exception.LogicException;
import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SearchSubtitleRequestDTO;
import com.ergoproxy.platform.model.dto.subtitle.SubtitleDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesDownloadRequestDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesDownloadResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesGetDetailResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesSearchRequestDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesSearchResponseDTO;
import com.ergoproxy.platform.repository.OpenSubtitlesRepository;
import com.ergoproxy.platform.util.DataUtils;
import lombok.RequiredArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class OpenSubtitles implements SubtitleRouter {
    private final OpenSubtitlesProperties openSubtitlesProperties;
    private final OpenSubtitlesRepository openSubtitlesRepository;

    @Override
    public String getSource() {
        return Const.Source.OPEN_SUBTITLES;
    }

    @Override
    public List<SubtitleDTO> search(SearchSubtitleRequestDTO requestDTO) {
        String movieName = requestDTO.getMovieName();
        Integer year = requestDTO.getYear();
        String type = requestDTO.getType();
        OpenSubtitlesGetDetailResponseDTO details = openSubtitlesRepository.getDetails(movieName, year, type);
        Long imdbId = details == null || details.getData() == null ? null :
            details.getData().stream()
                .map(feature -> feature.getAttributes())
                .filter(attributes -> attributes != null && attributes.getImdbId() != null)
                .map(attributes -> attributes.getImdbId())
                .findFirst()
                .orElse(null);

        OpenSubtitlesSearchRequestDTO request = new OpenSubtitlesSearchRequestDTO();
        request.setQuery(imdbId == null ? movieName : null);
        String language = requestDTO.getLanguage();
        request.setLanguages(language);
        Integer seasonNumber = requestDTO.getSeasonNumber();
        request.setSeasonNumber(seasonNumber);
        Integer episodeNumber = requestDTO.getEpisodeNumber();
        request.setEpisodeNumber(episodeNumber);
        request.setYear(year);
        Integer page = requestDTO.getPage();
        request.setPage(page);
        request.setImdbId(imdbId == null ? null : Math.toIntExact(imdbId));

        OpenSubtitlesSearchResponseDTO openSubtitlesSearchResponseDTO = openSubtitlesRepository.getSubtitles(request);

        return openSubtitlesSearchResponseDTO.getData();
    }

    @Override
    public DownloadSubtitleResponseDTO download(Long fileId) {
        OpenSubtitlesDownloadRequestDTO request = new OpenSubtitlesDownloadRequestDTO();
        request.setFileId(fileId);
        OpenSubtitlesDownloadResponseDTO response = openSubtitlesRepository.downloadSubtitle(request);

        DownloadSubtitleResponseDTO downloadResponse = new DownloadSubtitleResponseDTO();
        downloadResponse.setLink(response.getLink());
        downloadResponse.setFileName(response.getFileName());
        downloadResponse.setRequests(response.getRequests());
        downloadResponse.setRemaining(response.getRemaining());
        downloadResponse.setMessage(response.getMessage());
        downloadResponse.setResetTime(response.getResetTime());
        downloadResponse.setResetTimeUtc(response.getResetTimeUtc());
        return downloadResponse;
    }
}
