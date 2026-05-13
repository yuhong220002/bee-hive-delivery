package com.xiaoyi.site.service;

import com.tencentcloudapi.common.Credential;
import com.tencentcloudapi.common.exception.TencentCloudSDKException;
import com.tencentcloudapi.common.profile.ClientProfile;
import com.tencentcloudapi.common.profile.HttpProfile;
import com.tencentcloudapi.sms.v20210111.SmsClient;
import com.tencentcloudapi.sms.v20210111.models.SendSmsRequest;
import com.tencentcloudapi.sms.v20210111.models.SendSmsResponse;
import com.tencentcloudapi.sms.v20210111.models.SendStatus;
import jakarta.inject.Singleton;

import java.util.List;

@Singleton
public class TencentSmsClient {

    private static final String ENDPOINT = "sms.tencentcloudapi.com";
    private static final String DEFAULT_REGION = "ap-guangzhou";
    private static final String SUCCESS_CODE = "Ok";

    public void send(SmsConfigService.SmsConfig config, String phone, List<String> templateParams) {
        try {
            Credential credential = new Credential(config.secretId(), config.secretKey());

            HttpProfile httpProfile = new HttpProfile();
            httpProfile.setEndpoint(ENDPOINT);

            ClientProfile clientProfile = new ClientProfile();
            clientProfile.setHttpProfile(httpProfile);

            SmsClient client = new SmsClient(credential, normalizeRegion(config.region()), clientProfile);

            SendSmsRequest request = new SendSmsRequest();
            request.setPhoneNumberSet(new String[]{"+86" + phone});
            request.setSmsSdkAppId(config.sdkAppId());
            request.setSignName(config.signName());
            request.setTemplateId(config.templateId());
            request.setTemplateParamSet(templateParams.toArray(new String[0]));

            SendSmsResponse response = client.SendSms(request);
            SendStatus[] sendStatusSet = response == null ? null : response.getSendStatusSet();
            if (sendStatusSet == null || sendStatusSet.length == 0) {
                throw failure("短信发送结果为空");
            }

            SendStatus status = sendStatusSet[0];
            if (status == null || !SUCCESS_CODE.equals(status.getCode())) {
                throw failure(status == null ? "短信发送失败" : status.getMessage());
            }
        } catch (TencentCloudSDKException e) {
            throw failure(e.getMessage(), e);
        }
    }

    private String normalizeRegion(String region) {
        if (region == null || region.isBlank()) {
            return DEFAULT_REGION;
        }
        return region.trim();
    }

    private RuntimeException failure(String message) {
        return new RuntimeException("短信发送失败: " + normalizeMessage(message));
    }

    private RuntimeException failure(String message, Throwable cause) {
        return new RuntimeException("短信发送失败: " + normalizeMessage(message), cause);
    }

    private String normalizeMessage(String message) {
        if (message == null || message.isBlank()) {
            return "未知错误";
        }
        return message;
    }

}
