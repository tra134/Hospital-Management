package com.Hospital.api.modules.chat.service;

import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.dto.request.RefundDataRequest;
import com.Hospital.api.modules.booking.dto.response.CheckBookingRefundResponse;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.chat.dto.request.SendMessageRequest;
import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.chat.repository.ConversationRepository;
import com.Hospital.api.modules.chat.repository.MessageRepository;
import com.Hospital.api.modules.chat.service.impl.ChatServicesImpl;
import com.Hospital.api.modules.notification.repository.NotificationRepository;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ChatServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private TransactionRepository transactionRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private IAccountServices accountServices;
    @Mock
    private IFirebaseServices firebaseServices;

    @InjectMocks
    private ChatServicesImpl chatServices;

    private final UUID conversationId = UUID.randomUUID();
    private Account agentAccount;
    private Account userAccount;
    private Booking booking;
    private MedicalService medicalService;

    @BeforeEach
    void setUp() {
        SupportAgent agent = new SupportAgent();
        agent.setStaffId(UUID.randomUUID());
        agentAccount = new Account();
        agentAccount.setUserId(UUID.randomUUID());
        agentAccount.setStaff(agent);

        userAccount = new Account();
        userAccount.setUserId(UUID.randomUUID());
        userAccount.setBalance(new BigDecimal("1000"));

        Conversation conversation = new Conversation();
        conversation.setConversationId(conversationId);
        conversation.setSupportAgent(agent);
        conversation.setAccount(userAccount);

        Department department = new Department();
        department.setDepartmentName("Cardiology");
        Doctor doctor = new Doctor();
        doctor.setFullName("Dr A");
        doctor.setDepartment(department);

        medicalService = new MedicalService();
        medicalService.setPrice(200000);

        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDate(LocalDate.now().plusDays(1));
        schedule.setDoctor(doctor);
        schedule.setMedicalService(medicalService);

        TimeSlot slot = new TimeSlot();
        slot.setDoctorSchedule(schedule);

        PatientProfile profile = new PatientProfile();
        profile.setFullName("Patient");
        profile.setAccount(userAccount);

        booking = new Booking();
        booking.setBookingCode("BK1");
        booking.setTimeSlot(slot);
        booking.setPatientProfile(profile);

        when(accountServices.findAccountByToken("t")).thenReturn(agentAccount);
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.of(conversation));
        when(bookingRepository.findByBookingCodeAndDeletedIsFalse("BK1")).thenReturn(Optional.of(booking));
    }

    @Test
    @DisplayName("refundBooking refunds the price actually paid")
    void refundBooking_usesServicePrice() {
        booking.setServicePrice(new BigDecimal("150000"));

        chatServices.refundBooking("t", conversationId, new RefundDataRequest("BK1", "reason"));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertThat(captor.getValue().getAmount()).isEqualByComparingTo("150000");
        assertThat(userAccount.getBalance()).isEqualByComparingTo("151000");
        verify(accountServices).saveAccount(userAccount);
    }

    @Test
    @DisplayName("refundBooking falls back to the service price when servicePrice is null")
    void refundBooking_nullServicePrice_fallsBack() {
        booking.setServicePrice(null);

        chatServices.refundBooking("t", conversationId, new RefundDataRequest("BK1", "reason"));

        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactionRepository).save(captor.capture());
        assertThat(captor.getValue().getAmount()).isEqualByComparingTo("200000");
        assertThat(userAccount.getBalance()).isEqualByComparingTo("201000");
    }

    @Test
    @DisplayName("checkRefundBooking reports the paid amount")
    void checkRefundBooking_reportsPaidAmount() {
        booking.setServicePrice(new BigDecimal("150000"));

        CheckBookingRefundResponse response = chatServices.checkRefundBooking("t", conversationId, "BK1");

        assertThat(response.refundAmount()).isEqualTo(150000d);
        assertThat(response.isRefundable()).isTrue();
    }

    @Test
    @DisplayName("sendMessage rejects a missing message with 400, not a crash")
    void sendMessage_nullMessage_badRequest() {
        assertThatThrownBy(() -> chatServices.sendMessage("t", new SendMessageRequest(null, conversationId)))
                .isInstanceOf(BadRequestException.class);
        verify(messageRepository, never()).save(any());
    }

    @Test
    @DisplayName("SendMessageRequest reads conversationId from JSON")
    void sendMessageRequest_deserializesConversationId() throws Exception {
        UUID id = UUID.randomUUID();
        String json = "{\"message\":\"hi\",\"conversationId\":\"" + id + "\"}";

        SendMessageRequest request = new ObjectMapper().readValue(json, SendMessageRequest.class);

        assertThat(request.conversationId()).isNotNull().isEqualTo(id);
    }
}
