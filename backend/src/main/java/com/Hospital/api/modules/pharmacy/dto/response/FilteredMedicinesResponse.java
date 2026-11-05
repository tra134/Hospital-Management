package com.Hospital.api.modules.pharmacy.dto.response;

import com.Hospital.api.modules.pharmacy.entity.Medicine;

import java.util.List;

public record FilteredMedicinesResponse(
        List<Medicine> medicines,
        long total,
        int page,
        int limit
) {
}
