package com.Hospital.api.modules.inpatient.repository;

import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TreatmentMedicineRepository extends JpaRepository<TreatmentMedicine, UUID> {

    List<TreatmentMedicine> findByHospitalizationDetailAndDeletedIsFalse(
            HospitalizationDetail hospitalizationDetail
    );

    Optional<TreatmentMedicine> findByHospitalizationDetailAndMedicineAndDeletedIsFalse(
            HospitalizationDetail hospitalizationDetail,
            Medicine medicine
    );

    Optional<TreatmentMedicine> findByTreatmentMedicineIdAndHospitalizationDetail_HospitalAdmissionAndDeletedIsFalse(
            UUID treatmentMedicineId,
            HospitalAdmission hospitalizationDetail_hospitalAdmission
    );

    @Query("SELECT tm.medicineName AS medicineName, " +
            "SUM(tm.quantity) AS totalQuantity, " +
            "tm.unitPrice AS unitPrice, " +
            "SUM(tm.totalAmount) AS totalAmount " +
            "FROM TreatmentMedicine tm " +
            "WHERE tm.hospitalizationDetail.hospitalAdmission = :hospitalAdmission " +
            "AND tm.deleted = false " +
            "GROUP BY tm.medicineName, tm.unitPrice")
    List<TreatmentMedicineInvoiceProjection> findTreatmentMedicineForInvoice(
            @Param("hospitalAdmission") HospitalAdmission hospitalAdmission
    );

    interface TreatmentMedicineInvoiceProjection {
        String getMedicineName();

        java.math.BigDecimal getTotalQuantity();

        java.math.BigDecimal getUnitPrice();

        java.math.BigDecimal getTotalAmount();
    }
}