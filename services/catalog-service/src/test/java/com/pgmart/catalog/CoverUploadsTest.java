package com.pgmart.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class CoverUploadsTest {

    private final CoverUploads uploads = new CoverUploads("pgmart-covers", "https://img.example.com/", "ap-south-1");

    @BeforeAll
    static void awsKeysForSigning() {
        // Signing is done on this machine; no call to AWS is made
        System.setProperty("aws.accessKeyId", "test");
        System.setProperty("aws.secretAccessKey", "test");
    }

    @Test
    void aSignedAddressAndThePublicAddressAreReturned() {
        CoverUploads.Upload upload = uploads.create("image/png", 500_000);

        assertThat(upload.uploadUrl()).startsWith("https://pgmart-covers.s3.ap-south-1.amazonaws.com/covers/")
                .contains("X-Amz-Signature=");
        assertThat(upload.imageUrl()).startsWith("https://img.example.com/covers/").endsWith(".png");
        assertThat(upload.contentType()).isEqualTo("image/png");
    }

    @Test
    void onlySmallImagesAreAccepted() {
        assertThatThrownBy(() -> uploads.create("application/pdf", 1000)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> uploads.create("image/png", CoverUploads.MAX_BYTES + 1)).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> uploads.create("image/png", 0)).isInstanceOf(ApiException.class);
    }

    @Test
    void withoutABucketUploadsAreOff() {
        CoverUploads off = new CoverUploads("", "", "ap-south-1");

        assertThatThrownBy(() -> off.create("image/png", 1000))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
    }
}
