package com.chookShorts.chookRmot.domain.dto;

public record DraftResponse(
        String draftId,
        TransferShortsResponse payload
) {}
