package com.xiaoyi.aimodel.service;

import jakarta.inject.Singleton;

import java.util.concurrent.atomic.AtomicReference;

@Singleton
public class AiConfigRegistry {
    private final AtomicReference<AiConfigSnapshot> ref = new AtomicReference<>(AiConfigSnapshot.empty());

    public AiConfigSnapshot getSnapshot() {
        return ref.get();
    }

    public void replace(AiConfigSnapshot snapshot) {
        ref.set(snapshot);
    }
}
