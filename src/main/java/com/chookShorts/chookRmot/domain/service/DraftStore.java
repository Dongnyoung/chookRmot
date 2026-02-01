package com.chookShorts.chookRmot.domain.service;


import com.chookShorts.chookRmot.domain.dto.TransferShortsResponse;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DraftStore {
    private final Map<String, TransferShortsResponse> store = new ConcurrentHashMap<>();

    public String save(TransferShortsResponse payload) {
        String id = UUID.randomUUID().toString();
        store.put(id, payload);
        return id;
    }

    public TransferShortsResponse get(String id) {
        return store.get(id);
    }
}