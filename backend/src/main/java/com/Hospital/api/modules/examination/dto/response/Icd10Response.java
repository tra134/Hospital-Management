package com.Hospital.api.modules.examination.dto.response;

import com.Hospital.api.modules.examination.entity.Icd10Code;

public record Icd10Response(String code, String name, String group) {
    public static Icd10Response from(Icd10Code icd10) {
        return new Icd10Response(icd10.getCode(), icd10.getNameVi(), icd10.getGroupName());
    }
}
