package com.chookShorts.chookRmot.domain.dto;

import jakarta.validation.constraints.NotBlank;

public record NewsItem(
        @NotBlank String title,
        @NotBlank String sourceName,
        @NotBlank String url,
        String publishedAtIso,  // optional
        String summary          // optional (본문 요약/리드)
) {}
