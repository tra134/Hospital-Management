package com.Hospital.api.modules.examination.service;

import com.Hospital.api.modules.examination.dto.response.Icd10Response;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.repository.Icd10CodeRepository;
import com.Hospital.api.modules.examination.service.impl.Icd10ServicesImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class Icd10ServiceTest {

    @Mock
    private Icd10CodeRepository icd10CodeRepository;

    @InjectMocks
    private Icd10ServicesImpl icd10Services;

    @Test
    void fold_removesAccentsCaseAndExtraSpaces() {
        assertThat(Icd10ServicesImpl.fold("  Viêm  PHỔI, Đái tháo đường "))
                .isEqualTo("viem phoi, dai thao duong");
    }

    @Test
    void blankQuery_returnsEmptyWithoutQuery() {
        assertThat(icd10Services.search(" ", 10)).isEmpty();
        verifyNoInteractions(icd10CodeRepository);
    }

    @Test
    void search_passesCodePrefixAndFoldedName() {
        when(icd10CodeRepository.search(anyString(), anyString(), any(Pageable.class)))
                .thenReturn(List.of(new Icd10Code("J18.9", "Viêm phổi, không xác định", "Bệnh hệ hô hấp",
                        "viem phoi, khong xac dinh")));

        List<Icd10Response> result = icd10Services.search(" j18 ", 10);

        assertThat(result).containsExactly(
                new Icd10Response("J18.9", "Viêm phổi, không xác định", "Bệnh hệ hô hấp"));
        verify(icd10CodeRepository).search("J18", "j18", org.springframework.data.domain.PageRequest.of(0, 10));
    }

    @Test
    void search_escapesLikeWildcards() {
        icd10Services.search("50%_a", 10);

        verify(icd10CodeRepository).search(org.mockito.ArgumentMatchers.eq("50\\%\\_A"),
                org.mockito.ArgumentMatchers.eq("50\\%\\_a"), any(Pageable.class));
    }

    @Test
    void limit_isClampedBetweenOneAndTwenty() {
        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);

        icd10Services.search("viem", 50);
        icd10Services.search("viem", 0);

        verify(icd10CodeRepository, org.mockito.Mockito.times(2)).search(anyString(), anyString(), page.capture());
        assertThat(page.getAllValues()).extracting(Pageable::getPageSize).containsExactly(20, 1);
    }
}
