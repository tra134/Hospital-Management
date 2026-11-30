package com.Hospital.api.modules.examination.service;

import com.Hospital.api.modules.examination.dto.response.Icd10Response;

import java.util.List;

public interface IIcd10Services {
    List<Icd10Response> search(String q, int limit);
}
