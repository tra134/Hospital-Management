package com.Hospital.api.modules.examination.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.dto.request.NurseCreateBookingRequest;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.booking.service.IBookingServices;
import com.Hospital.api.modules.examination.constant.MedicalExamState;
import com.Hospital.api.modules.examination.dto.request.CreateMedicalTestRequest;
import com.Hospital.api.modules.examination.dto.request.NonPatientMedicalExamRequest;
import com.Hospital.api.modules.examination.dto.request.PatientMedicalExamRequest;
import com.Hospital.api.modules.examination.dto.request.UpdateMedicalRecordRequest;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.DoctorMedicalTestResponse;
import com.Hospital.api.modules.examination.dto.response.HistoryMedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalExaminationRecordItemResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordItemResponse;
import com.Hospital.api.modules.examination.dto.response.MedicalRecordResponse;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryMedicalRecord;
import com.Hospital.api.modules.examination.dto.response.PatientHistoryRecordDetails;
import com.Hospital.api.modules.examination.entity.Icd10Code;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.examination.entity.MedicalTest;
import com.Hospital.api.modules.examination.repository.MedicalExaminationRepository;
import com.Hospital.api.modules.examination.repository.MedicalTestRepository;
import com.Hospital.api.modules.examination.service.IMedicalExamServices;
import com.Hospital.api.modules.examination.service.IMedicalTestServices;
import com.Hospital.api.modules.followup.service.IFollowUpReminderServices;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import org.springframework.context.ApplicationEventPublisher;
import com.Hospital.api.modules.inpatient.constant.HospitalAdmissionState;
import com.Hospital.api.modules.inpatient.dto.request.HospitalAdmissionRequest;
import com.Hospital.api.modules.inpatient.dto.response.HospitalAdmissionResponse;
import com.Hospital.api.modules.inpatient.entity.HospitalAdmission;
import com.Hospital.api.modules.inpatient.repository.HospitalAdmissionRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.repository.PatientProfileRepository;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.pharmacy.dto.request.AddMedicineRequest;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemResponse;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionItemServices;
import com.Hospital.api.modules.pharmacy.service.IPrescriptionServices;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.service.IScheduleDoctorServices;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.service.IDoctorServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class MedicalExamServicesImpl implements IMedicalExamServices {
    private final IBookingServices bookingServices;
    private final BookingRepository bookingRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final MedicalTestRepository medicalTestRepository;
    private final MedicalExaminationRepository medicalExaminationRepository;
    private final IDoctorServices doctorServices;
    private final IPatientServices patientServices;
    private final IPatientProfileServices profileServices;
    private final IAccountServices accountServices;
    private final HospitalAdmissionRepository hospitalAdmissionRepository;
    private final IMedicalTestServices medicalTestServices;
    private final IPrescriptionServices prescriptionServices;
    private final IScheduleDoctorServices scheduleDoctorServices;
    private final IPrescriptionItemServices prescriptionItemServices;
    private final DiagnosisEnricher diagnosisEnricher;
    private final IFollowUpReminderServices followUpReminderServices;
    private final ApplicationEventPublisher eventPublisher;

    public MedicalExamServicesImpl(
            IBookingServices bookingServices,
            BookingRepository bookingRepository,
            PatientProfileRepository patientProfileRepository,
            MedicalTestRepository medicalTestRepository,
            MedicalExaminationRepository medicalExaminationRepository,
            IDoctorServices doctorServices,
            IPatientServices patientServices,
            IPatientProfileServices profileServices,
            IAccountServices accountServices,
            HospitalAdmissionRepository hospitalAdmissionRepository,
            IMedicalTestServices medicalTestServices,
            IPrescriptionServices prescriptionServices,
            IScheduleDoctorServices scheduleDoctorServices,
            IPrescriptionItemServices prescriptionItemServices,
            DiagnosisEnricher diagnosisEnricher,
            IFollowUpReminderServices followUpReminderServices,
            ApplicationEventPublisher eventPublisher
    ) {
        this.bookingServices = bookingServices;
        this.bookingRepository = bookingRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.medicalTestRepository = medicalTestRepository;
        this.medicalExaminationRepository = medicalExaminationRepository;
        this.doctorServices = doctorServices;
        this.patientServices = patientServices;
        this.profileServices = profileServices;
        this.accountServices = accountServices;
        this.hospitalAdmissionRepository = hospitalAdmissionRepository;
        this.medicalTestServices = medicalTestServices;
        this.prescriptionServices = prescriptionServices;
        this.scheduleDoctorServices = scheduleDoctorServices;
        this.prescriptionItemServices = prescriptionItemServices;
        this.diagnosisEnricher = diagnosisEnricher;
        this.followUpReminderServices = followUpReminderServices;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional
    public MedicalExaminationRecordItemResponse createNonPatientMedicalExamRecord(NonPatientMedicalExamRequest request) {
        Booking booking = bookingServices.bookingIsValid(request.bookingCode(), request.roomId());

        if (booking.getPatientProfile().getPatient() != null) {
            throw new StatusCodeException("Patient is registered", 411);
        }

        Optional<MedicalExaminationRecord> existing = medicalExaminationRepository
                .findByBooking_BookingCodeAndDeletedIsFalse(booking.getBookingCode());
        if (existing.isPresent()) {
            return MedicalExaminationRecordItemResponse.from(existing.get());
        }

        Patient patient = patientServices.createPatient(request.identityNumber(), booking.getPatientProfile());
        return MedicalExaminationRecordItemResponse.from(createMedicalExamRecord(booking, patient));
    }

    @Override
    @Transactional
    public MedicalExaminationRecordItemResponse createPatientMedicalExamRecord(PatientMedicalExamRequest request) {
        Booking booking = bookingServices.bookingIsValid(request.bookingCode(), request.roomId());

        if (booking.getPatientProfile().getPatient() == null) {
            throw new StatusCodeException("Patient is not registered", 411);
        }

        MedicalExaminationRecord record = medicalExaminationRepository
                .findByBooking_BookingCodeAndDeletedIsFalse(booking.getBookingCode())
                .orElseGet(() -> createMedicalExamRecord(booking, booking.getPatientProfile().getPatient()));
        return MedicalExaminationRecordItemResponse.from(record);
    }

    @Override
    @Transactional
    public MedicalRecordItemResponse counterNurseCreateBookingAndMedicalRecord(NurseCreateBookingRequest request) {
        Optional<Booking> existing = bookingRepository
                .nurseFindBooking(request.patientProfileId(), request.doctorScheduleId());
        if (existing.isPresent()) {
            return MedicalRecordItemResponse.from(existing.get());
        }

        Booking booking = bookingServices.counterNurseCreateBooking(request);
        createPatientMedicalExamRecord(new PatientMedicalExamRequest(
                booking.getBookingCode(),
                booking.getTimeSlot().getDoctorSchedule().getRoom().getRoomId()
        ));
        return MedicalRecordItemResponse.from(booking);
    }

    @Override
    @Transactional
    public MedicalExaminationRecordItemResponse acceptMedicalExamination(
            String authorization,
            UUID medicalExaminationId,
            UUID doctorScheduleId
    ) {
        // The doctor is read from the token once and passed down to both checks.
        Doctor doctor = doctorServices.getDoctorByToken(authorization);
        MedicalExaminationRecord record = doctorGetAnotherMedicalExamRecord(doctor, medicalExaminationId);
        requireNotDone(record);
        DoctorSchedule doctorSchedule = scheduleDoctorServices.doctorGetScheduleById(doctor, doctorScheduleId);

        if (!record.getDoctorSchedule().equals(doctorSchedule)) {
            record.setPreviousDoctorScheduleId(record.getDoctorSchedule().getDoctorScheduleId());
            record.setDoctorSchedule(doctorSchedule);
        }
        return MedicalExaminationRecordItemResponse.from(updateState(record, MedicalExamState.PROCESSING));
    }

    @Override
    public DoctorMedicalRecordResponse doctorGetMedicalExamination(String authorization, UUID medicalExaminationId) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        return DoctorMedicalRecordResponse.from(record, findHistory(record));
    }

    @Override
    @Transactional
    public List<DoctorMedicalTestResponse> doctorCreateMedicalTest(
            String authorization,
            UUID medicalExaminationId,
            CreateMedicalTestRequest request
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        requireNotDone(record);
        medicalTestServices.createMedicalTest(request, record, null);

        return medicalTestRepository.findByMedicalExaminationRecordAndDeletedIsFalse(record).stream()
                .map(DoctorMedicalTestResponse::from)
                .toList();
    }

    @Override
    public List<DoctorMedicalTestResponse> doctorGetMedicalTests(String authorization, UUID medicalExaminationId) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        return medicalTestRepository.findByMedicalExaminationRecordAndDeletedIsFalse(record).stream()
                .map(DoctorMedicalTestResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public List<DoctorMedicalTestResponse> doctorDeleteMedicalTest(
            String authorization,
            UUID medicalExaminationId,
            UUID medicalTestId
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        requireNotDone(record);

        MedicalTest medicalTest = medicalTestRepository.findById(medicalTestId)
                .orElseThrow(() -> new NotFoundException("Medical Test not found"));
        // The test must belong to the record the doctor is working on.
        if (medicalTest.getMedicalExaminationRecord() == null
                || !medicalTest.getMedicalExaminationRecord().equals(record)) {
            throw new BadRequestException("Medical Test does not belong to this medical record");
        }

        Transaction transaction = medicalTest.getTransaction();
        if (transaction != null && transaction.getStatus() == TransactionStatus.SUCCESS) {
            throw new BadRequestException("Medical Test has been paid");
        }
        medicalTest.setDeleted(true);
        medicalTestRepository.save(medicalTest);

        return medicalTestRepository.findByMedicalExaminationRecordAndDeletedIsFalse(record).stream()
                .map(DoctorMedicalTestResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public DoctorMedicalRecordResponse doctorUpdateMedicalRecord(
            String authorization,
            UUID medicalExaminationId,
            UpdateMedicalRecordRequest request
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);

        if (request.dateOfReExamination() != null
                && request.dateOfReExamination().isBefore(LocalDate.now(DateCommon.ZONE))) {
            throw new BadRequestException("Re-examination date is invalid");
        }

        Icd10Code icd10 = diagnosisEnricher.enrich(request.icd10Code(), request.diagnosis());

        record.setSymptom(request.symptom());
        record.setDiagnosis(request.diagnosis());
        record.setIcd10(icd10);
        record.setReExaminationDate(request.dateOfReExamination());
        medicalExaminationRepository.save(record);
        followUpReminderServices.syncFromMedicalRecord(record);

        return DoctorMedicalRecordResponse.from(record, findHistory(record));
    }

    @Override
    @Transactional
    public List<PrescriptionItemResponse> doctorAddMedicine(
            String authorization,
            UUID medicalExaminationId,
            AddMedicineRequest request
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        requireNotDone(record);
        Prescription prescription = prescriptionServices.getPrescription(record);
        return prescriptionItemServices.addMedicineToPrescription(prescription, request);
    }

    @Override
    public List<PrescriptionItemResponse> doctorGetMedicines(String authorization, UUID medicalExaminationId) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        Prescription prescription = record.getPrescription();
        if (prescription == null) {
            return new ArrayList<>();
        }
        return prescriptionItemServices.getMedicinesByPrescription(prescription);
    }

    @Override
    @Transactional
    public List<PrescriptionItemResponse> doctorDeleteMedicine(
            String authorization,
            UUID medicalExaminationId,
            UUID prescriptionItemId
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        requireNotDone(record);
        Prescription prescription = record.getPrescription();
        if (prescription == null) {
            return new ArrayList<>();
        }
        return prescriptionItemServices.deleteMedicineFromPrescription(prescription, prescriptionItemId);
    }

    @Override
    public HistoryMedicalRecordResponse doctorGetHistoryMedicalExamination(
            String authorization,
            UUID medicalExaminationId,
            UUID historyId
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        MedicalExaminationRecord history = medicalExaminationRepository.findById(historyId)
                .orElseThrow(() -> new NotFoundException("History not found"));

        // Same rule as the list: any department, but only the patient's finished records.
        if (history.isDeleted() || history.getState() != MedicalExamState.DONE
                || history.getPatient() == null || !history.getPatient().equals(record.getPatient())) {
            throw new BadRequestException("History is deleted, not finished or not belong to this patient");
        }
        return HistoryMedicalRecordResponse.from(history);
    }

    @Override
    @Transactional
    public MedicalExaminationRecordItemResponse completeMedicalExamination(
            String authorization,
            UUID medicalExaminationId
    ) {
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);
        if (record.getState() != MedicalExamState.PROCESSING) {
            throw new BadRequestException("Only a medical examination in progress can be completed");
        }
        MedicalExaminationRecord done = updateState(record, MedicalExamState.DONE);
        publishPrescriptionReady(done);
        return MedicalExaminationRecordItemResponse.from(done);
    }

    // A finished visit with medicine on it is waiting at the pharmacy and at the cashier.
    private void publishPrescriptionReady(MedicalExaminationRecord record) {
        Prescription prescription = record.getPrescription();
        if (prescription == null || prescription.getPrescriptionItems() == null
                || prescription.getPrescriptionItems().stream().allMatch(item -> item.isDeleted())) {
            return;
        }
        String patient = record.getPatientProfile() == null ? "Bệnh nhân" : record.getPatientProfile().getFullName();
        String content = "Đơn thuốc " + prescription.getPrescriptionCode() + " của " + patient;
        eventPublisher.publishEvent(StaffNotificationEvent.toRole(StaffNotificationRole.PHARMACIST, null,
                StaffNotificationType.PRESCRIPTION_READY, "Đơn thuốc chờ cấp", content, "PRESCRIPTION",
                prescription.getPrescriptionId()));
        eventPublisher.publishEvent(StaffNotificationEvent.toRole(StaffNotificationRole.CASHIER, null,
                StaffNotificationType.PAYMENT_REQUIRED, "Cần thu tiền thuốc", content, "PRESCRIPTION",
                prescription.getPrescriptionId()));
    }

    @Override
    public List<PatientHistoryMedicalRecord> patientGetMedicalRecords(String authorization) {
        Account account = accountServices.findAccountByToken(authorization);

        List<PatientHistoryMedicalRecord> result = new ArrayList<>();
        for (PatientProfile profile : account.getPatientProfile()) {
            if (profile.isDeleted()) {
                continue;
            }
            List<MedicalExaminationRecord> records = medicalExaminationRepository
                    .findByPatientProfileAndDeletedIsFalseAndStateOrderByDoctorSchedule_CreatedDateDesc(
                            profile, MedicalExamState.DONE, PageRequest.of(0, 5))
                    .toList();
            result.add(PatientHistoryMedicalRecord.from(profile.getFullName(), records));
        }
        return result;
    }

    @Override
    public PaginationResponse<PatientHistoryMedicalRecord> patientGetMedicalRecordsByProfile(
            String authorization,
            UUID patientProfileId,
            int page,
            int limit
    ) {
        PatientProfile profile = profileServices.getPatientProfileById(authorization, patientProfileId);
        Pageable pageable = PageRequest.of(page, limit);

        Page<MedicalExaminationRecord> recordPage = medicalExaminationRepository
                .findByPatientProfileAndDeletedIsFalseAndStateOrderByDoctorSchedule_CreatedDateDesc(
                        profile, MedicalExamState.DONE, pageable);

        return PaginationResponse.<PatientHistoryMedicalRecord>builder()
                .page(page)
                .limit(limit)
                .totalPages(recordPage.getTotalPages())
                .totalItems((int) recordPage.getTotalElements())
                .items(List.of(PatientHistoryMedicalRecord.from(profile.getFullName(), recordPage.getContent())))
                .build();
    }

    @Override
    public PatientHistoryRecordDetails patientGetMedicalRecordDetails(String authorization, UUID medicalRecordId) {
        Account account = accountServices.findAccountByToken(authorization);
        MedicalExaminationRecord record = medicalExaminationRepository.findById(medicalRecordId)
                .orElseThrow(() -> new NotFoundException("Medical Examination Record not found"));

        Account owner = record.getPatientProfile().getAccount();
        if (record.isDeleted() || owner == null || !owner.getUserId().equals(account.getUserId())) {
            throw new BadRequestException("Medical Examination Record is deleted or not belong to this patient");
        }
        return PatientHistoryRecordDetails.from(record);
    }

    @Override
    @Transactional
    public HospitalAdmissionResponse doctorHospitalAdmission(
            String authorization,
            UUID medicalExaminationId,
            HospitalAdmissionRequest request
    ) {
        Doctor doctor = doctorServices.getDoctorByToken(authorization);
        MedicalExaminationRecord record = doctorGetMedicalExamRecord(authorization, medicalExaminationId);

        HospitalAdmission hospitalAdmission = record.getHospitalAdmission();
        if (hospitalAdmission == null) {
            hospitalAdmission = new HospitalAdmission();
            hospitalAdmission.setMedicalExaminationRecord(record);
        } else if (hospitalAdmission.getState() != HospitalAdmissionState.WAITING_FOR_PAYMENT) {
            throw new BadRequestException("Hospital Admission cannot be updated");
        }

        Icd10Code icd10 = diagnosisEnricher.enrich(request.icd10Code(), request.diagnosis());

        requireNoOtherOpenAdmission(record, hospitalAdmission);

        hospitalAdmission.setDoctor(doctor);
        hospitalAdmission.setDoctorName(doctor.getFullName());
        hospitalAdmission.setPatientProfile(record.getPatientProfile());
        hospitalAdmission.setDepartment(doctor.getDepartment());
        hospitalAdmission.setAdmissionDate(request.admissionDate());
        hospitalAdmission.setSymptom(request.symptom());
        hospitalAdmission.setDiagnosis(request.diagnosis());
        hospitalAdmission.setIcd10(icd10);
        hospitalAdmission.setHistoryOfAllergy(request.historyOfAllergy());
        hospitalAdmission.setUnderlyingDisease(request.underlyingDisease());
        hospitalAdmissionRepository.save(hospitalAdmission);

        record.setSymptom(request.symptom());
        record.setDiagnosis(request.diagnosis());
        record.setIcd10(icd10);
        medicalExaminationRepository.save(record);

        eventPublisher.publishEvent(StaffNotificationEvent.toRole(StaffNotificationRole.CASHIER, null,
                StaffNotificationType.PAYMENT_REQUIRED, "Cần thu tạm ứng nhập viện",
                record.getPatientProfile().getFullName() + " - " + hospitalAdmission.getHospitalAdmissionCode(),
                "HOSPITAL_ADMISSION", hospitalAdmission.getHospitalAdmissionId()));
        return HospitalAdmissionResponse.from(hospitalAdmission);
    }

    /**
     * A patient can have only one open (not yet discharged) hospital admission. It is checked by
     * the profile and by the patient behind it, because one patient can own several profiles.
     * The rows are locked first, so two requests for the same patient cannot both pass the check.
     */
    private void requireNoOtherOpenAdmission(MedicalExaminationRecord record, HospitalAdmission current) {
        PatientProfile profile = record.getPatientProfile();
        Patient patient = profile.getPatient() != null ? profile.getPatient() : record.getPatient();
        if (patient != null) {
            hospitalAdmissionRepository.lockPatient(patient.getPatientId());
        }
        hospitalAdmissionRepository.lockPatientProfile(profile.getPatientProfileId());

        UUID currentId = current.getHospitalAdmissionId() != null ? current.getHospitalAdmissionId() : new UUID(0, 0);
        boolean open = hospitalAdmissionRepository.countOpenByPatientProfile(profile, currentId) > 0
                || (patient != null && hospitalAdmissionRepository.countOpenByPatient(patient, currentId) > 0);
        if (open) {
            throw new BadRequestException("The patient already has an open hospital admission", 10074);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<MedicalRecordResponse> getMedicalRecordsByPatientProfile(UUID patientProfileId) {
        PatientProfile profile = patientProfileRepository.findById(patientProfileId)
                .orElseThrow(() -> new NotFoundException("Patient Profile not found"));

        return profile.getMedicalExaminationRecords().stream()
                .map(record -> MedicalRecordResponse.from(record, null))
                .toList();
    }

    // The patient's finished visits in every department, newest first, without the record itself.
    private List<MedicalExaminationRecord> findHistory(MedicalExaminationRecord record) {
        return medicalExaminationRepository
                .findByPatientAndDeletedIsFalseAndStateAndMedicalExaminationRecordIdNotOrderByDoctorSchedule_DateDesc(
                        record.getPatient(), MedicalExamState.DONE, record.getMedicalExaminationRecordId());
    }

    private static void requireNotDone(MedicalExaminationRecord record) {
        if (record.getState() == MedicalExamState.DONE) {
            throw new BadRequestException("Medical Examination Record is done");
        }
    }

    private MedicalExaminationRecord updateState(MedicalExaminationRecord record, MedicalExamState state) {
        record.setState(state);
        return medicalExaminationRepository.save(record);
    }

    private MedicalExaminationRecord doctorGetMedicalExamRecord(String authorization, UUID medicalExaminationId) {
        Doctor doctor = doctorServices.getDoctorByToken(authorization);
        MedicalExaminationRecord record = findRecord(medicalExaminationId);

        if (!record.getDoctorSchedule().getDoctor().getStaffId().equals(doctor.getStaffId())) {
            throw new BadRequestException("You are not the doctor of this medical examination record");
        }
        return record;
    }

    private MedicalExaminationRecord doctorGetAnotherMedicalExamRecord(Doctor doctor, UUID medicalExaminationId) {
        MedicalExaminationRecord record = findRecord(medicalExaminationId);

        if (!record.getDoctorSchedule().getDoctor().getDepartment().equals(doctor.getDepartment())) {
            throw new BadRequestException("Department is not match");
        }

        // A record can be taken over only on the day of its schedule or the day after.
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        LocalDate scheduleDate = record.getDoctorSchedule().getDate();
        if (scheduleDate.isBefore(today.minusDays(1)) || scheduleDate.isAfter(today)) {
            throw new BadRequestException("Medical Examination Record is not in today or yesterday");
        }
        return record;
    }

    private MedicalExaminationRecord findRecord(UUID medicalExaminationId) {
        MedicalExaminationRecord record = medicalExaminationRepository.findById(medicalExaminationId)
                .orElseThrow(() -> new NotFoundException("Medical Examination Record not found"));
        if (record.isDeleted()) {
            throw new BadRequestException("Medical Examination Record is deleted");
        }
        return record;
    }

    private MedicalExaminationRecord createMedicalExamRecord(Booking booking, Patient patient) {
        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setPatient(patient);
        record.setBooking(booking);
        record.setPatientProfile(booking.getPatientProfile());
        record.setDoctorSchedule(booking.getTimeSlot().getDoctorSchedule());
        medicalExaminationRepository.save(record);

        booking.setMedicalExaminationRecord(record);
        bookingRepository.save(booking);
        return record;
    }
}
