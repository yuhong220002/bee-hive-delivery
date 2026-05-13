package com.xiaoyi.scheduler;

import com.xiaoyi.scheduler.controller.SchedulerController;
import com.xiaoyi.scheduler.dto.TaskConfigCreateRequest;
import com.xiaoyi.scheduler.entity.ScheduledTaskConfig;
import com.xiaoyi.scheduler.service.DatabaseTaskScheduler;
import com.xiaoyi.scheduler.service.RunControlService;
import com.xiaoyi.scheduler.service.ScheduledTaskConfigService;
import com.xiaoyi.scheduler.service.TaskChunkService;
import com.xiaoyi.scheduler.service.TaskRunService;
import io.micronaut.http.HttpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SchedulerControllerTest {

    private ScheduledTaskConfigService configService;
    private SchedulerController controller;

    @BeforeEach
    void setUp() {
        configService = mock(ScheduledTaskConfigService.class);
        TaskRunService runService = mock(TaskRunService.class);
        TaskChunkService chunkService = mock(TaskChunkService.class);
        RunControlService controlService = mock(RunControlService.class);
        DatabaseTaskScheduler scheduler = mock(DatabaseTaskScheduler.class);
        controller = new SchedulerController(configService, runService, chunkService, controlService, scheduler);
    }

    @Test
    void createTaskForbiddenForNonSystemTenant() {
        TaskConfigCreateRequest request = new TaskConfigCreateRequest(
            "Task",
            "task_code",
            "desc",
            "0/30 * * * * ?",
            "{}",
            true,
            "scheduler",
            "SIMPLE",
            "SINGLE",
            "SEQUENTIAL",
            1,
            false,
            true
        );
        assertEquals(HttpStatus.FORBIDDEN, controller.createTask("tenant-a", request).getStatus());
    }

    @Test
    void createTaskReturnsCreatedForSystemTenant() {
        ScheduledTaskConfig config = new ScheduledTaskConfig();
        config.setId("cfg-1");
        config.setTaskName("Task");
        config.setTaskCode("task_code");
        config.setCronExpression("0/30 * * * * ?");
        config.setDefaultParamsJson("{}");
        config.setEnabled(true);
        config.setModuleName("scheduler");
        when(configService.create(anyString(), any())).thenReturn(config);

        TaskConfigCreateRequest request = new TaskConfigCreateRequest(
            "Task",
            "task_code",
            "desc",
            "0/30 * * * * ?",
            "{}",
            true,
            "scheduler",
            "SIMPLE",
            "SINGLE",
            "SEQUENTIAL",
            1,
            false,
            true
        );
        assertEquals(HttpStatus.CREATED, controller.createTask("system", request).getStatus());
    }
}
