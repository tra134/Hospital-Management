package com.Hospital.api.dto.response.admin;

import com.Hospital.api.entity.Medicine;

import java.util.List;

public record FilteredMedicinesResponse(
        List<Medicine> medicines,
        long total,
        int page,
        int limit
) {
}
