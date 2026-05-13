package com.xiaoyi.asset.service;

import com.qcloud.cos.COSClient;
import com.qcloud.cos.ClientConfig;
import com.qcloud.cos.auth.BasicCOSCredentials;
import com.qcloud.cos.auth.COSCredentials;
import com.qcloud.cos.exception.CosClientException;
import com.qcloud.cos.exception.CosServiceException;
import com.qcloud.cos.http.HttpMethodName;
import com.qcloud.cos.model.GeneratePresignedUrlRequest;
import com.qcloud.cos.model.ObjectMetadata;
import com.qcloud.cos.region.Region;
import jakarta.annotation.PreDestroy;
import jakarta.inject.Singleton;
import lombok.extern.slf4j.Slf4j;

import java.net.URL;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Singleton
@Slf4j
public class CosStorageService {
    private final Map<String, COSClient> clientCache = new ConcurrentHashMap<>();

    public URL generateUploadUrl(
        StorageConfigService.ProductImageCosConfig config,
        String objectKey,
        String contentType,
        Instant expireAt
    ) {
        COSClient cosClient = getOrCreateClient(config);
        try {
            GeneratePresignedUrlRequest request = new GeneratePresignedUrlRequest(
                config.bucket(),
                objectKey,
                HttpMethodName.PUT
            );
            request.setExpiration(Date.from(expireAt));
            request.setContentType(contentType);
            return cosClient.generatePresignedUrl(request);
        } catch (CosClientException e) {
            throw new IllegalStateException("生成COS上传地址失败", e);
        }
    }

    public ObjectMetadata getObjectMetadata(StorageConfigService.ProductImageCosConfig config, String objectKey) {
        COSClient cosClient = getOrCreateClient(config);
        try {
            return cosClient.getObjectMetadata(config.bucket(), objectKey);
        } catch (CosServiceException e) {
            if (e.getStatusCode() == 404) {
                throw new IllegalArgumentException("上传对象不存在");
            }
            throw new IllegalStateException("查询COS对象元数据失败", e);
        } catch (CosClientException e) {
            throw new IllegalStateException("查询COS对象元数据失败", e);
        }
    }

    public void deleteObject(StorageConfigService.ProductImageCosConfig config, String objectKey) {
        COSClient cosClient = getOrCreateClient(config);
        try {
            cosClient.deleteObject(config.bucket(), objectKey);
        } catch (CosClientException e) {
            throw new IllegalStateException("删除COS对象失败", e);
        }
    }

    private COSClient getOrCreateClient(StorageConfigService.ProductImageCosConfig config) {
        String cacheKey = config.secretId() + "|" + config.region();
        return clientCache.computeIfAbsent(cacheKey, k -> {
            COSCredentials credentials = new BasicCOSCredentials(config.secretId(), config.secretKey());
            ClientConfig clientConfig = new ClientConfig(new Region(config.region()));
            return new COSClient(credentials, clientConfig);
        });
    }

    @PreDestroy
    public void shutdown() {
        int count = clientCache.size();
        clientCache.values().forEach(COSClient::shutdown);
        clientCache.clear();
        log.info("CosStorageService shutdown, closed {} COS client(s)", count);
    }
}
