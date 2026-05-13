package com.xiaoyi.youzan;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Flow;

class BodyPublisherProbe implements Flow.Subscriber<ByteBuffer> {
    private final StringBuilder builder = new StringBuilder();

    @Override
    public void onSubscribe(Flow.Subscription subscription) {
        subscription.request(Long.MAX_VALUE);
    }

    @Override
    public void onNext(ByteBuffer item) {
        builder.append(StandardCharsets.UTF_8.decode(item.duplicate()));
    }

    @Override
    public void onError(Throwable throwable) {
        throw new AssertionError("Failed to read request body", throwable);
    }

    @Override
    public void onComplete() {
    }

    String body() {
        return builder.toString();
    }
}
