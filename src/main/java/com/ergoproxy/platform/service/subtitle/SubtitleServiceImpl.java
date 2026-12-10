package com.ergoproxy.platform.service.subtitle;

import com.ergoproxy.platform.common.constant.Language;
import com.ergoproxy.platform.common.exception.LogicException;
import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SearchSubtitleRequestDTO;
import com.ergoproxy.platform.model.dto.subtitle.SubtitleDTO;
import com.ergoproxy.platform.util.DataUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SubtitleServiceImpl implements SubtitleService {

    private final List<SubtitleRouter> contracts;

    private SubtitleRouter getSource(String source) {
        return contracts.stream()
            .filter(contract -> contract.getSource().equals(source))
            .findFirst()
            .orElseThrow(() -> new LogicException("GSS_00002", "subtitle.source.unsupported", source));
    }

    @Override
    public List<SubtitleDTO> search(SearchSubtitleRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new LogicException("SS_00001_1", "request.invalid");
        }
        String language = requestDTO.getLanguage();
        if (!Language.isValid(language)) {
            throw new LogicException("SS_00001", "language.invalid", language);
        }
        String source = requestDTO.getSource();
        if (DataUtils.isNullOrEmpty(source)) {
            throw new LogicException("SS_00002", "source.invalid");
        }
        String movieName = requestDTO.getMovieName();
        if (DataUtils.isNullOrEmpty(movieName)) {
            throw new LogicException("SS_00003", "movie.name.invalid");
        }
        List<SubtitleDTO> response = getSource(source).search(requestDTO);
        return response;
    }

    @Override
    public DownloadSubtitleResponseDTO download(String source, Long fileId) {
        if (fileId == null || fileId <= 0) {
            throw new LogicException("DS_00001", "subtitle.file.id.invalid");
        }
        return getSource(source).download(fileId);
    }
}
