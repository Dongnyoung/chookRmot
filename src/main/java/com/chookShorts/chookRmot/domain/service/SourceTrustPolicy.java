package com.chookShorts.chookRmot.domain.service;

import java.util.Set;

public class SourceTrustPolicy {

    // MVP: 필요하면 계속 늘리면 됨
    private static final Set<String> TIER_A = Set.of(
            "Official", "Club", "Premier League", "K League", "UEFA", "FIFA"
    );

    private static final Set<String> TIER_B = Set.of(
            "BBC", "BBC Sport", "Sky", "Sky Sports", "The Athletic", "Guardian", "ESPN", "Fabrizio Romano"
    );

    public enum Tier { A, B, C }

    public Tier tierOf(String sourceName) {
        if (sourceName == null) return Tier.C;
        String s = sourceName.trim();
        if (TIER_A.contains(s)) return Tier.A;
        if (TIER_B.contains(s)) return Tier.B;
        return Tier.C;
    }
}