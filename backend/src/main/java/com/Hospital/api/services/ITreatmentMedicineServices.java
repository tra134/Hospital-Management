package com.Hospital.api.services;

import com.Hospital.api.dto.request.nurse.CreateTreatmentMedicineRequest;
import com.Hospital.api.dto.request.nurse.InvoiceDetailsRequest;
import com.Hospital.api.entity.HospitalAdmission;
import com.Hospital.api.entity.HospitalizationDetail;
import com.Hospital.api.entity.TreatmentMedicine;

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