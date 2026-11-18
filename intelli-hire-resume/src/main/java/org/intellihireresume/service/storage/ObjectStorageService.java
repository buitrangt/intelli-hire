package org.aibles.intellihireresume.service.storage;

import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import java.io.InputStream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aibles.intellihireresume.config.MinioProperties;
import org.aibles.intellihireresume.exception.BaseException;
import org.aibles.intellihireresume.exception.ErrorCode;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class ObjectStorageService {

    private final MinioClient minioClient;
    private final MinioProperties props;

    public String bucket() {
        return props.bucket();
    }

    /** Đẩy file lên MinIO, trả về etag (mã MinIO cấp cho file vừa lưu). */
    public String put(String key, InputStream data, long size, String contentType) {
        try {
            ensureBucket();
            return minioClient.putObject(PutObjectArgs.builder()
                    .bucket(props.bucket())
                    .object(key)
                    .stream(data, size, -1)
                    .contentType(contentType)
                    .build()).etag();
        } catch (Exception e) {
            log.error("MinIO upload failed for key {}", key, e);
            throw new BaseException(ErrorCode.FILE_005);
        }
    }

    /** Tải file về dạng mảng byte (file CV ≤ 5MB nên đọc hết vào RAM được). */
    public byte[] get(String bucket, String key) {
        try (InputStream in = minioClient.getObject(
                GetObjectArgs.builder().bucket(bucket).object(key).build())) {
            return in.readAllBytes();
        } catch (Exception e) {
            log.error("MinIO download failed for {}/{}", bucket, key, e);
            throw new BaseException(ErrorCode.FILE_005);
        }
    }

    /** Xoá file khỏi MinIO. */
    public void delete(String bucket, String key) {
        try {
            minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(key).build());
        } catch (Exception e) {
            log.error("MinIO delete failed for {}/{}", bucket, key, e);
            throw new BaseException(ErrorCode.FILE_005);
        }
    }

    /** Bucket chưa có thì tạo (lần upload đầu tiên). */
    private void ensureBucket() throws Exception {
        String bucket = props.bucket();
        if (!minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("Created MinIO bucket {}", bucket);
        }
    }
}