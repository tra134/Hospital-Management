package com.Hospital.api.modules.assistant.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Base64;
import java.util.List;
import java.util.UUID;

public record AskAssistantRequest(
        @NotBlank @Size(max = 1000) String question,
        UUID medicalExaminationId,
        @Valid @Size(max = 6) List<HistoryMessage> history,
        @Valid ImageAttachment image
) {
    public record HistoryMessage(
            @Pattern(regexp = "user|assistant") String role,
            @NotBlank @Size(max = 2000) String content
    ) {
    }

    /** {@code data} is plain base64, without the {@code data:...;base64,} prefix. */
    public record ImageAttachment(
            @NotNull(message = "Định dạng ảnh không được hỗ trợ (chỉ nhận PNG, JPEG, WEBP, GIF)")
            @Pattern(regexp = "image/(png|jpeg|webp|gif)",
                    message = "Định dạng ảnh không được hỗ trợ (chỉ nhận PNG, JPEG, WEBP, GIF)")
            String mimeType,
            @NotBlank(message = "Dữ liệu ảnh không hợp lệ") String data
    ) {
        public static final int MAX_BYTES = 4 * 1024 * 1024;

        @AssertTrue(message = "Ảnh vượt quá 4 MB")
        public boolean isWithinSizeLimit() {
            if (data == null) {
                return true;
            }
            int padding = data.endsWith("==") ? 2 : data.endsWith("=") ? 1 : 0;
            return data.length() / 4L * 3 - padding <= MAX_BYTES;
        }

        @AssertTrue(message = "Dữ liệu ảnh không hợp lệ")
        public boolean isDecodable() {
            if (data == null || data.isBlank() || !isWithinSizeLimit()) {
                return true; // reported by @NotBlank or the size check
            }
            try {
                Base64.getDecoder().decode(data);
                return true;
            } catch (IllegalArgumentException e) {
                return false;
            }
        }

        @Override
        public String toString() {
            return "ImageAttachment[mimeType=" + mimeType + ", data=<" + (data == null ? 0 : data.length()) + " chars>]";
        }
    }
}
