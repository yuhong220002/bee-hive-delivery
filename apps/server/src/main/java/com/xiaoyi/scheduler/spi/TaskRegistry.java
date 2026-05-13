package com.xiaoyi.scheduler.spi;

import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@Slf4j
public class TaskRegistry {

    private final Map<String, ScheduledTaskHandler> handlers = new ConcurrentHashMap<>();

    public TaskRegistry(List<ScheduledTaskHandler> discoveredHandlers) {
        for (ScheduledTaskHandler handler : discoveredHandlers) {
            registerHandler(handler);
        }
        log.info("Auto registered {} task handlers on startup", handlers.size());
    }

    /**
     * 注册任务处理器
     */
    public void registerHandler(ScheduledTaskHandler handler) {
        String taskCode = handler.getTaskCode();
        if (handlers.containsKey(taskCode)) {
            log.warn("Task handler already registered, skipping: {}", taskCode);
            return;
        }
        handlers.put(taskCode, handler);
        log.info("Registered task handler: {} - {}", taskCode, handler.getTaskName());
    }

    public void register(ScheduledTaskHandler handler) {
        registerHandler(handler);
    }

    /**
     * 获取任务处理器
     */
    public Optional<ScheduledTaskHandler> getHandler(String taskCode) {
        return Optional.ofNullable(handlers.get(taskCode));
    }

    /**
     * 获取所有任务处理器
     */
    public List<ScheduledTaskHandler> getAllHandlers() {
        return Collections.unmodifiableList(handlers.values().stream().toList());
    }

    /**
     * 获取所有任务编码
     */
    public List<String> getAllTaskCodes() {
        return Collections.unmodifiableList(handlers.keySet().stream().toList());
    }

    /**
     * 检查任务是否已注册
     */
    public boolean isRegistered(String taskCode) {
        return handlers.containsKey(taskCode);
    }
}
