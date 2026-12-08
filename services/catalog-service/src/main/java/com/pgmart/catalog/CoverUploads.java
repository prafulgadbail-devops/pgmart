package com.pgmart.catalog;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

/**
 * Book cover images: the admin's browser uploads the file straight to S3 with a short-lived signed
 * address, so the image never passes through this service. AWS credentials come from the pod's IAM role.
 */
@Component
public class CoverUploads {

    static final long MAX_BYTES = 2L * 1024 * 1024;
    static final Duration VALID_FOR = Duration.ofMinutes(5);
    private static final Map<String, String> TYPES = Map.of("image/jpeg", "jpg", "image/png", "png", "image/webp", "webp");

    /** Where to PUT the file, and the public address the book will use once it is uploaded. */
    public record Upload(String uploadUrl, String imageUrl, String contentType) {
    }

    private final String bucket;
    private final String baseUrl;
    private final String region;

    public CoverUploads(@Value("${app.covers.bucket:}") String bucket,
                        @Value("${app.covers.base-url:}") String baseUrl,
                        @Value("${app.covers.region:ap-south-1}") String region) {
        this.bucket = bucket.trim();
        this.baseUrl = baseUrl.trim().replaceAll("/+$", "");
        this.region = region.trim();
    }

    public Upload create(String contentType, long size) {
        String extension = TYPES.get(contentType);
        if (extension == null) {
            throw ApiException.badRequest("Cover must be a JPG, PNG or WebP image");
        }
        if (size < 1 || size > MAX_BYTES) {
            throw ApiException.badRequest("Cover must be smaller than 2 MB");
        }
        if (bucket.isEmpty() || baseUrl.isEmpty()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "UPLOADS_OFF", "Cover upload is not set up yet");
        }
        String key = "covers/" + UUID.randomUUID() + "." + extension;
        PutObjectRequest put = PutObjectRequest.builder()
                .bucket(bucket).key(key).contentType(contentType).contentLength(size).build();
        try (S3Presigner presigner = S3Presigner.builder().region(Region.of(region)).build()) {
            String url = presigner.presignPutObject(PutObjectPresignRequest.builder()
                    .signatureDuration(VALID_FOR).putObjectRequest(put).build()).url().toString();
            return new Upload(url, baseUrl + "/" + key, contentType);
        }
    }
}
