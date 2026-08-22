package org.morts.util;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.time.Duration;

public final class S3PresignUtil {

    private S3PresignUtil() {
    }

    public static String createGetUrl(String bucketName, String objectKey, String awsRegion, Integer ttlSeconds) {
        if (bucketName == null || bucketName.isBlank()) {
            throw new IllegalArgumentException("VIDEO_BUCKET_NAME must be configured");
        }

        if (awsRegion == null || awsRegion.isBlank()) {
            throw new IllegalArgumentException("AWS_REGION must be configured");
        }

        if (objectKey == null || objectKey.isBlank()) {
            throw new IllegalArgumentException("objectKey must be provided");
        }

        int effectiveTtlSeconds = ttlSeconds == null ? 3600 : ttlSeconds;
        if (effectiveTtlSeconds <= 0) {
            throw new IllegalArgumentException("VIDEO_URL_TTL_SECONDS must be greater than 0");
        }

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(objectKey)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(effectiveTtlSeconds))
                .getObjectRequest(getObjectRequest)
                .build();

        try (S3Presigner presigner = S3Presigner.builder()
                .region(Region.of(awsRegion))
                .build()) {
            return presigner.presignGetObject(presignRequest).url().toString();
        }
    }
}
