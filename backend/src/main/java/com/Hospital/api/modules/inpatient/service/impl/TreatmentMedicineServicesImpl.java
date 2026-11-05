package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.inpatient.dto.request.CreateTreatmentMedicineRequest;
import com.Hospital.api.modules.inpatient.dto.request.InvoiceDetailsRequest;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.inpatient.repository.TreatmentMedicineRepository;
import com.Hospital.api.modules.pharmacy.service.IMedicineServices;
import com.Hospital.api.modules.inpatient.service.ITreatmentMedicineServices;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class TreatmentMedicineServicesImpl implements ITreatmentMedicineServices {
    private final TreatmentMedicineRepository treatmentMedicineRepository;
    private final IMedicineServices medicineServices;

    public TreatmentMedicineServicesImpl(
            TreatmentMedicineRepository treatmentMedicineRepository,
            IMedicineServices medicineServices
    ) {
        this.treatmentMedicineRepository = treatmentMedicineRepository;
        this.medicineServices = medicineServices;
    }

    @Override
    public List<TreatmentMedicine> getTreatmentMedicinesByHospitalizationDetail(
            HospitalizationDetail hospitalizationDetail
    ) {
        return treatmentMedicineRepository
                .findByHospitalizationDetailAndDeletedIsFalse(
                        hospitalizationDetail
                );
    }

    @Override
    public List<TreatmentMedicine> createTreatmentMedicinesByHospitalizationDetail(
            HospitalizationDetail hospitalizationDetail,
            CreateTreatmentMedicineRequest request
    ) {
        Medicine medicine = medicineServices.findMedicineById(request.medicineId());
        Optional<TreatmentMedicine> treatmentMedicineOptional = treatmentMedicineRepository
                .findByHospitalizationDetailAndMedicineAndDeletedIsFalse(
                        hospitalizationDetail,
                        medicine
                );

        boolean isPresent = treatmentMedicineOptional.isPresent();
        TreatmentMedicine treatmentMedicine = treatmentMedicineOptional
                .orElseGet(TreatmentMedicine::new);

        treatmentMedicine.setHospitalizationDetail(hospitalizationDetail);
        treatmentMedicine.setMedicine(medicine);
        treatmentMedicine.setMedicineName(medicine.getMedicineName());
        treatmentMedicine.setUnit(medicine.getUnit());

        int numberOfTimesInADay = 0;
        if (request.morning()) {
            numberOfTimesInADay++;
            treatmentMedicine.setMorning(true);
        } else {
            treatmentMedicine.setMorning(false);
        }
        if (request.afternoon()) {
            numberOfTimesInADay++;
            treatmentMedicine.setAfternoon(true);
        } else {
            treatmentMedicine.setAfternoon(false);
        }

        if (request.evening()) {
            numberOfTimesInADay++;
            treatmentMedicine.setEvening(true);
        } else {
            treatmentMedicine.setEvening(false);
        }
        if (request.night()) {
            numberOfTimesInADay++;
            treatmentMedicine.setNight(true);
        } else {
            treatmentMedicine.setNight(false);
        }

        treatmentMedicine.setQuantityPerTime(request.quantityPerTime());
        treatmentMedicine.setQuantity(
                request.quantityPerTime().multiply(BigDecimal.valueOf(numberOfTimesInADay))
        );
        treatmentMedicine.setNote(
                request.note()
        );
        treatmentMedicine.setUsageDate(
                hospitalizationDetail.getHospitalizationDate()
        );

        BigDecimal unitPrice = isPresent
                ? treatmentMedicine.getUnitPrice()
                : BigDecimal.valueOf(medicine.getPrice());
        treatmentMedicine.setUnitPrice(
                unitPrice
        );
        treatmentMedicine.setTotalAmount(
                unitPrice.multiply(treatmentMedicine.getQuantity())
        );

        treatmentMedicineRepository.save(treatmentMedicine);
        return getTreatmentMedicinesByHospitalizationDetail(
                hospitalizationDetail
        );
    }

    @Override
    public List<TreatmentMedicine> getTreatmentMedicinesByYesterdayHospitalizationDetail(
            HospitalizationDetail yesterdayHospitalizationDetail,
            HospitalizationDetail hospitalizationDetail
    ) {
        List<TreatmentMedicine> yesterdayTreatmentMedicines = getTreatmentMedicinesByHospitalizationDetail(
                yesterdayHospitalizationDetail
        );

        List<TreatmentMedicine> treatmentMedicines = yesterdayTreatmentMedicines
                .stream()
                .filter(treatmentMedicine -> !treatmentMedicine.isDeleteFromTomorrow())
                .map(treatmentMedicine -> {
                    TreatmentMedicine newTreatmentMedicine = new TreatmentMedicine();
                    newTreatmentMedicine.setHospitalizationDetail(hospitalizationDetail);
                    newTreatmentMedicine.setMedicine(treatmentMedicine.getMedicine());
                    newTreatmentMedicine.setMedicineName(treatmentMedicine.getMedicineName());
                    newTreatmentMedicine.setUnit(treatmentMedicine.getUnit());
                    newTreatmentMedicine.setQuantityPerTime(treatmentMedicine.getQuantityPerTime());
                    newTreatmentMedicine.setQuantity(treatmentMedicine.getQuantity());
                    newTreatmentMedicine.setUnitPrice(treatmentMedicine.getUnitPrice());
                    newTreatmentMedicine.setTotalAmount(treatmentMedicine.getTotalAmount());
                    newTreatmentMedicine.setNote(treatmentMedicine.getNote());
                    newTreatmentMedicine.setMorning(treatmentMedicine.isMorning());
                    newTreatmentMedicine.setAfternoon(treatmentMedicine.isAfternoon());
                    newTreatmentMedicine.setEvening(treatmentMedicine.isEvening());
                    newTreatmentMedicine.setNight(treatmentMedicine.isNight());
                    newTreatmentMedicine.setUsageDate(hospitalizationDetail.getHospitalizationDate());
                    return newTreatmentMedicine;
                })
                .toList();
        treatmentMedicineRepository.saveAll(treatmentMedicines);
        return treatmentMedicines;
    }

    @Override
    public List<TreatmentMedicine> deleteTreatmentMedicine(
            HospitalAdmission hospitalAdmission,
            UUID treatmentMedicineId,
            boolean deleteFromTomorrow
    ) {
        Optional<TreatmentMedicine> treatmentMedicineOptional = treatmentMedicineRepository
                .findByTreatmentMedicineIdAndHospitalizationDetail_HospitalAdmissionAndDeletedIsFalse(
                        treatmentMedicineId,
                        hospitalAdmission
                );
        if (treatmentMedicineOptional.isEmpty()) {
            throw new NotFoundException("Treatment medicine not found");
        }

        TreatmentMedicine treatmentMedicine = treatmentMedicineOptional.get();

        LocalDate hospitalizationDate = treatmentMedicine.getHospitalizationDetail().getHospitalizationDate();
        if (DateCommon.isNotTodayOrYesterday(hospitalizationDate)) {
            throw new BadRequestException(
                    "Cannot delete treatment medicine of the day before yesterday"
            );
        }

        if (deleteFromTomorrow) {
            treatmentMedicine.setDeleteFromTomorrow(true);
        } else {
            treatmentMedicine.setDeleted(true);
        }
        treatmentMedicineRepository.save(treatmentMedicine);
        return getTreatmentMedicinesByHospitalizationDetail(
                treatmentMedicine.getHospitalizationDetail()
        );
    }

    @Override
    public List<InvoiceDetailsRequest> getTreatmentMedicineInvoices(HospitalAdmission hospitalAdmission) {
        return treatmentMedicineRepository
                .findTreatmentMedicineForInvoice(hospitalAdmission)
                .stream()
                .map(tm -> new InvoiceDetailsRequest(
                        tm.getMedicineName(),
                        tm.getTotalQuantity(),
                        tm.getUnitPrice(),
                        tm.getTotalAmount()
                ))
                .toList();
    }
}
