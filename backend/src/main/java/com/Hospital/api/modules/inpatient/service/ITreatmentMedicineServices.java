package com.Hospital.api.modules.inpatient.service;

import com.Hospital.api.modules.inpatient.dto.request.CreateTreatmentMedicineRequest;
import com.Hospital.api.modules.inpatient.dto.request.InvoiceDetailsRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;

import java.util.List;
import java.util.UUID;

public interface ITreatmentMedicineServices {
    List<TreatmentMedicine> getTreatmentMedicinesByHospitalizationDetail(
            HospitalizationDetail hospitalizationDetail
    );

    List<TreatmentMedicine> createTreatmentMedicinesByHospitalizationDetail(
            HospitalizationDetail hospitalizationDetail,
            CreateTreatmentMedicineRequest request
    );

    List<TreatmentMedicine> getTreatmentMedicinesByYesterdayHospitalizationDetail(
            HospitalizationDetail yesterdayHospitalizationDetail,
            HospitalizationDetail hospitalizationDetail
    );

    List<TreatmentMedicine> deleteTreatmentMedicine(
            HospitalAdmission hospitalAdmission,
            UUID treatmentMedicineId,
            boolean deleteFromTomorrow
    );

    List<InvoiceDetailsRequest> getTreatmentMedicineInvoices(
            HospitalAdmission hospitalAdmission
    );
}