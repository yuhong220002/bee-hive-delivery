package com.xiaoyi.scheduler;

import com.xiaoyi.scheduler.spi.ChunkExecutionResult;
import com.xiaoyi.scheduler.spi.ScheduledTaskHandler;
import com.xiaoyi.scheduler.spi.TaskChunkContext;
import com.xiaoyi.scheduler.spi.TaskRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskRegistryTest {

    @Test
    void registryRegistersAndFindsHandlers() {
        TaskRegistry registry = new TaskRegistry(List.of(new TestHandler()));
        assertTrue(registry.getHandler("test_task").isPresent());
        assertTrue(registry.isRegistered("test_task"));
    }

    static class TestHandler implements ScheduledTaskHandler {

        @Override
        public String getTaskCode() {
            return "test_task";
        }

        @Override
        public String getTaskName() {
            return "Test Task";
        }

        @Override
        public String getDefaultCron() {
            return "0/10 * * * * ?";
        }

        @Override
        public String getDescription() {
            return "test";
        }

        @Override
        public String getModuleName() {
            return "scheduler";
        }

        @Override
        public ChunkExecutionResult executeChunk(TaskChunkContext context) {
            return ChunkExecutionResult.success(1, 1, 0, 0, "DONE", "ok");
        }
    }
}
