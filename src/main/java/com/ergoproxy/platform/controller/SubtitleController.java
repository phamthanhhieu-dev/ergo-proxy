package com.ergoproxy.platform.controller;

import com.ergoproxy.platform.common.constant.Const;
import com.ergoproxy.platform.common.constant.Language;
import com.ergoproxy.platform.model.dto.subtitle.DownloadSubtitleResponseDTO;
import com.ergoproxy.platform.model.dto.subtitle.SearchSubtitleRequestDTO;
import com.ergoproxy.platform.service.subtitle.SubtitleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping(Const.Path.API + Const.Version.V1 + Const.Path.SUBTITLE)
public class SubtitleController {

    private final SubtitleService subtitleService;

    @GetMapping(Const.Path.SEARCH)
    public List<?> search(@ModelAttribute SearchSubtitleRequestDTO requestDTO) throws Exception {
        var response = subtitleService.search(requestDTO);
        return response;
    }

    @PostMapping(Const.Path.DOWNLOAD + "/{source}/{fileId}")
    public ResponseEntity<?> download(@PathVariable String source, @PathVariable Long fileId) {
        var response = subtitleService.download(source, fileId);
        return ResponseEntity.ok(response);
    }
}
