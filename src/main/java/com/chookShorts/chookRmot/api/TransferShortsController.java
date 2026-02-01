package com.chookShorts.chookRmot.api;

import com.chookShorts.chookRmot.domain.dto.DraftResponse;
import com.chookShorts.chookRmot.domain.dto.TransferShortsRequest;
import com.chookShorts.chookRmot.domain.dto.TransferShortsResponse;
import com.chookShorts.chookRmot.domain.service.DraftStore;
import com.chookShorts.chookRmot.domain.service.TransferShortsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Shorts - Transfer", description = "축알못 유튜브 쇼츠 생성 API")
@RestController
@RequestMapping("/api/shorts")
public class TransferShortsController {

    private final TransferShortsService service;
    private final DraftStore draftStore;

    public TransferShortsController(TransferShortsService service, DraftStore draftStore) {
        this.service = service;
        this.draftStore = draftStore;
    }

    // A 옵션: 바로 생성
    @Operation(summary = "A옵션: 이적시장 쇼츠 자동 생성")
    @PostMapping(value = "/transfer", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TransferShortsResponse createTransferShorts(@Valid @RequestBody TransferShortsRequest request) {
        return service.generate(request);
    }

    // B 옵션-1: 초안 생성 + draftId 저장
    @Operation(summary = "B옵션-1: 이적시장 초안 생성(draft)")
    @PostMapping(value = "/transfer/draft", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public DraftResponse createDraft(@Valid @RequestBody TransferShortsRequest request) {
        TransferShortsResponse payload = service.generate(request);
        String draftId = draftStore.save(payload);
        return new DraftResponse(draftId, payload);
    }

    // B 옵션-2: draft 기반 훅/제목만 바꿔 재생성
    @Operation(summary = "B옵션-2: 초안 기반 훅/제목 수정 후 재생성")
    @PostMapping(value = "/transfer/render/{draftId}", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public TransferShortsResponse renderFromDraft(
            @PathVariable String draftId,
            @RequestBody RenderOverride override
    ) {
        TransferShortsResponse draft = draftStore.get(draftId);
        if (draft == null) {
            throw new IllegalArgumentException("draft not found: " + draftId);
        }
        return service.rerender(draft, override.overrideHook(), override.overrideTitle());
    }

    public record RenderOverride(String overrideHook, String overrideTitle) {}

    @GetMapping("/health")
    public String health() {
        return "ok";
    }
}