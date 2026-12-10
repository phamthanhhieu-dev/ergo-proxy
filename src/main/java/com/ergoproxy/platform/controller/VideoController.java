package com.ergoproxy.platform.controller;

import com.ergoproxy.platform.common.constant.Const;
import com.ergoproxy.platform.model.dto.video.DetailVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchVideoRequestDTO;
import com.ergoproxy.platform.service.video.VideoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(Const.Path.API + Const.Version.V1 + Const.Path.VIDEO)
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;

    @GetMapping(Const.Path.SEARCH)
    public ResponseEntity<?> search(@ModelAttribute SearchVideoRequestDTO requestDTO) throws Exception {
        var response = videoService.search(requestDTO);
        return ResponseEntity.ok(response);
    }

    @GetMapping(Const.Path.DETAIL)
    public ResponseEntity<?> detail(@ModelAttribute DetailVideoRequestDTO requestDTO) {
        var response = videoService.detail(requestDTO);
        return ResponseEntity.ok(response);
    }
}
