package com.Hospital.api.modules.examination.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.repository.Icd10CodeRepository;
import com.Hospital.api.modules.examination.service.impl.DiagnosisEnricher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiagnosisEnricherTest {

    @Mock
    private Icd10CodeRepository icd10CodeRepository;

    @InjectMocks
    private DiagnosisEnricher diagnosisEnricher;

    private static Icd10Code code(String code, String name) {
        return new Icd10Code(code, name, "Bệnh hệ hô hấp", name.toLowerCase());
    }

    @Test
    void givenCode_isTrimmedAndUpperCased() {
        Icd10Code j189 = code("J18.9", "Viêm phổi, không xác định");
        when(icd10CodeRepository.findById("J18.9")).thenReturn(Optional.of(j189));

        assertThat(diagnosisEnricher.enrich(" j18.9 ", "anything")).isSameAs(j189);
    }

    @Test
    void unknownCode_throwsBadRequest() {
        when(icd10CodeRepository.findById("X99.9")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> diagnosisEnricher.enrich("x99.9", null))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void noCode_singleExactNameMatch_isSet() {
        Icd10Code j189 = code("J18.9", "Viêm phổi, không xác định");
        when(icd10CodeRepository.findTop2ByNameSearch("viem phoi, khong xac dinh")).thenReturn(List.of(j189));

        assertThat(diagnosisEnricher.enrich("  ", " Viêm phổi,  không xác định ")).isSameAs(j189);
    }

    @Test
    void noCode_twoNameMatches_isNull() {
        when(icd10CodeRepository.findTop2ByNameSearch("u ac tinh o co tu cung"))
                .thenReturn(List.of(code("C53.8", "U ác tính ở cổ tử cung"), code("C53.9", "U ác tính ở cổ tử cung")));

        assertThat(diagnosisEnricher.enrich(null, "U ác tính ở cổ tử cung")).isNull();
    }

    @Test
    void noCode_noNameMatch_isNull() {
        when(icd10CodeRepository.findTop2ByNameSearch("sot cao")).thenReturn(List.of());

        assertThat(diagnosisEnricher.enrich(null, "Sốt cao")).isNull();
    }

    @Test
    void noCodeAndNoDiagnosis_isNullWithoutQuery() {
        assertThat(diagnosisEnricher.enrich(null, " ")).isNull();
        verifyNoInteractions(icd10CodeRepository);
    }
}
