package com.pgmart.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin only: asks for a signed S3 address to upload a book cover. */
@RestController
@RequestMapping("/api/admin/books/cover-upload")
public class CoverUploadController {

    public record CoverRequest(@NotBlank String contentType, long size) {
    }

    private final CoverUploads uploads;
    private final Auth auth;

    public CoverUploadController(CoverUploads uploads, Auth auth) {
        this.uploads = uploads;
        this.auth = auth;
    }

    @PostMapping
    public CoverUploads.Upload create(@RequestHeader(value = "Authorization", required = false) String authorization,
                                      @Valid @RequestBody CoverRequest req) {
        auth.admin(authorization);
        return uploads.create(req.contentType(), req.size());
    }
}
