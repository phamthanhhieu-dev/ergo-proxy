package com.ergoproxy.platform.service.video;

import com.ergoproxy.platform.common.configuration.properties.ReanimeProperties;
import com.ergoproxy.platform.common.constant.Const;
import com.ergoproxy.platform.common.exception.LogicException;
import com.ergoproxy.platform.mapping.VideoMapper;
import com.ergoproxy.platform.model.dto.video.SearchVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.VideoDTO;
import com.ergoproxy.platform.model.dto.video.reanime.ReanimeSearchRequestDTO;
import com.ergoproxy.platform.model.dto.video.reanime.ReanimeSearchResponseDTO;
import com.ergoproxy.platform.repository.ReanimeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReAnime implements VideoRouter {

    private final ReanimeProperties reanimeProperties;
    private final ReanimeRepository reanimeRepository;
    private final VideoMapper videoMapper;

    @Override
    public String getSource() {
        return Const.Source.REANIME;
    }

    @Override
    public List<VideoDTO> search(SearchVideoRequestDTO searchVideoRequestDTO) {
        if (searchVideoRequestDTO == null) {
            throw new LogicException("VQRA_00001", "search.query.invalid");
        }
        ReanimeSearchRequestDTO reanimeSearchRequestDTO = videoMapper.searchRequestToReanimeSearchRequest(searchVideoRequestDTO);
        ReanimeSearchResponseDTO reanimeSearchResponseDTO = reanimeRepository.search(reanimeSearchRequestDTO);
        List<VideoDTO> listVideoDTO = videoMapper.reanimeToVideoList(reanimeSearchResponseDTO.getResults());
        listVideoDTO.forEach(videoDTO -> videoDTO.setSource(getSource()));
        return listVideoDTO;
    }
}
