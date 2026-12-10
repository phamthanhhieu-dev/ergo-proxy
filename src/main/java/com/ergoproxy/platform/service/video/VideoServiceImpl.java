package com.ergoproxy.platform.service.video;

import com.ergoproxy.platform.common.configuration.properties.CacheProperties;
import com.ergoproxy.platform.common.configuration.properties.ReanimeProperties;
import com.ergoproxy.platform.common.constant.Const;
import com.ergoproxy.platform.common.exception.LogicException;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesAttributeDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesFeatureDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesGetDetailResponseDTO;
import com.ergoproxy.platform.model.dto.video.DetailVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchVideoRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchVideoResponseDTO;
import com.ergoproxy.platform.model.dto.video.VideoDTO;
import com.ergoproxy.platform.repository.OpenSubtitlesRepository;
import com.ergoproxy.platform.service.cache.CacheService;
import com.ergoproxy.platform.util.DataUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class VideoServiceImpl implements VideoService {
    private final List<VideoRouter> contracts;
    private final CacheProperties cacheProperties;
    private final CacheService cacheService;
    private final ObjectMapper objectMapper;
    private final OpenSubtitlesRepository openSubtitlesRepository;
    private final ReanimeProperties reanimeProperties;

    @Qualifier("applicationExecutor")
    private final ExecutorService executor;

    private VideoRouter getSource(String source) {
        return contracts.stream()
            .filter(contract -> contract.getSource().equals(source))
            .findFirst()
            .orElseThrow(() -> new LogicException("GSV_00002", "video.source.unsupported", source));
    }

    @Override
    public List<SearchVideoResponseDTO> search(SearchVideoRequestDTO searchVideoRequestDTO) {
        if (searchVideoRequestDTO == null) {
            throw new LogicException("SV_00001", "request.video.search");
        }
        List<String> sources = searchVideoRequestDTO.getSource();
        if (DataUtils.isNullOrEmpty(sources)) {
            throw new LogicException("SV_00001_2", "invalid.source");
        }
        List<SearchVideoResponseDTO> responses = new ArrayList<>();
        if (sources.size() == 1) {
            SearchVideoResponseDTO response = searchWithSource(searchVideoRequestDTO);
            responses.add(response);
        } else {
            responses = searchWithBatchSource(searchVideoRequestDTO);
        }
        return responses;
    }

    private List<SearchVideoResponseDTO> searchWithBatchSource(SearchVideoRequestDTO searchVideoRequestDTO) {
        List<String> sources = searchVideoRequestDTO.getSource().stream().distinct().toList();
        long timeoutMillis = reanimeProperties.getConnectTimeout().plus(reanimeProperties.getReadTimeout()).plusSeconds(2).toMillis();
        List<CompletableFuture<SearchVideoResponseDTO>> searches = new ArrayList<>();

        for (String source : sources) {
            VideoRouter router;
            try {
                router = getSource(source);
            } catch (LogicException exception) {
                log.warn("Unsupported video search source {}", source, exception);
                SearchVideoResponseDTO response = new SearchVideoResponseDTO();
                response.setSource(source);
                response.setVideos(List.of());
                response.setStatus(SearchVideoResponseDTO.STATUS_FAILED);
                searches.add(CompletableFuture.completedFuture(response));
                continue;
            }

            SearchVideoRequestDTO sourceRequest = new SearchVideoRequestDTO();
            sourceRequest.setSource(List.of(source));
            sourceRequest.setTitle(searchVideoRequestDTO.getTitle());
            sourceRequest.setGenre(searchVideoRequestDTO.getGenre());
            sourceRequest.setSeason(searchVideoRequestDTO.getSeason());
            sourceRequest.setFormat(searchVideoRequestDTO.getFormat());
            sourceRequest.setStatus(searchVideoRequestDTO.getStatus());
            sourceRequest.setCountry(searchVideoRequestDTO.getCountry());
            sourceRequest.setAudio(searchVideoRequestDTO.getAudio());
            sourceRequest.setRating(searchVideoRequestDTO.getRating());
            sourceRequest.setYear(searchVideoRequestDTO.getYear());
            sourceRequest.setSort(searchVideoRequestDTO.getSort());
            sourceRequest.setTag(searchVideoRequestDTO.getTag());
            sourceRequest.setCharacter(searchVideoRequestDTO.getCharacter());
            sourceRequest.setStaff(searchVideoRequestDTO.getStaff());
            sourceRequest.setStudio(searchVideoRequestDTO.getStudio());
            sourceRequest.setPage(searchVideoRequestDTO.getPage());
            sourceRequest.setSize(searchVideoRequestDTO.getSize());
            try {
                CompletableFuture<SearchVideoResponseDTO> search = CompletableFuture
                    .supplyAsync(() -> searchWithSource(router, source, sourceRequest), executor)
                    .orTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
                    .exceptionally(exception -> {
                        if (isTimeout(exception)) {
                            log.warn("Video search timed out for source {} [SV_00002] after {} ms", source, timeoutMillis, exception);
                            SearchVideoResponseDTO response = new SearchVideoResponseDTO();
                            response.setSource(source);
                            response.setVideos(List.of());
                            response.setStatus(SearchVideoResponseDTO.STATUS_TIMEOUT);
                            return response;
                        }
                        log.warn("Video search failed for source {} [SV_00003]", source, exception);
                        SearchVideoResponseDTO response = new SearchVideoResponseDTO();
                        response.setSource(source);
                        response.setVideos(List.of());
                        response.setStatus(SearchVideoResponseDTO.STATUS_FAILED);
                        return response;
                    });
                searches.add(search);
            } catch (RejectedExecutionException exception) {
                log.warn("Video search could not be queued for source {} [SV_00004]", source, exception);
                SearchVideoResponseDTO response = new SearchVideoResponseDTO();
                response.setSource(source);
                response.setVideos(List.of());
                response.setStatus(SearchVideoResponseDTO.STATUS_FAILED);
                searches.add(CompletableFuture.completedFuture(response));
            }
        }

        return searches.stream().map(CompletableFuture::join).toList();
    }

    private SearchVideoResponseDTO searchWithSource(SearchVideoRequestDTO searchVideoRequestDTO) {
        List<String> sources = searchVideoRequestDTO.getSource();
        if (DataUtils.isNullOrEmpty(sources)) {
            throw new LogicException("SWSS_00001", "invalid.source");
        }
        if (sources.size() != 1) {
            throw new LogicException("SWSS_00002", "invalid.source");
        }
        String source = sources.getFirst();
        return searchWithSource(getSource(source), source, searchVideoRequestDTO);
    }

    private SearchVideoResponseDTO searchWithSource(VideoRouter router, String source, SearchVideoRequestDTO request) {
        try {
            String requestStr = objectMapper.writeValueAsString(request);
            String cacheIdentity = source + Const.Formatter.SPLIT_STR_COLON + requestStr;
            String searchKey = Const.CacheField.SEARCH + UUID.nameUUIDFromBytes(cacheIdentity.getBytes(StandardCharsets.UTF_8));
            List<String> uuids = cacheService.hashGet(Const.Source.REDIS, Const.CacheKey.SEARCH_UUIDS, searchKey, List.class);
            List<VideoDTO> videos = new ArrayList<>();
            if (!DataUtils.isNullOrEmpty(uuids)) {
                for (String uuid : uuids) {
                    VideoDTO videoDTO = cacheService.hashGet(Const.Source.REDIS, Const.CacheKey.VIDEO_DATA, Const.CacheField.VIDEO + uuid, VideoDTO.class);
                    if (videoDTO != null) videos.add(videoDTO);
                }
            } else {
                List<VideoDTO> sourceVideos = router.search(request);
                if (sourceVideos == null) sourceVideos = List.of();
                List<String> videoUUIDs = new ArrayList<>();
                for (VideoDTO videoDTO : sourceVideos) {
                    videoDTO.setSource(source);
                    String title = videoDTO.getTitle() == null || videoDTO.getTitle().getRomaji() == null ? Const.Common.EMPTY : videoDTO.getTitle().getRomaji().trim().toLowerCase();
                    String videoIdentity = source + Const.Formatter.SPLIT_STR_COLON + title;
                    String videoUUID = UUID.nameUUIDFromBytes(videoIdentity.getBytes(StandardCharsets.UTF_8)).toString();
                    videoDTO.setUUID(videoUUID);
                    videoUUIDs.add(videoUUID);
                    VideoDTO cachedVideo = cacheService.hashGet(Const.Source.REDIS, Const.CacheKey.VIDEO_DATA, Const.CacheField.VIDEO + videoUUID, VideoDTO.class);
                    if (cachedVideo == null) {
                        cacheService.hashSet(Const.Source.REDIS, Const.CacheKey.VIDEO_DATA, Const.CacheField.VIDEO + videoUUID, videoDTO, cacheProperties.getVideoCacheTtl());
                    }
                    videos.add(videoDTO);
                }
                cacheService.hashSet(Const.Source.REDIS, Const.CacheKey.SEARCH_UUIDS, searchKey, videoUUIDs, cacheProperties.getVideoCacheTtl());
            }
            SearchVideoResponseDTO response = new SearchVideoResponseDTO();
            response.setSource(source);
            response.setVideos(videos);
            response.setStatus(DataUtils.isNullOrEmpty(videos) ? SearchVideoResponseDTO.STATUS_EMPTY : SearchVideoResponseDTO.STATUS_SUCCESS);
            return response;
        } catch (Exception exception) {
            if (isTimeout(exception)) {
                log.warn("Video source request timed out for {} [SV_00005]", source, exception);
                SearchVideoResponseDTO response = new SearchVideoResponseDTO();
                response.setSource(source);
                response.setVideos(List.of());
                response.setStatus(SearchVideoResponseDTO.STATUS_TIMEOUT);
                return response;
            }
            log.warn("Video source request failed for {} [SV_00006]", source, exception);
            SearchVideoResponseDTO response = new SearchVideoResponseDTO();
            response.setSource(source);
            response.setVideos(List.of());
            response.setStatus(SearchVideoResponseDTO.STATUS_FAILED);
            return response;
        }
    }

    private boolean isTimeout(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof TimeoutException || current.getClass().getSimpleName().toLowerCase().contains(Const.Common.TIMEOUT)) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    @Override
    public VideoDTO detail(DetailVideoRequestDTO requestDTO) {
        if (requestDTO == null) {
            throw new LogicException("GBUV_000001_1", "request.invalid");
        }
        String uuid = requestDTO.getUuid();
        if (DataUtils.isNullOrEmpty(uuid)) {
            throw new LogicException("GBUV_000001", "uuid.invalid");
        }
        String movieName = requestDTO.getMovieName();
        if (DataUtils.isNullOrEmpty(movieName)) {
            throw new LogicException("GBUV_000002", "movie.name.invalid");
        }
        String type = requestDTO.getType();
        Integer year = requestDTO.getYear();
        VideoDTO video = cacheService.hashGet(Const.Source.REDIS, Const.CacheKey.VIDEO_DATA, Const.CacheField.VIDEO + uuid, VideoDTO.class);
        if (video == null) {
            SearchVideoRequestDTO searchVideoRequestDTO = new SearchVideoRequestDTO();
            searchVideoRequestDTO.setSource(List.of(Const.Source.REANIME));
            searchVideoRequestDTO.setTitle(movieName);
            searchVideoRequestDTO.setPage(1);
            searchVideoRequestDTO.setSize(20);
            search(searchVideoRequestDTO);
            List<VideoDTO> videos = cacheService.hashValues(Const.Source.REDIS, Const.CacheKey.VIDEO_DATA, VideoDTO.class);
            if (DataUtils.isNullOrEmpty(videos)) {
                throw new LogicException("GBUV_000003", "video.with.movie.name.is.null.or.empty", movieName);
            }
            video = videos.stream().filter(videoDTO -> videoDTO.getTitle().getEnglish().equals(movieName)
                    || videoDTO.getTitle().getRomaji().equals(movieName)
                    || videoDTO.getTitle().getNativeTitle().equals(movieName))
                .findFirst().orElse(null);
            if (video == null) {
                throw new LogicException("GBUV_000004", "video.with.movie.name.is.null.or.empty", movieName);
            }
        }
        if (!Const.VideoType.LST_VIDEO_TYPE.contains(type)) {
            throw new LogicException("GBUV_00005", "video.type.invalid", type);
        }
        OpenSubtitlesGetDetailResponseDTO openSubtitlesGetDetailResponseDTO = openSubtitlesRepository.getDetails(movieName, year, Const.VideoType.TVSHOW);
        if (openSubtitlesGetDetailResponseDTO != null && !DataUtils.isNullOrEmpty(openSubtitlesGetDetailResponseDTO.getData())) {
            for (OpenSubtitlesFeatureDTO feature : openSubtitlesGetDetailResponseDTO.getData()) {
                if (feature.getAttributes() == null) continue;
                OpenSubtitlesAttributeDTO attributes = feature.getAttributes();
                boolean isMatched = movieName.equalsIgnoreCase(attributes.getTitle());
                if (!isMatched && attributes.getTitleAka() != null) {
                    for (String title : attributes.getTitleAka()) {
                        if (movieName.equalsIgnoreCase(title)) {
                            isMatched = true;
                            break;
                        }
                    }
                }
                if (!isMatched) continue;
                if (year != null && !year.equals(attributes.getYear())) continue;
                video.setImdbId(attributes.getImdbId());
                break;
            }
        }
        return video;
    }
}
