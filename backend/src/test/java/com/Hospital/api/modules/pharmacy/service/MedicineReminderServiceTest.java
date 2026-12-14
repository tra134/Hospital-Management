package com.Hospital.api.modules.pharmacy.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.common.exception.StatusCodeException;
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
import com.Hospital.api.modules.pharmacy.dto.response.MedicineReminderHistoryResponse;
import com.Hospital.api.modules.pharmacy.entity.Medicine;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminder;
import com.Hospital.api.modules.pharmacy.entity.MedicineReminderDetail;
import com.Hospital.api.modules.pharmacy.entity.Prescription;
import com.Hospital.api.modules.pharmacy.entity.PrescriptionItem;
import com.Hospital.api.modules.pharmacy.repository.MedicineReminderDetailRepository;
import com.Hospital.api.modules.pharmacy.repository.MedicineReminderRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionItemRepository;
import com.Hospital.api.modules.pharmacy.repository.PrescriptionRepository;
import com.Hospital.api.modules.pharmacy.service.impl.MedicineReminderServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MedicineReminderServiceTest {

    private static final String TOKEN = "Bearer t";

    @Mock
    private IAccountServices accountServices;
    @Mock
    private IFirebaseServices firebaseServices;
    @Mock
    private IPatientProfileServices patientProfileServices;
    @Mock
    private MedicineReminderRepository reminderRepository;
    @Mock
    private MedicineReminderDetailRepository detailRepository;
    @Mock
    private PrescriptionItemRepository prescriptionItemRepository;
    @Mock
    private PrescriptionRepository prescriptionRepository;

    @InjectMocks
    private MedicineReminderServicesImpl service;

    private Account account;
    private PatientProfile profile;
    private PrescriptionItem item;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        today = LocalDate.now(DateCommon.ZONE);
        account = new Account();
        profile = new PatientProfile();
        profile.setPatientProfileId(UUID.randomUUID());
        profile.setFullName("Nguyen Van A");
        profile.setAccount(account);
        account.setPatientProfile(new ArrayList<>(List.of(profile)));

        Medicine medicine = new Medicine();
        medicine.setMedicineName("Paracetamol");
        medicine.setUnit(MedicineUnit.PIECE);

        MedicalExaminationRecord record = new MedicalExaminationRecord();
        record.setPatientProfile(profile);
        Prescription prescription = new Prescription();
        prescription.setMedicalExaminationRecord(record);
        item = new PrescriptionItem();
        item.setPrescriptionItemId(UUID.randomUUID());
        item.setMedicine(medicine);
        item.setPrescription(prescription);
    }

    private MedicineReminderDetailsRequest dose(int hour, int minute, float amount, int index) {
        return new MedicineReminderDetailsRequest(hour, minute, amount, index);
    }

    private MedicineReminderRequest request(LocalDate start, float amount, MedicineReminderDetailsRequest... doses) {
        return new MedicineReminderRequest(profile.getPatientProfileId(), item.getPrescriptionItemId(),
                start, amount, List.of(doses));
    }

    private void stubCreateLookups() {
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(patientProfileServices.getPatientProfileById(TOKEN, profile.getPatientProfileId())).thenReturn(profile);
        when(prescriptionItemRepository.findById(item.getPrescriptionItemId())).thenReturn(Optional.of(item));
    }

    private MedicineReminder existingReminder(LocalDate start, LocalDate end, float amount) {
        MedicineReminder reminder = new MedicineReminder();
        reminder.setMedicineReminderId(UUID.randomUUID());
        reminder.setStartDate(start);
        reminder.setEndDate(end);
        reminder.setAmount(amount);
        reminder.setRemainingAmount(amount);
        reminder.setPatientProfile(profile);
        reminder.setPrescriptionItem(item);
        return reminder;
    }

    private MedicineReminderDetail detail(MedicineReminder reminder, LocalDateTime time, int index, float amount) {
        MedicineReminderDetail d = new MedicineReminderDetail();
        d.setMedicineReminderDetailId(UUID.randomUUID());
        d.setConfirmationId(UUID.randomUUID());
        d.setMedicineReminder(reminder);
        d.setReminderTime(time);
        d.setReminderIndex(index);
        d.setAmount(amount);
        d.setAccount(account);
        d.setFullName("Nguyen Van A");
        d.setMedicineName("Paracetamol");
        return d;
    }

    @SuppressWarnings("unchecked")
    private List<MedicineReminderDetail> savedDetails() {
        ArgumentCaptor<List<MedicineReminderDetail>> captor = ArgumentCaptor.forClass(List.class);
        verify(detailRepository).saveAll(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("Create spreads the amount over days: 3 per day, amount 7, gives three days")
    void create_spreadsAmountAcrossDays() {
        stubCreateLookups();
        when(reminderRepository.findByPatientProfileAndPrescriptionItemAndDeletedIsFalseOrderByCreatedAtDesc(profile, item))
                .thenReturn(List.of());

        MedicineReminder result = service.patientCreateMedicineReminder(TOKEN,
                request(today, 7f, dose(8, 0, 1f, 0), dose(12, 30, 1f, 1), dose(20, 0, 1f, 2)));

        assertThat(result.getEndDate()).isEqualTo(today.plusDays(2));
        assertThat(result.getRemainingAmount()).isEqualTo(7f);
        List<MedicineReminderDetail> details = savedDetails();
        assertThat(details).hasSize(7);
        assertThat(details.get(0).getReminderTime()).isEqualTo(today.atTime(8, 0));
        assertThat(details.get(6).getReminderTime()).isEqualTo(today.plusDays(2).atTime(8, 0));
        assertThat(details).allMatch(d -> !d.isUsed() && d.getAccount() == account);
    }

    @Test
    @DisplayName("Create with a past start date is rejected with 10029")
    void create_pastStartDate() {
        assertThatThrownBy(() -> service.patientCreateMedicineReminder(TOKEN,
                request(today.minusDays(1), 2f, dose(8, 0, 1f, 0))))
                .isInstanceOfSatisfying(BadRequestException.class, e -> assertThat(e.getStatusCode()).isEqualTo(10029));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create for an item that belongs to another profile is rejected with 10024")
    void create_itemOfAnotherProfile() {
        PatientProfile other = new PatientProfile();
        other.setPatientProfileId(UUID.randomUUID());
        item.getPrescription().getMedicalExaminationRecord().setPatientProfile(other);
        stubCreateLookups();

        assertThatThrownBy(() -> service.patientCreateMedicineReminder(TOKEN,
                request(today, 2f, dose(8, 0, 1f, 0))))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10024));
        verify(reminderRepository, never()).save(any());
    }

    @Test
    @DisplayName("Create for a discharge-only prescription (no examination record) is rejected with 10024")
    void create_itemWithoutExaminationRecord() {
        item.getPrescription().setMedicalExaminationRecord(null);
        stubCreateLookups();

        assertThatThrownBy(() -> service.patientCreateMedicineReminder(TOKEN,
                request(today, 2f, dose(8, 0, 1f, 0))))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10024));
    }

    @Test
    @DisplayName("An empty details list or a non-positive dose is rejected, in create and update")
    void emptyOrNonPositiveDetails_rejected() {
        MedicineReminderRequest empty = new MedicineReminderRequest(profile.getPatientProfileId(),
                item.getPrescriptionItemId(), today, 2f, List.of());
        MedicineReminderRequest zero = request(today, 2f, dose(8, 0, 0f, 0));
        UUID reminderId = UUID.randomUUID();

        assertThatThrownBy(() -> service.patientCreateMedicineReminder(TOKEN, empty))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.patientCreateMedicineReminder(TOKEN, zero))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.patientUpdateMedicineReminder(TOKEN, reminderId, empty))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> service.patientUpdateMedicineReminder(TOKEN, reminderId, zero))
                .isInstanceOf(BadRequestException.class);
        verify(detailRepository, never()).saveAll(any());
    }

    @Test
    @DisplayName("Re-creating a reminder for the same item soft deletes the previous reminder and its details")
    void create_softDeletesPrevious() {
        stubCreateLookups();
        MedicineReminder old = existingReminder(today, today, 1f);
        MedicineReminderDetail oldDetail = detail(old, today.atTime(8, 0), 0, 1f);
        when(reminderRepository.findByPatientProfileAndPrescriptionItemAndDeletedIsFalseOrderByCreatedAtDesc(profile, item))
                .thenReturn(List.of(old));
        when(detailRepository.findByMedicineReminderId(old.getMedicineReminderId())).thenReturn(List.of(oldDetail));

        service.patientCreateMedicineReminder(TOKEN, request(today, 1f, dose(9, 0, 1f, 0)));

        assertThat(old.isDeleted()).isTrue();
        assertThat(oldDetail.isDeleted()).isTrue();
        verify(reminderRepository, never()).delete(any());
        verify(detailRepository, never()).delete(any());
        verify(detailRepository, never()).deleteAll(any());
    }

    @Test
    @DisplayName("Same-date update with the same amount changes only the times")
    void update_sameDateChangesOnlyTimes() {
        MedicineReminder reminder = existingReminder(today, today.plusDays(1), 4f);
        MedicineReminderDetail d1 = detail(reminder, today.atTime(8, 0), 0, 1f);
        MedicineReminderDetail d2 = detail(reminder, today.atTime(20, 0), 1, 1f);
        MedicineReminderDetail d3 = detail(reminder, today.plusDays(1).atTime(8, 0), 0, 1f);
        MedicineReminderDetail d4 = detail(reminder, today.plusDays(1).atTime(20, 0), 1, 1f);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findByAccountAndId(account, reminder.getMedicineReminderId()))
                .thenReturn(Optional.of(reminder));
        when(detailRepository.findByMedicineReminderId(reminder.getMedicineReminderId()))
                .thenReturn(List.of(d1, d2, d3, d4));

        service.patientUpdateMedicineReminder(TOKEN, reminder.getMedicineReminderId(),
                request(today, 4f, dose(9, 15, 1f, 0), dose(21, 45, 1f, 1)));

        assertThat(d1.getReminderTime()).isEqualTo(today.atTime(9, 15));
        assertThat(d2.getReminderTime()).isEqualTo(today.atTime(21, 45));
        assertThat(d3.getReminderTime()).isEqualTo(today.plusDays(1).atTime(9, 15));
        assertThat(d4.getReminderTime()).isEqualTo(today.plusDays(1).atTime(21, 45));
        assertThat(List.of(d1, d2, d3, d4)).noneMatch(MedicineReminderDetail::isDeleted);
        assertThat(reminder.getEndDate()).isEqualTo(today.plusDays(1));
    }

    @Test
    @DisplayName("Same-date update whose per-dose amounts add up differently takes the regenerate path")
    void update_sameDateDifferentDoseTotalRegenerates() {
        MedicineReminder reminder = existingReminder(today, today.plusDays(1), 4f);
        MedicineReminderDetail d1 = detail(reminder, today.atTime(8, 0), 0, 1f);
        MedicineReminderDetail d2 = detail(reminder, today.atTime(20, 0), 1, 1f);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findByAccountAndId(account, reminder.getMedicineReminderId()))
                .thenReturn(Optional.of(reminder));
        when(detailRepository.findByMedicineReminderId(reminder.getMedicineReminderId()))
                .thenReturn(List.of(d1, d2));

        service.patientUpdateMedicineReminder(TOKEN, reminder.getMedicineReminderId(),
                request(today, 4f, dose(8, 0, 2f, 0), dose(20, 0, 2f, 1)));

        assertThat(d1.isDeleted()).isTrue();
        assertThat(d2.isDeleted()).isTrue();
        assertThat(reminder.getEndDate()).isEqualTo(today);
    }

    @Test
    @DisplayName("Update with a new amount soft deletes old details and regenerates")
    void update_newAmountRegenerates() {
        MedicineReminder reminder = existingReminder(today, today.plusDays(1), 4f);
        MedicineReminderDetail old1 = detail(reminder, today.atTime(8, 0), 0, 1f);
        MedicineReminderDetail old2 = detail(reminder, today.atTime(20, 0), 1, 1f);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findByAccountAndId(account, reminder.getMedicineReminderId()))
                .thenReturn(Optional.of(reminder));
        when(detailRepository.findByMedicineReminderId(reminder.getMedicineReminderId()))
                .thenReturn(List.of(old1, old2));

        // A different profile id in the request is ignored; the reminder's own profile is used
        MedicineReminderRequest req = new MedicineReminderRequest(UUID.randomUUID(), item.getPrescriptionItemId(),
                today, 6f, List.of(dose(8, 0, 1f, 0), dose(20, 0, 1f, 1)));
        service.patientUpdateMedicineReminder(TOKEN, reminder.getMedicineReminderId(), req);

        assertThat(old1.isDeleted()).isTrue();
        assertThat(old2.isDeleted()).isTrue();
        assertThat(reminder.getAmount()).isEqualTo(6f);
        assertThat(reminder.getRemainingAmount()).isEqualTo(6f);
        assertThat(reminder.getEndDate()).isEqualTo(today.plusDays(2));
        verify(detailRepository, times(2)).saveAll(any());
        verify(patientProfileServices, never()).getPatientProfileById(any(), any());
    }

    @Test
    @DisplayName("A reminder can still be updated on its last day, but not after it")
    void update_lastDayAllowed() {
        MedicineReminder reminder = existingReminder(today.minusDays(2), today, 3f);
        MedicineReminderDetail d1 = detail(reminder, today.atTime(8, 0), 0, 1f);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findByAccountAndId(account, reminder.getMedicineReminderId()))
                .thenReturn(Optional.of(reminder));
        when(detailRepository.findByMedicineReminderId(reminder.getMedicineReminderId()))
                .thenReturn(List.of(d1));

        MedicineReminder result = service.patientUpdateMedicineReminder(TOKEN, reminder.getMedicineReminderId(),
                request(today.minusDays(2), 3f, dose(10, 0, 1f, 0)));

        assertThat(result).isSameAs(reminder);
        assertThat(d1.getReminderTime()).isEqualTo(today.atTime(10, 0));

        MedicineReminder ended = existingReminder(today.minusDays(3), today.minusDays(1), 3f);
        when(reminderRepository.findByAccountAndId(account, ended.getMedicineReminderId()))
                .thenReturn(Optional.of(ended));
        assertThatThrownBy(() -> service.patientUpdateMedicineReminder(TOKEN, ended.getMedicineReminderId(),
                request(today.minusDays(3), 3f, dose(10, 0, 1f, 0))))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10027));
    }

    @Test
    @DisplayName("Deleting a reminder soft deletes it and its details")
    void deleteReminder_softDeletes() {
        MedicineReminder reminder = existingReminder(today, today, 1f);
        MedicineReminderDetail d = detail(reminder, today.atTime(8, 0), 0, 1f);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findByAccountAndId(account, reminder.getMedicineReminderId()))
                .thenReturn(Optional.of(reminder));
        when(detailRepository.findByMedicineReminderId(reminder.getMedicineReminderId())).thenReturn(List.of(d));

        assertThat(service.deleteMedicineReminder(TOKEN, reminder.getMedicineReminderId())).isTrue();

        assertThat(reminder.isDeleted()).isTrue();
        assertThat(d.isDeleted()).isTrue();
        verify(reminderRepository, never()).delete(any());
        verify(detailRepository, never()).deleteAll(any());
    }

    @Test
    @DisplayName("Deleting an unknown reminder gives 10027")
    void deleteReminder_notFound() {
        UUID id = UUID.randomUUID();
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findByAccountAndId(account, id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteMedicineReminder(TOKEN, id))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10027));
    }

    @Test
    @DisplayName("The used toggle lowers remainingAmount, and toggling again gives it back")
    void usedToggle_adjustsRemainingBothWays() {
        MedicineReminder reminder = existingReminder(today, today, 5f);
        MedicineReminderDetail d = detail(reminder, today.atTime(8, 0), 0, 2f);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(detailRepository.findByReminderAndId(reminder.getMedicineReminderId(),
                d.getMedicineReminderDetailId(), account)).thenReturn(Optional.of(d));

        service.deleteMedicineReminderDetails(TOKEN, reminder.getMedicineReminderId(),
                d.getMedicineReminderDetailId(), "used");
        assertThat(d.isUsed()).isTrue();
        assertThat(reminder.getRemainingAmount()).isEqualTo(3f);

        service.deleteMedicineReminderDetails(TOKEN, reminder.getMedicineReminderId(),
                d.getMedicineReminderDetailId(), "used");
        assertThat(d.isUsed()).isFalse();
        assertThat(reminder.getRemainingAmount()).isEqualTo(5f);
    }

    @Test
    @DisplayName("Ignoring a used slot refunds its amount and marks it ignored")
    void ignore_refundsUsedSlot() {
        MedicineReminder reminder = existingReminder(today, today, 5f);
        reminder.setRemainingAmount(3f);
        MedicineReminderDetail d = detail(reminder, today.atTime(8, 0), 0, 2f);
        d.setUsed(true);
        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(detailRepository.findByReminderAndId(reminder.getMedicineReminderId(),
                d.getMedicineReminderDetailId(), account)).thenReturn(Optional.of(d));

        service.deleteMedicineReminderDetails(TOKEN, reminder.getMedicineReminderId(),
                d.getMedicineReminderDetailId(), "ignore");

        assertThat(d.isUsed()).isFalse();
        assertThat(d.isIgnore()).isTrue();
        assertThat(reminder.getRemainingAmount()).isEqualTo(5f);
    }

    @Test
    @DisplayName("Confirming with the wrong confirmation id gives 10025")
    void confirm_wrongId() {
        MedicineReminderDetail d = detail(existingReminder(today, today, 1f), today.atTime(8, 0), 0, 1f);
        when(detailRepository.findByIdAndDeletedFalse(d.getMedicineReminderDetailId())).thenReturn(Optional.of(d));

        assertThatThrownBy(() -> service.confirmReceivedMedicineReminder(d.getMedicineReminderDetailId(), UUID.randomUUID()))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10025));
        assertThat(d.isReceived()).isFalse();
    }

    @Test
    @DisplayName("Confirming with the right id marks the dose as received")
    void confirm_rightId() {
        MedicineReminderDetail d = detail(existingReminder(today, today, 1f), today.atTime(8, 0), 0, 1f);
        when(detailRepository.findByIdAndDeletedFalse(d.getMedicineReminderDetailId())).thenReturn(Optional.of(d));

        assertThat(service.confirmReceivedMedicineReminder(d.getMedicineReminderDetailId(), d.getConfirmationId())).isTrue();
        assertThat(d.isReceived()).isTrue();
    }

    @Test
    @DisplayName("A deleted detail cannot be confirmed")
    void confirm_deletedDetail() {
        UUID id = UUID.randomUUID();
        when(detailRepository.findByIdAndDeletedFalse(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirmReceivedMedicineReminder(id, UUID.randomUUID()))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10025));
        verify(detailRepository, never()).save(any());
    }

    @Test
    @DisplayName("checkAndSend sends one notification per detail with the reference data keys")
    void checkAndSend_sendsPerDetail() {
        MedicineReminder reminder = existingReminder(today, today, 2f);
        MedicineReminderDetail d1 = detail(reminder, today.atTime(8, 0), 0, 1f);
        MedicineReminderDetail d2 = detail(reminder, today.atTime(9, 0), 1, 1f);
        when(detailRepository.findPendingForNotification(any(), any())).thenReturn(List.of(d1, d2));

        service.checkAndSendMedicineReminder();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, String>> data = ArgumentCaptor.forClass(Map.class);
        verify(firebaseServices, times(2)).sendNotificationToAccount(eq(account), data.capture());
        Map<String, String> first = data.getAllValues().get(0);
        assertThat(first).containsOnlyKeys("title", "body", "action", "value", "notificationId", "confirmId", "channelId");
        assertThat(first.get("action")).isEqualTo("reminder");
        assertThat(first.get("notificationId")).isEqualTo(d1.getMedicineReminderDetailId().toString());
        assertThat(first.get("confirmId")).isEqualTo(d1.getConfirmationId().toString());
        assertThat(first.get("body")).contains("Nguyen Van A", "Paracetamol", today.atTime(8, 0)
                .format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
    }

    @Test
    @DisplayName("One failed send does not stop the loop")
    void checkAndSend_failedSendDoesNotStopLoop() {
        MedicineReminder reminder = existingReminder(today, today, 2f);
        MedicineReminderDetail d1 = detail(reminder, today.atTime(8, 0), 0, 1f);
        MedicineReminderDetail d2 = detail(reminder, today.atTime(9, 0), 1, 1f);
        when(detailRepository.findPendingForNotification(any(), any())).thenReturn(List.of(d1, d2));
        doThrow(new RuntimeException("push failed")).doNothing()
                .when(firebaseServices).sendNotificationToAccount(any(), anyMap());

        service.checkAndSendMedicineReminder();

        verify(firebaseServices, times(2)).sendNotificationToAccount(any(), anyMap());
    }

    @Test
    @DisplayName("History puts ended or deleted reminders in usedPrescriptionItems and skips deleted profiles")
    void history_usedAndUsingAndDeletedProfile() {
        PatientProfile deletedProfile = new PatientProfile();
        deletedProfile.setPatientProfileId(UUID.randomUUID());
        deletedProfile.setDeleted(true);
        account.getPatientProfile().add(deletedProfile);

        PrescriptionItem endedItem = new PrescriptionItem();
        endedItem.setPrescriptionItemId(UUID.randomUUID());
        MedicineReminder ended = existingReminder(today.minusDays(5), today.minusDays(1), 3f);
        ended.setPrescriptionItem(endedItem);
        MedicineReminder active = existingReminder(today, today.plusDays(1), 4f);
        MedicineReminderDetail d = detail(active, today.atTime(8, 30), 0, 2f);

        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findEndedOrDeleted(profile, today)).thenReturn(List.of(ended));
        when(reminderRepository.findActive(profile, today)).thenReturn(List.of(active));
        when(detailRepository.findByMedicineReminderId(active.getMedicineReminderId())).thenReturn(List.of(d));

        List<MedicineReminderHistoryResponse> result = service.getMedicineReminderHistory(TOKEN);

        assertThat(result).hasSize(1);
        MedicineReminderHistoryResponse history = result.get(0);
        assertThat(history.patientProfileId()).isEqualTo(profile.getPatientProfileId().toString());
        assertThat(history.usedPrescriptionItems()).hasSize(1);
        assertThat(history.usedPrescriptionItems().get(0).prescriptionItemId()).isEqualTo(endedItem.getPrescriptionItemId());
        assertThat(history.usingPrescriptionItems()).hasSize(1);
        assertThat(history.usingPrescriptionItems().get(0).medicineReminder().indexTimes())
                .singleElement()
                .satisfies(t -> {
                    assertThat(t.reminderIndex()).isZero();
                    assertThat(t.reminderTime()).isEqualTo("08:30:00");
                    assertThat(t.amount()).isEqualTo(2f);
                });
        verify(reminderRepository, never()).findEndedOrDeleted(eq(deletedProfile), any());
    }

    @Test
    @DisplayName("History lists a medicine once when older reminders for it were replaced")
    void history_replacedRemindersAreNotDuplicated() {
        MedicineReminder active = existingReminder(today, today.plusDays(1), 4f);
        MedicineReminder replacedByActive = existingReminder(today, today.plusDays(1), 4f);
        replacedByActive.setPrescriptionItem(active.getPrescriptionItem());

        PrescriptionItem endedItem = new PrescriptionItem();
        endedItem.setPrescriptionItemId(UUID.randomUUID());
        MedicineReminder ended = existingReminder(today.minusDays(5), today.minusDays(1), 3f);
        ended.setPrescriptionItem(endedItem);
        MedicineReminder endedTwice = existingReminder(today.minusDays(9), today.minusDays(6), 3f);
        endedTwice.setPrescriptionItem(endedItem);

        when(accountServices.findAccountByToken(TOKEN)).thenReturn(account);
        when(reminderRepository.findEndedOrDeleted(profile, today))
                .thenReturn(List.of(replacedByActive, ended, endedTwice));
        when(reminderRepository.findActive(profile, today)).thenReturn(List.of(active));
        when(detailRepository.findByMedicineReminderId(active.getMedicineReminderId())).thenReturn(List.of());

        MedicineReminderHistoryResponse history = service.getMedicineReminderHistory(TOKEN).get(0);

        assertThat(history.usingPrescriptionItems()).hasSize(1);
        assertThat(history.usedPrescriptionItems()).singleElement()
                .satisfies(i -> assertThat(i.prescriptionItemId()).isEqualTo(endedItem.getPrescriptionItemId()));
    }

    @Test
    @DisplayName("searchPrescription rejects from > to")
    void searchPrescription_rejectsReversedRange() {
        assertThatThrownBy(() -> service.searchPrescription(TOKEN, profile.getPatientProfileId(),
                today, today.minusDays(1)))
                .isInstanceOf(StatusCodeException.class);
        verify(prescriptionRepository, never()).findByPatientProfileAndDateBetween(any(), any(), any());
    }

    @Test
    @DisplayName("searchPrescription uses start of from day and start of the day after to, in the Vietnam zone")
    void searchPrescription_bounds() {
        when(patientProfileServices.getPatientProfileById(TOKEN, profile.getPatientProfileId())).thenReturn(profile);
        when(prescriptionRepository.findByPatientProfileAndDateBetween(any(), any(), any())).thenReturn(List.of());

        service.searchPrescription(TOKEN, profile.getPatientProfileId(), today, today);

        verify(prescriptionRepository).findByPatientProfileAndDateBetween(profile,
                today.atStartOfDay(DateCommon.ZONE).toInstant(),
                today.plusDays(1).atStartOfDay(DateCommon.ZONE).toInstant());
    }

    @Test
    @DisplayName("searchPrescriptionByCode takes the first row and gives 10026 when there is none")
    void searchByCode_firstRowOrNotFound() {
        when(patientProfileServices.getPatientProfileById(TOKEN, profile.getPatientProfileId())).thenReturn(profile);
        Prescription newest = new Prescription();
        newest.setPrescriptionId(UUID.randomUUID());
        Prescription older = new Prescription();
        older.setPrescriptionId(UUID.randomUUID());
        when(prescriptionRepository.findByPatientProfileAndPrescriptionCode(profile, "A1"))
                .thenReturn(List.of(newest, older));
        when(prescriptionRepository.findByPatientProfileAndPrescriptionCode(profile, "NONE"))
                .thenReturn(List.of());

        assertThat(service.searchPrescriptionByCode(TOKEN, profile.getPatientProfileId(), "A1"))
                .singleElement()
                .satisfies(p -> assertThat(p.prescriptionId()).isEqualTo(newest.getPrescriptionId()));
        assertThatThrownBy(() -> service.searchPrescriptionByCode(TOKEN, profile.getPatientProfileId(), "NONE"))
                .isInstanceOfSatisfying(NotFoundException.class, e -> assertThat(e.getErrorCode()).isEqualTo(10026));
    }
}
