package com.Hospital.api.modules.address.service;

import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.address.dto.request.CreateProvinceRequest;
import com.Hospital.api.modules.address.entity.District;
import com.Hospital.api.modules.address.entity.Province;
import com.Hospital.api.modules.address.entity.Ward;
import com.Hospital.api.modules.address.repository.DistrictRepository;
import com.Hospital.api.modules.address.repository.ProvinceRepository;
import com.Hospital.api.modules.address.repository.WardRepository;
import com.Hospital.api.modules.address.service.impl.AddressServicesImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceTest {

    @Mock
    private ProvinceRepository provinceRepository;
    @Mock
    private DistrictRepository districtRepository;
    @Mock
    private WardRepository wardRepository;

    @InjectMocks
    private AddressServicesImpl addressServices;

    @Test
    @DisplayName("Create province saves the requested name")
    void createProvince() {
        when(provinceRepository.save(any(Province.class))).thenAnswer(i -> i.getArgument(0));

        Province result = addressServices.createProvince(new CreateProvinceRequest("Ha Noi"));

        assertThat(result.getProvinceName()).isEqualTo("Ha Noi");
    }

    @Test
    @DisplayName("Create district links it to its province")
    void createDistrict() {
        Province province = new Province();
        when(provinceRepository.findById(1)).thenReturn(Optional.of(province));
        when(districtRepository.save(any(District.class))).thenAnswer(i -> i.getArgument(0));

        District result = addressServices.createDistrict(1, "Ba Dinh");

        assertThat(result.getProvince()).isSameAs(province);
        assertThat(result.getDistrictName()).isEqualTo("Ba Dinh");
    }

    @Test
    @DisplayName("Create district with unknown province throws NotFound and saves nothing")
    void createDistrict_provinceMissing() {
        when(provinceRepository.findById(9)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressServices.createDistrict(9, "X"))
                .isInstanceOf(NotFoundException.class);
        verify(districtRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create ward with unknown district throws NotFound")
    void createWard_districtMissing() {
        when(districtRepository.findById(9)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressServices.createWard(9, "X"))
                .isInstanceOf(NotFoundException.class);
        verify(wardRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create ward links it to its district")
    void createWard() {
        District district = new District();
        when(districtRepository.findById(2)).thenReturn(Optional.of(district));
        when(wardRepository.save(any(Ward.class))).thenAnswer(i -> i.getArgument(0));

        Ward result = addressServices.createWard(2, "Phuc Xa");

        assertThat(result.getDistrict()).isSameAs(district);
    }

    @Test
    @DisplayName("Listing provinces uses the non-deleted, name-ordered query")
    void getAllProvinces() {
        List<Province> provinces = List.of(new Province());
        when(provinceRepository.findProvincesByDeletedIsFalseOrderByProvinceNameAsc()).thenReturn(provinces);

        assertThat(addressServices.getAllProvinces()).isSameAs(provinces);
    }
}
