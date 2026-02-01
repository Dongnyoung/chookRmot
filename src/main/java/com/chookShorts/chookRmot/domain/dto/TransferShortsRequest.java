package com.chookShorts.chookRmot.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record TransferShortsRequest(
        @NotNull @NotEmpty @Valid List<NewsItem> items,
        String preferredLeague,   // optional

        // B옵션: 내가 수정할 수 있는 훅/제목
        String overrideHook,
        String overrideTitle,

        // optional: "AUTO" / "DRAFT"
        String mode
) {}
