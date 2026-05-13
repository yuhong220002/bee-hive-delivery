package com.xiaoyi.auth.controller;

import com.xiaoyi.auth.dto.ChangePasswordRequest;
import com.xiaoyi.common.model.ApiResponse;
import com.xiaoyi.user.entity.User;
import com.xiaoyi.user.service.UserService;
import io.micronaut.http.HttpResponse;
import io.micronaut.http.HttpStatus;
import io.micronaut.http.annotation.Body;
import io.micronaut.http.annotation.Controller;
import io.micronaut.http.annotation.Post;
import io.micronaut.scheduling.TaskExecutors;
import io.micronaut.scheduling.annotation.ExecuteOn;
import io.micronaut.security.annotation.Secured;
import io.micronaut.security.rules.SecurityRule;

import java.util.Optional;

@Controller("/api/admin/v1")
@Secured(SecurityRule.IS_AUTHENTICATED)
@ExecuteOn(TaskExecutors.BLOCKING)
public class AdminAccountController {
    private final UserService userService;

    public AdminAccountController(UserService userService) {
        this.userService = userService;
    }

    @Post("/change-password")
    public HttpResponse<ApiResponse<Void>> changePassword(@Body ChangePasswordRequest request) {
        if (request == null || request.getUsername() == null || request.getUsername().trim().isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "用户名不能为空"));
        }
        if (request.getOldPassword() == null || request.getOldPassword().trim().isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "旧密码不能为空"));
        }
        if (request.getNewPassword() == null || request.getNewPassword().trim().isEmpty()) {
            return HttpResponse.badRequest(ApiResponse.error(400, "新密码不能为空"));
        }
        if (request.getNewPassword().length() < 6) {
            return HttpResponse.badRequest(ApiResponse.error(400, "新密码长度不能少于6位"));
        }

        Optional<User> userOpt = userService.findByUsername(request.getUsername().trim());
        if (userOpt.isEmpty()) {
            return HttpResponse.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(401, "用户不存在"));
        }

        User user = userOpt.get();
        if (!userService.checkPassword(request.getOldPassword(), user.getPassword())) {
            return HttpResponse.status(HttpStatus.UNAUTHORIZED).body(ApiResponse.error(401, "旧密码错误"));
        }
        if (userService.checkPassword(request.getNewPassword(), user.getPassword())) {
            return HttpResponse.badRequest(ApiResponse.error(400, "新密码不能与旧密码相同"));
        }

        userService.changePassword(user, request.getNewPassword());
        return HttpResponse.ok(ApiResponse.success("密码修改成功", null));
    }

}
