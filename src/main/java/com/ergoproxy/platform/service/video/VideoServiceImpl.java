package com.ergoproxy.platform.service.video;

import com.ergoproxy.platform.common.configuration.properties.CacheProperties;
import com.ergoproxy.platform.common.configuration.properties.ReanimeProperties;
import com.ergoproxy.platform.common.constant.Const;
import com.ergoproxy.platform.common.exception.LogicException;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesAttributeDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesFeatureDTO;
import com.ergoproxy.platform.model.dto.subtitle.opensubtitles.OpenSubtitlesGetDetailResponseDTO;
import com.ergoproxy.platform.model.dto.video.SearchRequestDTO;
import com.ergoproxy.platform.model.dto.video.SearchResponseDTO;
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
    public List<SearchResponseDTO> search(SearchRequestDTO searchRequestDTO) {
        if (searchRequestDTO == null) {
            throw new LogicException("SV_00001", "request.video.search");
        }
        List<String> sources = searchRequestDTO.getSource();
        if (DataUtils.isNullOrEmpty(sources)) {
            throw new LogicException("SV_00001_2", "invalid.source");
        }
        List<SearchResponseDTO> responses = new ArrayList<>();
        if (sources.size() != 1) {
            SearchResponseDTO response = searchWithSource(searchRequestDTO);
            responses.add(response);
        } else {
            responses = searchWithBatchSource(searchRequestDTO);
        }
        return responses;
    }

    private List<SearchResponseDTO> searchWithBatchSource(SearchRequestDTO searchRequestDTO) {
        List<String> sources = searchRequestDTO.getSource().stream().distinct().toList();
        long timeoutMillis = reanimeProperties.getConnectTimeout().plus(reanimeProperties.getReadTimeout()).plusSeconds(2).toMillis();
        List<CompletableFuture<SearchResponseDTO>> searches = new ArrayList<>();

        for (String source : sources) {
            VideoRouter router;
            try {
                router = getSource(source);
            } catch (LogicException exception) {
                log.warn("Unsupported video search source {}", source, exception);
                SearchResponseDTO response = new SearchResponseDTO();
                response.setSource(source);
                response.setVideos(List.of());
                response.setStatus(SearchResponseDTO.STATUS_FAILED);
                searches.add(CompletableFuture.completedFuture(response));
                continue;
            }

            SearchRequestDTO sourceRequest = new SearchRequestDTO();
            sourceRequest.setSource(List.of(source));
            sourceRequest.setTitle(searchRequestDTO.getTitle());
            sourceRequest.setGenre(searchRequestDTO.getGenre());
            sourceRequest.setSeason(searchRequestDTO.getSeason());
            sourceRequest.setFormat(searchRequestDTO.getFormat());
            sourceRequest.setStatus(searchRequestDTO.getStatus());
            sourceRequest.setCountry(searchRequestDTO.getCountry());
            sourceRequest.setAudio(searchRequestDTO.getAudio());
            sourceRequest.setRating(searchRequestDTO.getRating());
            sourceRequest.setYear(searchRequestDTO.getYear());
            sourceRequest.setSort(searchRequestDTO.getSort());
            sourceRequest.setTag(searchRequestDTO.getTag());
            sourceRequest.setCharacter(searchRequestDTO.getCharacter());
            sourceRequest.setStaff(searchRequestDTO.getStaff());
            sourceRequest.setStudio(searchRequestDTO.getStudio());
            sourceRequest.setPage(searchRequestDTO.getPage());
            sourceRequest.setSize(searchRequestDTO.getSize());
            try {
                CompletableFuture<SearchResponseDTO> search = CompletableFuture
                    .supplyAsync(() -> searchWithSource(router, source, sourceRequest), executor)
                    .orTimeout(timeoutMillis, TimeUnit.MILLISECONDS)
                    .exceptionally(exception -> {
                        if (isTimeout(exception)) {
                            log.warn("Video search timed out for source {} [SV_00002] after {} ms", source, timeoutMillis, exception);
                            SearchResponseDTO response = new SearchResponseDTO();
                            response.setSource(source);
                            response.setVideos(List.of());
                            response.setStatus(SearchResponseDTO.STATUS_TIMEOUT);
                            return response;
                        }
                        log.warn("Video search failed for source {} [SV_00003]", source, exception);
                        SearchResponseDTO response = new SearchResponseDTO();
                        response.setSource(source);
                        response.setVideos(List.of());
                        response.setStatus(SearchResponseDTO.STATUS_FAILED);
                        return response;
                    });
                searches.add(search);
            } catch (RejectedExecutionException exception) {
                log.warn("Video search could not be queued for source {} [SV_00004]", source, exception);
                SearchResponseDTO response = new SearchResponseDTO();
                response.setSource(source);
                response.setVideos(List.of());
                response.setStatus(SearchResponseDTO.STATUS_FAILED);
                searches.add(CompletableFuture.completedFuture(response));
            }
        }

        return searches.stream().map(CompletableFuture::join).toList();
    }

    private SearchResponseDTO searchWithSource(SearchRequestDTO searchRequestDTO) {
        List<String> sources = searchRequestDTO.getSource();
        if (DataUtils.isNullOrEmpty(sources)) {
            throw new LogicException("SWSS_00001", "invalid.source");
        }
        if (sources.size() != 1) {
            throw new LogicException("SWSS_00002", "invalid.source");
        }
        String source = sources.getFirst();
        return searchWithSource(getSource(source), source, searchRequestDTO);
    }

    private SearchResponseDTO searchWithSource(VideoRouter router, String source, SearchRequestDTO request) {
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
            SearchResponseDTO response = new SearchResponseDTO();
            response.setSource(source);
            response.setVideos(videos);
            response.setStatus(DataUtils.isNullOrEmpty(videos) ? SearchResponseDTO.STATUS_EMPTY : SearchResponseDTO.STATUS_SUCCESS);
            return response;
        } catch (Exception exception) {
            if (isTimeout(exception)) {
                log.warn("Video source request timed out for {} [SV_00005]", source, exception);
                SearchResponseDTO response = new SearchResponseDTO();
                response.setSource(source);
                response.setVideos(List.of());
                response.setStatus(SearchResponseDTO.STATUS_TIMEOUT);
                return response;
            }
            log.warn("Video source request failed for {} [SV_00006]", source, exception);
            SearchResponseDTO response = new SearchResponseDTO();
            response.setSource(source);
            response.setVideos(List.of());
            response.setStatus(SearchResponseDTO.STATUS_FAILED);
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
    public VideoDTO detail(String uuid, String movieName, Integer year, String type) {
        VideoDTO video;
        if (DataUtils.isNullOrEmpty(uuid)) {
            throw new LogicException("GBUV_000001", "uuid.invalid");
        }
        if (DataUtils.isNullOrEmpty(movieName)) {
            throw new LogicException("GBUV_000002", "movie.name.invalid");
        }
        video = cacheService.hashGet(Const.Source.REDIS, Const.CacheKey.VIDEO_DATA, Const.CacheField.VIDEO + uuid, VideoDTO.class);
        if (video == null) {
            SearchRequestDTO searchRequestDTO = new SearchRequestDTO();
            searchRequestDTO.setSource(List.of(Const.Source.REANIME));
            searchRequestDTO.setTitle(movieName);
            searchRequestDTO.setPage(1);
            searchRequestDTO.setSize(20);
            search(searchRequestDTO);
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
