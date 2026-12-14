package com.Hospital.api.modules.inpatient.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

/** doctorId may be left out when the head doctor of the receiving department accepts: they take the patient. */
public record AcceptDepartmentTransferRequest(
        @NotNull(message = "Room id is required")
        @Positive(message = "Room id must be greater than 0")
        Integer roomId,

        UUID doctorId
) {
}
