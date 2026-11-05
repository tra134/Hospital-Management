package com.Hospital.api.services;

import com.Hospital.api.dto.request.admin.CreateProvinceRequest;
import com.Hospital.api.entity.District;
import com.Hospital.api.entity.Province;
import com.Hospital.api.entity.Ward;

import java.util.List;

public interface IAddressServices {
    Province createProvince(CreateProvinceRequest request);

    District createDistrict(int provinceId,
                            String districtName);

    Ward createWard(int districtId,
                    String wardName);

    List<Province> getAllProvinces();

    List<District> getAllDistrictsByProvinceId(int provinceId);

    List<Ward> getAllWardsByDistrictId(int districtId);
}