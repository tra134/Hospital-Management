package com.Hospital.api.modules.address.service.impl;

import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.address.dto.request.CreateProvinceRequest;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;
import com.Hospital.api.modules.address.repository.DistrictRepository;
import com.Hospital.api.modules.address.repository.ProvinceRepository;
import com.Hospital.api.modules.address.repository.WardRepository;
import com.Hospital.api.modules.address.service.IAddressServices;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AddressServicesImpl implements IAddressServices {
    private final ProvinceRepository provinceRepository;
    private final DistrictRepository districtRepository;
    private final WardRepository wardRepository;

    public AddressServicesImpl(
            ProvinceRepository provinceRepository,
            DistrictRepository districtRepository,
            WardRepository wardRepository
    ) {
        this.provinceRepository = provinceRepository;
        this.districtRepository = districtRepository;
        this.wardRepository = wardRepository;
    }

    @Override
    public Province createProvince(CreateProvinceRequest request) {
        Province province = new Province();
        province.setProvinceName(request.provinceName());
        return provinceRepository.save(province);
    }

    @Override
    public District createDistrict(int provinceId, String districtName) {
        Province province = provinceRepository.findById(provinceId)
                .orElseThrow(() -> new NotFoundException("Province not found"));

        District district = new District();
        district.setProvince(province);
        district.setDistrictName(districtName);
        return districtRepository.save(district);
    }

    @Override
    public Ward createWard(int districtId, String wardName) {
        District district = districtRepository.findById(districtId)
                .orElseThrow(() -> new NotFoundException("District not found"));

        Ward ward = new Ward();
        ward.setDistrict(district);
        ward.setWardName(wardName);
        return wardRepository.save(ward);
    }

    @Override
    public List<Province> getAllProvinces() {
        return provinceRepository.findProvincesByDeletedIsFalseOrderByProvinceNameAsc();
    }

    @Override
    public List<District> getAllDistrictsByProvinceId(int provinceId) {
        return districtRepository
                .findDistrictsByDeletedIsFalseAndProvince_ProvinceIdOrderByDistrictNameAsc(provinceId);
    }

    @Override
    public List<Ward> getAllWardsByDistrictId(int districtId) {
        return wardRepository
                .findWardsByDeletedIsFalseAndDistrict_DistrictIdOrderByWardNameAsc(districtId);
    }
}
