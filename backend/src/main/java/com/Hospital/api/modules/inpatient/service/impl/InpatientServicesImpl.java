package com.Hospital.api.modules.inpatient.service.impl;

import com.Hospital.api.modules.inpatient.dto.request.CreateTreatmentMedicineRequest;
import com.Hospital.api.modules.staff.dto.request.DoctorDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionInvoiceRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDailyHospitalAdmissionDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.request.UpdateDischargeDetailsRequest;
import com.Hospital.api.modules.inpatient.dto.response.DischargeDetailsResponse;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;
import com.Hospital.api.modules.inpatient.dto.response.HospitalizationDetailResponse;
import com.Hospital.api.modules.inpatient.dto.response.InpatientPatientResponse;
import com.Hospital.api.modules.inpatient.dto.response.TreatmentMedicineResponse;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.inpatient.entity.Discharge;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.entity.HospitalizationDetail;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.inpatient.entity.TreatmentMedicine;
import com.Hospital.api.modules.inpatient.service.IDischargeServices;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import com.Hospital.api.modules.inpatient.service.IHospitalAdmissionServices;
import com.Hospital.api.modules.inpatient.service.IHospitalizationDetailServices;
import com.Hospital.api.modules.inpatient.service.IInpatientServices;
import com.Hospital.api.modules.organization.service.IMedicalServiceServices;
import com.Hospital.api.modules.examination.service.IMedicalTestServices;
import com.Hospital.api.modules.staff.service.INurseServices;
import com.Hospital.api.modules.payment.service.IPaymentServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionItemServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionServices;
import com.Hospital.api.modules.inpatient.service.ITreatmentMedicineServices;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalTestResponse;
import com.Hospital.api.modules.organization.dto.response.MedicalServiceResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.modules.schedule.repository.NurseScheduleRepository;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class InpatientServicesImpl implements IInpatientServices {
    private final NurseScheduleRepository nurseScheduleRepository;
    private final IHospitalAdmissionServices hospitalAdmissionServices;
    private final INurseServices nurseServices;
    private final IMedicalTestServices medicalTestServices;
    private final IMedicalServiceServices medicalServiceServices;
    private final IHospitalizationDetailServices hospitalizationDetailServices;
    private final IDoctorServices doctorServices;
    private final ITreatmentMedicineServices treatmentMedicineServices;
    private final IPaymentServices paymentServices;
    private final IDischargeServices dischargeServices;
    private final IPrescriptionServices prescriptionServices;
    private final IPrescriptionItemServices prescriptionItemServices;

    public InpatientServicesImpl(
            NurseScheduleRepository nurseScheduleRepository,
            IHospitalAdmissionServices hospitalAdmissionServices,
            INurseServices nurseServices,
            IMedicalTestServices medicalTestServices,
            IMedicalServiceServices medicalServiceServices,
            IHospitalizationDetailServices hospitalizationDetailServices,
            IDoctorServices doctorServices,
            ITreatmentMedicineServices treatmentMedicineServices,
            IPaymentServices paymentServices,
            IDischargeServices dischargeServices,
            IPrescriptionServices prescriptionServices,
            IPrescriptionItemServices prescriptionItemServices) {
        this.nurseScheduleRepository = nurseScheduleRepository;
        this.hospitalAdmissionServices = hospitalAdmissionServices;
        this.nurseServices = nurseServices;
        this.medicalTestServices = medicalTestServices;
        this.medicalServiceServices = medicalServiceServices;
        this.hospitalizationDetailServices = hospitalizationDetailServices;
        this.doctorServices = doctorServices;
        this.treatmentMedicineServices = treatmentMedicineServices;
        this.paymentServices = paymentServices;
        this.dischargeServices = dischargeServices;
        this.prescriptionServices = prescriptionServices;
        this.prescriptionItemServices = prescriptionItemServices;
    }

    @Override
    public List<RoomResponse> getTreatmentRoomBySchedule(String inpatientNurseAuthorization) {
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        Nurse nurse = nurseServices.getNurseByToken(inpatientNurseAuthorization);
        List<NurseSchedule> nurseSchedules = nurseScheduleRepository
                .findByNurseAndDateAndScheduleTypeAndDeletedIsFalse(
                        nurse,
                        today,
                        ScheduleType.INPATIENT_EXAMINATION
                );

        return nurseSchedules.stream()
                .map(NurseSchedule::getRoom)
                .distinct()
                .map(RoomResponse::from)
                .toList();
    }

    @Override
    public List<InpatientPatientResponse> getPatientsByRoom(int roomId,
                                                            String patientName) {
        List<HospitalAdmission> hospitalAdmissions = hospitalAdmissionServices
                .findByRoomAndStateAndDeletedIsFalse(
                        roomId,
                        HospitalAdmissionState.BEING_TREATED,
                        patientName
                );
        return hospitalAdmissions.stream()
                .map(InpatientPatientResponse::from)
                .toList();
    }

    @Override
    public boolean createInpatientMedicalTest(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            CreateMedicalTestRequest request
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        requireDischargeFeeNotPaid(hospitalAdmission);

        MedicalTest medicalTest = medicalTestServices
                .createMedicalTest(
                        request,
                        null,
                        hospitalAdmission
                );

        if (medicalTest == null) {
            throw new BadRequestException("Create medical test failed", 400);
        }
        return true;
    }

    @Override
    public PaginationResponse getInpatientMedicalTests(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            int serviceId,
            int page,
            int size
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );

        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(size, 1);
        Page<MedicalTest> medicalTests = medicalTestServices
                .getMedicalTestsByHospitalAdmission(
                        hospitalAdmission,
                        serviceId,
                        safePage,
                        safeLimit
                );

        return PaginationResponse.<DoctorMedicalTestResponse>builder()
                .totalItems((int) medicalTests.getTotalElements())
                .totalPages(medicalTests.getTotalPages())
                .page(safePage)
                .limit(safeLimit)
                .items(medicalTests.getContent().stream()
                        .map(DoctorMedicalTestResponse::from)
                        .toList()
                )
                .build();
    }

    @Override
    public boolean deleteInpatientMedicalTest(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UUID medicalTestId
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        requireDischargeFeeNotPaid(hospitalAdmission);

        medicalTestServices.deleteHospitalAdmissionMedicalTest(
                hospitalAdmission,
                medicalTestId
        );
        return true;
    }

    @Override
    public List<MedicalServiceResponse> getAllMedicalTestServices() {
        return medicalServiceServices.doctorGetAllMedicalTests();
    }

    @Override
    public HospitalizationDetail updateDailyHospitalAdmissionDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UpdateDailyHospitalAdmissionDetailsRequest request
    ) {
        Nurse nurse = nurseServices.getNurseByToken(inpatientNurseAuthorization);
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        nurse,
                        hospitalizationId
                );

        return hospitalizationDetailServices.updateDailyHospitalAdmissionDetails(
                nurse,
                hospitalAdmission,
                request
        );
    }

    @Override
    public HospitalizationDetail getDailyHospitalAdmissionDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    ) {
        if (date.isAfter(LocalDate.now(DateCommon.ZONE))) {
            throw new BadRequestException("Date cannot be in the future", 400);
        }

        Nurse nurse = nurseServices.getNurseByToken(inpatientNurseAuthorization);
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        nurse,
                        hospitalizationId
                );

        return hospitalizationDetailServices.getDailyHospitalAdmissionDetails(
                nurse,
                hospitalAdmission,
                date
        );
    }

    @Override
    public List<DoctorDetailsRequest> getDoctorsInDepartment(
            String inpatientNurseAuthorization
    ) {
        Nurse nurse = nurseServices.getNurseByToken(inpatientNurseAuthorization);
        Department department = nurse.getDepartment();
        if (department == null) {
            throw new BadRequestException("Nurse does not have department", 400);
        }

        List<Doctor> doctors = doctorServices
                .getDoctorsByDepartment(department);
        return doctors.stream()
                .map(DoctorDetailsRequest::from)
                .toList();
    }

    @Override
    public HospitalAdmissionResponse getGeneralInfoOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );

        return HospitalAdmissionResponse.from(hospitalAdmission);
    }

    @Override
    public List<TreatmentMedicineResponse> getMedicinesOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    ) {
        HospitalizationDetail hospitalizationDetail = getDailyHospitalAdmissionDetails(
                inpatientNurseAuthorization,
                hospitalizationId,
                date
        );

        if (hospitalizationDetail.getTreatmentMedicines().isEmpty()) {
            HospitalizationDetail yesterdayHospitalizationDetail = hospitalizationDetailServices
                    .getDailyHospitalAdmissionDetailsOrNull(
                            hospitalizationDetail.getNurse(),
                            hospitalizationDetail.getHospitalAdmission(),
                            date.minusDays(1)
                    );
            if (yesterdayHospitalizationDetail == null) {
                return List.of();
            }

            return toResponses(treatmentMedicineServices
                    .getTreatmentMedicinesByYesterdayHospitalizationDetail(
                            yesterdayHospitalizationDetail,
                            hospitalizationDetail
                    ));
        }

        return toResponses(treatmentMedicineServices
                .getTreatmentMedicinesByHospitalizationDetail(
                        hospitalizationDetail
                ));
    }

    @Override
    public List<TreatmentMedicineResponse> createTreatmentMedicine(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            CreateTreatmentMedicineRequest request
    ) {
        if (request.quantityPerTime().signum() <= 0)
            throw new BadRequestException("Quantity per time must be greater than 0", 400);

        HospitalizationDetail hospitalizationDetail = getDailyHospitalAdmissionDetails(
                inpatientNurseAuthorization,
                hospitalizationId,
                request.date()
        );
        requireDischargeFeeNotPaid(hospitalizationDetail.getHospitalAdmission());
        LocalDate hospitalizationDate = hospitalizationDetail.getHospitalizationDate();
        if (DateCommon.isNotTodayOrYesterday(hospitalizationDate)) {
            throw new BadRequestException("Cannot create treatment medicine of the day before yesterday", 400);
        }

        return toResponses(treatmentMedicineServices
                .createTreatmentMedicinesByHospitalizationDetail(
                        hospitalizationDetail,
                        request
                ));
    }

    // Once the discharge bill is paid, nothing more may be charged to the admission.
    private static void requireDischargeFeeNotPaid(HospitalAdmission hospitalAdmission) {
        if (Boolean.TRUE.equals(hospitalAdmission.getPaidDischargeFee())) {
            throw new BadRequestException("Hospital admission has been paid", 10012);
        }
    }

    private List<TreatmentMedicineResponse> toResponses(List<TreatmentMedicine> treatmentMedicines) {
        return treatmentMedicines.stream().map(TreatmentMedicineResponse::from).toList();
    }

    @Override
    public List<TreatmentMedicineResponse> deleteTreatmentMedicine(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UUID treatmentMedicineId,
            boolean deleteFromTomorrow
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        requireDischargeFeeNotPaid(hospitalAdmission);

        return treatmentMedicineServices
                .deleteTreatmentMedicine(
                        hospitalAdmission,
                        treatmentMedicineId,
                        deleteFromTomorrow
                )
                .stream()
                .map(TreatmentMedicineResponse::from)
                .toList();
    }

    @Override
    public List<DoctorMedicalTestResponse> getInpatientMedicalTestsByDate(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            LocalDate date
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );

        List<MedicalTest> medicalTests = medicalTestServices
                .getMedicalTestsByHospitalAdmissionAndDate(
                        hospitalAdmission,
                        date
                );

        return medicalTests.stream()
                .map(DoctorMedicalTestResponse::from)
                .toList();
    }

    @Override
    public HospitalizationDetailResponse convertHospitalizationDetailDTO(
            HospitalizationDetail hospitalizationDetail
    ) {
        return HospitalizationDetailResponse.from(hospitalizationDetail);
    }

    @Override
    public HospitalAdmissionInvoiceRequest getInvoicesOfHospitalAdmission(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        return getInvoicesOfHospitalAdmission(hospitalAdmission);
    }

    @Override
    public HospitalAdmissionInvoiceRequest getInvoicesOfHospitalAdmission(HospitalAdmission hospitalAdmission) {
        return paymentServices.getInvoicesOfHospitalAdmission(hospitalAdmission);
    }

    @Override
    public DischargeDetailsResponse getDischargeDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        Discharge discharge = dischargeServices
                .getDischargeByHospitalAdmission(hospitalAdmission);
        return DischargeDetailsResponse.from(discharge);
    }

    @Override
    public DischargeDetailsResponse updateDischargeDetails(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UpdateDischargeDetailsRequest request
    ) {
        Nurse inpatientNurse = nurseServices.getNurseByToken(inpatientNurseAuthorization);
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurse,
                        hospitalizationId
                );

        Discharge discharge = dischargeServices
                .updateDischargeDetails(
                        hospitalAdmission,
                        request,
                        inpatientNurse
                );
        return DischargeDetailsResponse.from(discharge);
    }

    @Override
    public boolean confirmDischarge(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    ) {
        return hospitalAdmissionServices.confirmDischarge(
                inpatientNurseAuthorization,
                hospitalizationId
        );
    }

    @Override
    public List<PrescriptionItemResponse> addDischargeMedicines(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            AddMedicineRequest request
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        requireDischargeFeeNotPaid(hospitalAdmission);

        Discharge discharge = dischargeServices
                .getDischargeByHospitalAdmission(hospitalAdmission);

        Prescription prescription = prescriptionServices
                .getPrescription(discharge);
        return prescriptionItemServices
                .addMedicineToPrescription(prescription, request);
    }

    @Override
    public List<PrescriptionItemResponse> getDischargeMedicines(
            String inpatientNurseAuthorization,
            UUID hospitalizationId
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );

        Discharge discharge = dischargeServices
                .getDischargeByHospitalAdmission(hospitalAdmission);

        Prescription prescription = prescriptionServices
                .getPrescription(discharge);
        return prescriptionItemServices
                .getMedicinesByPrescription(prescription);
    }

    @Override
    public List<PrescriptionItemResponse> deleteDischargeMedicine(
            String inpatientNurseAuthorization,
            UUID hospitalizationId,
            UUID prescriptionItemId
    ) {
        HospitalAdmission hospitalAdmission = hospitalAdmissionServices
                .checkNursePermissionForHospitalAdmission(
                        inpatientNurseAuthorization,
                        hospitalizationId
                );
        requireDischargeFeeNotPaid(hospitalAdmission);

        Discharge discharge = dischargeServices
                .getDischargeByHospitalAdmission(hospitalAdmission);

        Prescription prescription = prescriptionServices
                .getPrescription(discharge);

        return prescriptionItemServices
                .deleteMedicineFromPrescription(
                        prescription,
                        prescriptionItemId
                );
    }
}