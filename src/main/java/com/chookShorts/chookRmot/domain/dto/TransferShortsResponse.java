package com.chookShorts.chookRmot.domain.dto;

import java.util.List;

public record TransferShortsResponse(
        int videoSeconds,
        String title,
        String hook,
        List<Beat> beats,
        String script,
        String srt
) {
    public record Beat(
            String badge,      // DONE / CLOSE / RUMOUR
            String line1,
            String line2,
            String sourceName,
            String sourceUrl
    ) {}
}