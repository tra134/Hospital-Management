package com.Hospital.api.modules.examination.dto.request;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

public record CompleteMedicalTestFileRequest(
        @NotNull(message = "File is required")
        MultipartFile file
) {
    private static final Set<String> ALLOWED_TYPES =
            Set.of("application/pdf", "image/jpeg", "image/png");
    private static final long MAX_SIZE_BYTES = 10L * 1024 * 1024; // 10 MB

    @AssertTrue(message = "File must not be empty")
    public boolean isFileNotEmpty() {
        return file == null || !file.isEmpty();
    }

    @AssertTrue(message = "File must be a PDF, JPEG, or PNG")
    public boolean isFileTypeAllowed() {
        return file == null || file.isEmpty()
                || ALLOWED_TYPES.contains(file.getContentType());
    }

    @AssertTrue(message = "File must not exceed 10 MB")
    public boolean isFileSizeAllowed() {
        return file == null || file.getSize() <= MAX_SIZE_BYTES;
    }
}