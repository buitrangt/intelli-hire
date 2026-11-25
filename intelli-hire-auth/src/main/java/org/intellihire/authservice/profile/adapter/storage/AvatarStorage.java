package org.intellihire.authservice.profile.adapter.storage;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.errors.ErrorResponseException;
import lombok.extern.slf4j.Slf4j;
import org.intellihire.authservice.shared.exception.BaseException;
import org.intellihire.authservice.shared.exception.ErrorCode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;

@Slf4j
@Component
public class AvatarStorage {
    private final MinioClient client;
    private final String bucket;
    private volatile boolean bucketReady;

    public AvatarStorage(
            @Value("${MINIO_ENDPOINT:http://localhost:9000}") String endpoint,
            @Value("${MINIO_ACCESS_KEY:}") String accessKey,
            @Value("${MINIO_SECRET_KEY:}") String secretKey,
            @Value("${AVATAR_MINIO_BUCKET:avatars}") String bucket
    ) {
        var builder = MinioClient.builder().endpoint(endpoint);
        if (!accessKey.isBlank() && !secretKey.isBlank()) {
            builder.credentials(accessKey, secretKey);
        }
        this.client = builder.build();
        this.client.setTimeout(5_000, 10_000, 10_000);
        this.bucket = bucket;
    }

    public void put(String key, byte[] png) {
        try {
            ensureBucket();
            client.putObject(PutObjectArgs.builder().bucket(bucket).object(key)
                    .stream(new ByteArrayInputStream(png), png.length, -1)
                    .contentType("image/png").build());
        } catch (Exception e) {
            throw new BaseException(ErrorCode.AVATAR_STORAGE_UNAVAILABLE, e);
        }
    }

    public byte[] get(String key, int maxBytes) {
        try (var input = client.getObject(GetObjectArgs.builder().bucket(bucket).object(key).build())) {
            byte[] image = input.readNBytes(maxBytes + 1);
            if (image.length > maxBytes) {
                throw new IllegalStateException("Stored avatar exceeds the size limit");
            }
            return image;
        } catch (ErrorResponseException e) {
            if ("NoSuchKey".equals(e.errorResponse().code())) {
                throw new BaseException(ErrorCode.AVATAR_NOT_FOUND, e);
            }
            throw new BaseException(ErrorCode.AVATAR_STORAGE_UNAVAILABLE, e);
        } catch (Exception e) {
            throw new BaseException(ErrorCode.AVATAR_STORAGE_UNAVAILABLE, e);
        }
    }

    public void delete(String key) {
        if (key == null) return;
        try {
            client.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            log.warn("Could not clean up avatar object {}", key, e);
        }
    }

    private synchronized void ensureBucket() throws Exception {
        if (bucketReady) return;
        if (!client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            try {
                client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            } catch (ErrorResponseException e) {
                if (!"BucketAlreadyOwnedByYou".equals(e.errorResponse().code())) throw e;
            }
        }
        bucketReady = true;
    }
}
