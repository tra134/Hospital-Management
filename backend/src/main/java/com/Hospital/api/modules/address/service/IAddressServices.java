package com.Hospital.api.modules.address.service;

import com.Hospital.api.modules.address.dto.request.CreateProvinceRequest;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;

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