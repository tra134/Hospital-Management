package com.Hospital.api.modules.pharmacy.dto.response;

public record MedicineDetailsIndexTime(
        int reminderIndex,
        String reminderTime,
        float amount
) {}
