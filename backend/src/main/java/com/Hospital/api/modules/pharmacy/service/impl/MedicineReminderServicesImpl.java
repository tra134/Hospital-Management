package com.Hospital.api.modules.pharmacy.service.impl;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.patient.service.IPatientProfileServices;
import com.Hospital.api.modules.pharmacy.constant.MedicineUnit;
import com.Hospital.api.modules.pharmacy.dto.request.MedicineReminderDetailsRequest;
import com.Hospital.api.modules.pharmacy.dto.request.MedicineReminderRequest;
import com.Hospital.api.modules.pharmacy.dto.response.MedicineDetailsIndexTime;
import com.Hospital.api.modules.pharmacy.dto.response.MedicineReminderDetailsResponse;
import com.Hospital.api.modules.pharmacy.dto.response.MedicineReminderHistoryResponse;
import com.Hospital.api.modules.pharmacy.dto.response.MedicineReminderResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionDetailForReminderResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionItemForReminderResponse;
import com.Hospital.api.modules.pharmacy.dto.response.PrescriptionResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminderDetail;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.pharmacy.repository.MedicineReminderDetailRepository;
import com.Hospital.api.modules.pharmacy.repository.MedicineReminderRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionItemRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.Hospital.api.modules.pharmacy.service.IMedicineReminderServices;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicineReminderServicesImpl implements IMedicineReminderServices {

    private static final DateTimeFormatter NOTIFICATION_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter INDEX_TIME = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final float AMOUNT_TOLERANCE = 0.0001f;

    private final IAccountServices accountServices;
    private final IFirebaseServices firebaseServices;
    private final IPatientProfileServices patientProfileServices;
    private final MedicineReminderRepository medicineReminderRepository;
    private final MedicineReminderDetailRepository medicineReminderDetailRepository;
    private final PrescriptionItemRepository prescriptionItemRepository;
    private final PrescriptionRepository prescriptionRepository;

    @Override
    @Transactional
    public MedicineReminder patientCreateMedicineReminder(String token, MedicineReminderRequest request) {
        validateRequest(request);
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        if (request.startDate().isBefore(today)) {
            throw new BadRequestException("Start date must be greater than or equal to today", 10029);
        }

        Account account = accountServices.findAccountByToken(token);
        PatientProfile patientProfile = patientProfileServices.getPatientProfileById(
                token,
                request.patientProfileId()
        );

        PrescriptionItem prescriptionItem = prescriptionItemRepository.findById(request.prescriptionItemId())
                .orElseThrow(() -> new NotFoundException("Prescription item not found", 10024));

        if (!isOwnedBy(prescriptionItem, patientProfile)) {
            throw new NotFoundException("Prescription item not found", 10024);
        }

        Medicine medicine = prescriptionItem.getMedicine();
        if (medicine == null) {
            throw new NotFoundException("Prescription item not found", 10024);
        }

        // Replace any active reminder of the same prescription item
        List<MedicineReminder> existing = medicineReminderRepository
                .findByPatientProfileAndPrescriptionItemAndDeletedIsFalseOrderByCreatedAtDesc(
                        patientProfile,
                        prescriptionItem
                );
        for (MedicineReminder old : existing) {
            softDeleteReminder(old);
        }

        MedicineReminder medicineReminder = new MedicineReminder();
        medicineReminder.setPatientProfile(patientProfile);
        medicineReminder.setStartDate(request.startDate());
        medicineReminder.setAmount(request.amount());
        medicineReminder.setRemainingAmount(request.amount());
        medicineReminder.setPrescriptionItem(prescriptionItem);
        medicineReminderRepository.save(medicineReminder);

        LocalDate endDate = generateDetails(
                medicineReminder,
                request.startDate(),
                request.amount(),
                request.details(),
                medicine.getMedicineName(),
                medicine.getUnit(),
                patientProfile.getFullName(),
                account
        );

        medicineReminder.setEndDate(endDate);
        medicineReminderRepository.save(medicineReminder);

        return medicineReminder;
    }

    @Override
    @Transactional
    public MedicineReminder patientUpdateMedicineReminder(String token, UUID reminderId, MedicineReminderRequest request) {
        validateRequest(request);
        Account account = accountServices.findAccountByToken(token);
        MedicineReminder medicineReminder = medicineReminderRepository
                .findByAccountAndId(account, reminderId)
                .orElseThrow(() -> new NotFoundException("Medicine reminder not found", 10027));

        LocalDate today = LocalDate.now(DateCommon.ZONE);
        // A reminder can still be updated on its last day
        if (medicineReminder.isDeleted() || medicineReminder.getEndDate().isBefore(today)) {
            throw new NotFoundException("Medicine reminder not found", 10027);
        }

        List<MedicineReminderDetail> currentDetails = medicineReminderDetailRepository
                .findByMedicineReminderId(medicineReminder.getMedicineReminderId());

        boolean sameDateAndAmount = medicineReminder.getStartDate().equals(request.startDate())
                && Float.compare(medicineReminder.getAmount(), request.amount()) == 0;

        if (sameDateAndAmount && sameDoseTotal(currentDetails, request.details())) {
            // Only the times (and equal-total per-dose amounts) change
            Map<Integer, MedicineReminderDetailsRequest> byIndex = new HashMap<>();
            for (MedicineReminderDetailsRequest detail : request.details()) {
                byIndex.put(detail.index(), detail);
            }
            for (MedicineReminderDetail current : currentDetails) {
                MedicineReminderDetailsRequest detail = byIndex.get(indexOf(current));
                current.setReminderTime(current.getReminderTime().toLocalDate()
                        .atTime(detail.hour(), detail.minute()));
                current.setAmount(detail.amount());
            }
            medicineReminderDetailRepository.saveAll(currentDetails);
        } else {
            if (request.startDate().isBefore(today)) {
                throw new BadRequestException("Start date must be greater than or equal to today", 10029);
            }

            softDeleteDetails(currentDetails);

            PrescriptionItem prescriptionItem = medicineReminder.getPrescriptionItem();
            Medicine medicine = prescriptionItem.getMedicine();
            PatientProfile patientProfile = medicineReminder.getPatientProfile();

            medicineReminder.setStartDate(request.startDate());
            medicineReminder.setAmount(request.amount());
            medicineReminder.setRemainingAmount(request.amount());
            medicineReminder.setListMedicineReminderDetail(new ArrayList<>());
            medicineReminderRepository.save(medicineReminder);

            LocalDate endDate = generateDetails(
                    medicineReminder,
                    request.startDate(),
                    request.amount(),
                    request.details(),
                    medicine.getMedicineName(),
                    medicine.getUnit(),
                    patientProfile.getFullName(),
                    account
            );

            medicineReminder.setEndDate(endDate);
            medicineReminderRepository.save(medicineReminder);
        }

        return medicineReminder;
    }

    @Override
    @Transactional
    public List<MedicineReminderResponse> patientGetMedicineReminders(String token, LocalDate date) {
        Account account = accountServices.findAccountByToken(token);

        List<MedicineReminderDetail> details = medicineReminderDetailRepository
                .findByAccountAndReminderTimeBetween(
                        account,
                        date.atStartOfDay(),
                        date.plusDays(1).atStartOfDay()
                );

        return details.stream().map(MedicineReminderResponse::from).toList();
    }

    @Override
    @Transactional
    public void checkAndSendMedicineReminder() {
        LocalDateTime now = LocalDateTime.now(DateCommon.ZONE);

        // Details not yet received are picked up again on the next run (retry)
        List<MedicineReminderDetail> details = medicineReminderDetailRepository
                .findPendingForNotification(now.minusHours(24), now.plusMinutes(10));

        for (MedicineReminderDetail detail : details) {
            try {
                String title = "Nhắc nhở uống thuốc";
                String message = detail.getFullName()
                        + ", đã đến giờ uống thuốc "
                        + detail.getMedicineName() + " vào lúc "
                        + NOTIFICATION_TIME.format(detail.getReminderTime());

                Map<String, String> data = Map.of(
                        "title", title,
                        "body", message,
                        "action", "reminder",
                        "value", "",
                        "notificationId", detail.getMedicineReminderDetailId().toString(),
                        "confirmId", detail.getConfirmationId().toString(),
                        "channelId", "reminder"
                );

                firebaseServices.sendNotificationToAccount(detail.getAccount(), data);
            } catch (Exception e) {
                log.warn("Could not send medicine reminder {}", detail.getMedicineReminderDetailId(), e);
            }
        }
    }

    @Override
    @Transactional
    public boolean confirmReceivedMedicineReminder(UUID reminderId, UUID confirmId) {
        MedicineReminderDetail detail = medicineReminderDetailRepository
                .findByIdAndDeletedFalse(reminderId)
                .orElseThrow(() -> new NotFoundException("Medicine reminder detail not found", 10025));

        if (!detail.getConfirmationId().equals(confirmId)) {
            throw new NotFoundException("Medicine reminder detail not found", 10025);
        }

        detail.setReceived(true);
        medicineReminderDetailRepository.save(detail);
        return true;
    }

    @Override
    @Transactional
    public List<PrescriptionResponse> searchPrescription(
            String token,
            UUID patientProfileId,
            LocalDate fromDate,
            LocalDate toDate
    ) {
        if (fromDate.isAfter(toDate)) {
            throw new BadRequestException("From date must be before or equal to to date");
        }

        PatientProfile patientProfile = patientProfileServices.getPatientProfileById(token, patientProfileId);
        Instant from = fromDate.atStartOfDay(DateCommon.ZONE).toInstant();
        Instant toExclusive = toDate.plusDays(1).atStartOfDay(DateCommon.ZONE).toInstant();

        return prescriptionRepository
                .findByPatientProfileAndDateBetween(patientProfile, from, toExclusive)
                .stream()
                .map(PrescriptionResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public PrescriptionDetailForReminderResponse getReminderPrescription(
            String token,
            UUID prescriptionId,
            UUID patientProfileId
    ) {
        PatientProfile patientProfile = patientProfileServices.getPatientProfileById(token, patientProfileId);

        Prescription prescription = prescriptionRepository
                .findByPatientProfileAndPrescriptionId(patientProfile, prescriptionId)
                .orElseThrow(() -> new NotFoundException("Prescription not found", 10026));

        List<PrescriptionItemForReminderResponse> reminded = new ArrayList<>();
        List<PrescriptionItemForReminderResponse> notReminded = new ArrayList<>();

        for (PrescriptionItem item : prescription.getPrescriptionItems()) {
            if (item.isDeleted()) {
                continue;
            }

            List<MedicineReminder> reminders = medicineReminderRepository
                    .findByPatientProfileAndPrescriptionItemAndDeletedIsFalseOrderByCreatedAtDesc(
                            patientProfile,
                            item
                    );

            if (reminders.isEmpty()) {
                notReminded.add(PrescriptionItemForReminderResponse.from(item, null));
            } else {
                MedicineReminder reminder = reminders.get(0);
                reminded.add(PrescriptionItemForReminderResponse.from(
                        item,
                        MedicineReminderDetailsResponse.from(reminder, buildIndexTimes(reminder))
                ));
            }
        }

        return new PrescriptionDetailForReminderResponse(
                PrescriptionDetailForReminderResponse.PrescriptionInfo.from(prescription),
                reminded,
                notReminded
        );
    }

    @Override
    @Transactional
    public boolean deleteMedicineReminderDetails(
            String token,
            UUID medicineReminderId,
            UUID medicineReminderDetailId,
            String type
    ) {
        Account account = accountServices.findAccountByToken(token);
        MedicineReminderDetail detail = medicineReminderDetailRepository
                .findByReminderAndId(medicineReminderId, medicineReminderDetailId, account)
                .orElseThrow(() -> new NotFoundException("Medicine reminder detail not found", 10025));

        MedicineReminder reminder = detail.getMedicineReminder();

        // Give back the amount of a dose that was marked as used
        if (detail.isUsed()) {
            reminder.setRemainingAmount(reminder.getRemainingAmount() + detail.getAmount());
            medicineReminderRepository.save(reminder);
        }

        if ("ignore".equals(type)) {
            detail.setUsed(false);
            detail.setIgnore(!detail.isIgnore());
        } else {
            detail.setUsed(!detail.isUsed());
            detail.setIgnore(false);

            if (detail.isUsed()) {
                reminder.setRemainingAmount(reminder.getRemainingAmount() - detail.getAmount());
                medicineReminderRepository.save(reminder);
            }
        }

        medicineReminderDetailRepository.save(detail);
        return true;
    }

    @Override
    @Transactional
    public boolean deleteMedicineReminder(String token, UUID medicineReminderId) {
        Account account = accountServices.findAccountByToken(token);
        MedicineReminder reminder = medicineReminderRepository
                .findByAccountAndId(account, medicineReminderId)
                .orElseThrow(() -> new NotFoundException("Medicine reminder not found", 10027));

        softDeleteReminder(reminder);
        return true;
    }

    @Override
    @Transactional
    public List<PrescriptionResponse> searchPrescriptionByCode(
            String token,
            UUID patientProfileId,
            String prescriptionCode
    ) {
        PatientProfile patientProfile = patientProfileServices.getPatientProfileById(token, patientProfileId);
        List<Prescription> prescriptions = prescriptionRepository
                .findByPatientProfileAndPrescriptionCode(patientProfile, prescriptionCode);

        if (prescriptions.isEmpty()) {
            throw new NotFoundException("Prescription not found", 10026);
        }

        return List.of(PrescriptionResponse.from(prescriptions.get(0)));
    }

    @Override
    @Transactional
    public List<MedicineReminderHistoryResponse> getMedicineReminderHistory(String token) {
        Account account = accountServices.findAccountByToken(token);
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        List<MedicineReminderHistoryResponse> result = new ArrayList<>();

        for (PatientProfile patientProfile : account.getPatientProfile()) {
            if (patientProfile.isDeleted()) {
                continue;
            }

            List<MedicineReminder> ended = medicineReminderRepository.findEndedOrDeleted(patientProfile, today);
            List<MedicineReminder> active = medicineReminderRepository.findActive(patientProfile, today);

            if (ended.isEmpty() && active.isEmpty()) {
                continue;
            }

            List<PrescriptionItemForReminderResponse> using = new ArrayList<>();
            List<PrescriptionItemForReminderResponse> used = new ArrayList<>();

            // A replaced reminder stays as a soft-deleted row, so list each medicine once
            Set<UUID> listedItems = new HashSet<>();
            for (MedicineReminder reminder : active) {
                listedItems.add(reminder.getPrescriptionItem().getPrescriptionItemId());
            }

            for (MedicineReminder reminder : ended) {
                PrescriptionItem item = reminder.getPrescriptionItem();
                if (item == null || item.isDeleted() || !listedItems.add(item.getPrescriptionItemId())) {
                    continue;
                }
                used.add(PrescriptionItemForReminderResponse.from(item, null));
            }

            for (MedicineReminder reminder : active) {
                PrescriptionItem item = reminder.getPrescriptionItem();
                using.add(PrescriptionItemForReminderResponse.from(
                        item,
                        MedicineReminderDetailsResponse.from(reminder, buildIndexTimes(reminder))
                ));
            }

            result.add(new MedicineReminderHistoryResponse(
                    patientProfile.getPatientProfileId().toString(),
                    patientProfile.getFullName(),
                    using,
                    used
            ));
        }

        return result;
    }

    // ---------------------------------------------------------------- helpers

    private void validateRequest(MedicineReminderRequest request) {
        List<MedicineReminderDetailsRequest> details = request.details();
        if (details == null || details.isEmpty()) {
            throw new BadRequestException("Reminder details cannot be empty");
        }
        for (MedicineReminderDetailsRequest detail : details) {
            if (detail == null || !(detail.amount() > 0)) {
                throw new BadRequestException("Amount of each dose must be greater than 0");
            }
        }
        if (!(request.amount() > 0)) {
            throw new BadRequestException("Amount must be greater than 0");
        }
    }

    private boolean isOwnedBy(PrescriptionItem item, PatientProfile patientProfile) {
        Prescription prescription = item.getPrescription();
        if (prescription == null) {
            return false;
        }
        // A discharge-only prescription has no examination record
        MedicalExaminationRecord record = prescription.getMedicalExaminationRecord();
        if (record == null || record.getPatientProfile() == null) {
            return false;
        }
        return record.getPatientProfile().getPatientProfileId().equals(patientProfile.getPatientProfileId());
    }

    private int indexOf(MedicineReminderDetail detail) {
        return detail.getReminderIndex() == null ? 0 : detail.getReminderIndex();
    }

    /**
     * True when the request has the same dose indexes as the stored details and the
     * per-dose amounts add up to the same total as before.
     */
    private boolean sameDoseTotal(
            List<MedicineReminderDetail> currentDetails,
            List<MedicineReminderDetailsRequest> requested
    ) {
        Map<Integer, Float> before = new HashMap<>();
        for (MedicineReminderDetail detail : currentDetails) {
            before.putIfAbsent(indexOf(detail), detail.getAmount());
        }
        Map<Integer, Float> after = new HashMap<>();
        for (MedicineReminderDetailsRequest detail : requested) {
            after.put(detail.index(), detail.amount());
        }
        if (!before.keySet().equals(after.keySet())) {
            return false;
        }
        float totalBefore = 0;
        for (float value : before.values()) {
            totalBefore += value;
        }
        float totalAfter = 0;
        for (float value : after.values()) {
            totalAfter += value;
        }
        return Math.abs(totalBefore - totalAfter) < AMOUNT_TOLERANCE;
    }

    /** Creates the dose rows day after day until the amount is used up and returns the last day. */
    private LocalDate generateDetails(
            MedicineReminder reminder,
            LocalDate startDate,
            float amount,
            List<MedicineReminderDetailsRequest> requested,
            String medicineName,
            MedicineUnit medicineUnit,
            String fullName,
            Account account
    ) {
        List<MedicineReminderDetail> toSave = new ArrayList<>();
        LocalDate day = startDate;
        LocalDate lastDay = startDate;
        float left = amount;

        // validateRequest guarantees positive doses, so every pass lowers "left"
        while (left > 0) {
            lastDay = day;
            int index = 0;
            for (MedicineReminderDetailsRequest dose : requested) {
                if (left <= 0) {
                    break;
                }

                MedicineReminderDetail detail = new MedicineReminderDetail();
                detail.setMedicineReminder(reminder);
                detail.setReminderTime(day.atTime(dose.hour(), dose.minute()));
                detail.setAmount(dose.amount());
                detail.setUsed(false);
                detail.setReminderIndex(index++);
                detail.setMedicineName(medicineName);
                detail.setMedicineUnit(medicineUnit);
                detail.setFullName(fullName);
                detail.setAccount(account);
                toSave.add(detail);

                left -= dose.amount();
            }
            day = day.plusDays(1);
        }

        medicineReminderDetailRepository.saveAll(toSave);
        return lastDay;
    }

    private void softDeleteReminder(MedicineReminder reminder) {
        reminder.setDeleted(true);
        medicineReminderRepository.save(reminder);
        softDeleteDetails(medicineReminderDetailRepository.findByMedicineReminderId(reminder.getMedicineReminderId()));
    }

    private void softDeleteDetails(List<MedicineReminderDetail> details) {
        for (MedicineReminderDetail detail : details) {
            detail.setDeleted(true);
        }
        medicineReminderDetailRepository.saveAll(details);
    }

    private record IndexTimeKey(int index, LocalTime time, float amount) {
    }

    private List<MedicineDetailsIndexTime> buildIndexTimes(MedicineReminder reminder) {
        return medicineReminderDetailRepository
                .findByMedicineReminderId(reminder.getMedicineReminderId())
                .stream()
                .map(d -> new IndexTimeKey(indexOf(d), d.getReminderTime().toLocalTime(), d.getAmount()))
                .distinct()
                .sorted(Comparator.comparingInt(IndexTimeKey::index).thenComparing(IndexTimeKey::time))
                .map(k -> new MedicineDetailsIndexTime(k.index(), k.time().format(INDEX_TIME), k.amount()))
                .toList();
    }
}
