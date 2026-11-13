package com.Hospital.api.modules.chat.service.impl;

import com.Hospital.api.modules.chat.constant.ConversationState;
import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.chat.constant.MessageDirection;
import com.Hospital.api.modules.notification.constant.NotificationState;
import com.Hospital.api.modules.payment.constant.PaymentType;
import com.Hospital.api.modules.payment.constant.TransactionStatus;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.chat.entity.Conversation;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.organization.entity.MedicalService;
import com.Hospital.api.modules.chat.entity.Message;
import com.Hospital.api.modules.notification.entity.Notification;
import com.Hospital.api.modules.staff.entity.SupportAgent;
import com.Hospital.api.modules.payment.entity.Transaction;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.chat.repository.ConversationRepository;
import com.Hospital.api.modules.chat.repository.MessageRepository;
import com.Hospital.api.modules.notification.repository.NotificationRepository;
import com.Hospital.api.modules.payment.repository.TransactionRepository;
import com.Hospital.api.modules.booking.dto.request.RefundDataRequest;
import com.Hospital.api.modules.chat.dto.request.SendMessageRequest;
import com.Hospital.api.modules.booking.dto.response.CheckBookingRefundResponse;
import com.Hospital.api.modules.chat.dto.response.ConversationResponse;
import com.Hospital.api.modules.chat.dto.response.MessagesResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.chat.service.IChatServices;
import com.Hospital.api.integration.firebase.IFirebaseServices;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Slf4j
@Service
public class ChatServicesImpl implements IChatServices {

    private static final int MESSAGE_PAGE_SIZE = 15;

    private final MessageRepository messageRepository;
    private final ConversationRepository conversationRepository;
    private final BookingRepository bookingRepository;
    private final TransactionRepository transactionRepository;
    private final NotificationRepository notificationRepository;

    private final IAccountServices accountServices;
    private final IFirebaseServices firebaseServices;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ChatServicesImpl(
            MessageRepository messageRepository,
            ConversationRepository conversationRepository,
            BookingRepository bookingRepository,
            TransactionRepository transactionRepository,
            NotificationRepository notificationRepository,
            IAccountServices accountServices,
            IFirebaseServices firebaseServices) {
        this.messageRepository = messageRepository;
        this.conversationRepository = conversationRepository;
        this.bookingRepository = bookingRepository;
        this.transactionRepository = transactionRepository;
        this.notificationRepository = notificationRepository;
        this.accountServices = accountServices;
        this.firebaseServices = firebaseServices;
    }

    @Override
    public UUID sendMessage(String token,
                            SendMessageRequest request) {
        Account account = accountServices.findAccountByToken(token);

        if (account.getStaff() != null) {
            if (request.conversationId() == null) {
                throw new BadRequestException("Conversation ID is required for staff", 10016);
            }

            Conversation conversation = conversationRepository.findById(request.conversationId())
                    .orElseThrow(() -> new BadRequestException("Conversation not found", 10017));

            if (conversation.getSupportAgent() == null
                    || !conversation.getSupportAgent().getStaffId().equals(account.getStaff().getStaffId())) {
                throw new BadRequestException("Conversation not found", 10017);
            }

            return sendAndNotify(conversation, request, true);
        } else {
            Conversation conversation = conversationRepository
                    .findByAccountAndState(account, ConversationState.WAITING_FOR_AGENT)
                    .or(() -> conversationRepository.findByAccountAndState(account, ConversationState.IN_PROGRESS))
                    .orElseGet(() -> {
                        Conversation newConversation = new Conversation();
                        newConversation.setAccount(account);
                        newConversation.setState(ConversationState.WAITING_FOR_AGENT);
                        return conversationRepository.save(newConversation);
                    });

            return sendAndNotify(conversation, request, false);
        }
    }

    @Override
    public UUID acceptConversation(String token,
                                   UUID conversationId) {
        Account account = accountServices.findAccountByToken(token);

        if (!(account.getStaff() instanceof SupportAgent supportAgent)) {
            throw new BadRequestException("Only support agents can accept conversations", 10018);
        }

        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new BadRequestException("Conversation not found", 10017));

        if (conversation.getSupportAgent() != null || conversation.getState() != ConversationState.WAITING_FOR_AGENT) {
            throw new BadRequestException("Conversation already accepted", 10018);
        }

        conversation.setSupportAgent(supportAgent);
        conversation.setState(ConversationState.IN_PROGRESS);
        conversationRepository.save(conversation);

        return conversation.getConversationId();
    }

    @Override
    public MessagesResponse getMessages(String token,
                                        UUID conversationId,
                                        int sequenceNumber,
                                        MessageDirection direction) {
        Account account = accountServices.findAccountByToken(token);

        Conversation conversation;
        if (account.getStaff() != null) {
            if (conversationId == null) {
                throw new BadRequestException("Conversation ID is required for staff", 10016);
            }

            conversation = conversationRepository.findById(conversationId)
                    .orElseThrow(() -> new BadRequestException("Conversation not found", 10017));

            if (conversation.getSupportAgent() == null
                    || !conversation.getSupportAgent().getStaffId().equals(account.getStaff().getStaffId())) {
                throw new BadRequestException("Conversation not found", 10017);
            }
        } else {
            Optional<Conversation> optionalConversation = conversationRepository
                    .findByAccountAndState(account, ConversationState.WAITING_FOR_AGENT)
                    .or(() -> conversationRepository.findByAccountAndState(account, ConversationState.IN_PROGRESS));

            if (optionalConversation.isEmpty()) {
                return new MessagesResponse(null, null, List.of());
            }
            conversation = optionalConversation.get();
        }

        if (conversation.getState() == ConversationState.CLOSED) {
            throw new BadRequestException("Conversation is closed", 10019);
        }

        int resolvedSequenceNumber = sequenceNumber == -1 ? conversation.getMaxSequenceNumber() : sequenceNumber;
        Pageable pageable = PageRequest.of(0, MESSAGE_PAGE_SIZE);

        List<Message> messages;
        if (direction == MessageDirection.NEXT) {
            messages = messageRepository
                    .findMessagesByConversationAndSequenceNumberGreaterThanOrderBySequenceNumber(
                            conversation, resolvedSequenceNumber, pageable)
                    .getContent();
        } else {
            messages = new ArrayList<>(messageRepository
                    .findMessagesByConversationAndSequenceNumberLessThanEqualOrderBySequenceNumberDesc(
                            conversation, resolvedSequenceNumber, pageable)
                    .getContent());
            Collections.reverse(messages); // keep chronological (ascending) order in the response either way
        }

        List<MessagesResponse.MessageResponse> messageResponses = messages.stream()
                .map(MessagesResponse.MessageResponse::from)
                .toList();

        return new MessagesResponse(
                conversation.getConversationId(),
                conversation.getState().toString(),
                messageResponses
        );
    }

    @Override
    public List<ConversationResponse> getConversations(String token) {
        Account account = accountServices.findAccountByToken(token);

        if (!(account.getStaff() instanceof SupportAgent supportAgent)) {
            throw new BadRequestException("Only support agents have a conversation list", 10018);
        }

        List<Conversation> conversations = conversationRepository
                .findBySupportAgentAndState(supportAgent, ConversationState.IN_PROGRESS);

        return getConversationResponses(conversations);
    }

    @Override
    public List<ConversationResponse> getWaitingConversations(String token) {
        Account account = accountServices.findAccountByToken(token);

        if (!(account.getStaff() instanceof SupportAgent)) {
            throw new BadRequestException("Only support agents can view the waiting queue", 10018);
        }

        List<Conversation> waitingConversations = conversationRepository
                .findByStateOrderByCreatedAt(ConversationState.WAITING_FOR_AGENT);

        return getConversationResponses(waitingConversations);
    }

    @Override
    public boolean closeConversation(String token,
                                     UUID conversationId) {
        Account account = accountServices.findAccountByToken(token);
        Conversation conversationToClose = getConversation(conversationId, account);

        if (conversationToClose.getState() == ConversationState.CLOSED) {
            throw new BadRequestException("Conversation is already closed", 10019);
        }

        conversationToClose.setState(ConversationState.CLOSED);
        conversationRepository.save(conversationToClose);
        return true;
    }

    @Override
    public CheckBookingRefundResponse checkRefundBooking(String token,
                                                         UUID conversationId,
                                                         String bookingCode) {
        Account account = accountServices.findAccountByToken(token);

        Conversation conversationToCheck = getConversation(conversationId, account);
        Booking bookingToCheck = checkBookingRefundable(bookingCode, conversationToCheck);

        DoctorSchedule doctorSchedule = bookingToCheck.getTimeSlot().getDoctorSchedule();
        Doctor doctor = doctorSchedule.getDoctor();
        MedicalService medicalService = doctorSchedule.getMedicalService();
        Department department = doctor.getDepartment();

        return CheckBookingRefundResponse.builder()
                .bookingDate(doctorSchedule.getDate())
                .bookingCode(bookingToCheck.getBookingCode())
                .refundAmount(getPaidAmount(bookingToCheck).doubleValue())
                .isRefundable(true)
                .departmentName(department.getDepartmentName())
                .patientName(bookingToCheck.getPatientProfile().getFullName())
                .doctorName(doctor.getFullName())
                .build();
    }

    @Override
    @Transactional
    public boolean refundBooking(String token,
                                 UUID conversationId,
                                 RefundDataRequest request) {
        Account account = accountServices.findAccountByToken(token);

        Conversation conversationToCheck = getConversation(conversationId, account);
        Account userAccount = conversationToCheck.getAccount();
        if (Boolean.TRUE.equals(userAccount.getWalletLocked())) {
            throw new BadRequestException("User wallet is locked", 10013);
        }

        Booking bookingToCheck = checkBookingRefundable(request.bookingCode(), conversationToCheck);

        Transaction refundTransaction = new Transaction();
        refundTransaction.setAmount(getPaidAmount(bookingToCheck));
        refundTransaction.setPaymentType(PaymentType.REFUND);
        refundTransaction.setAccount(userAccount);
        refundTransaction.setStatus(TransactionStatus.SUCCESS);
        transactionRepository.save(refundTransaction);

        bookingToCheck.setRefundedTransactionId(refundTransaction.getTransactionId());
        bookingToCheck.setRefundReason(request.refundReason());
        bookingToCheck.setRefundedConversationId(conversationId);
        bookingRepository.save(bookingToCheck);

        userAccount.setBalance(userAccount.getBalance().add(refundTransaction.getAmount()));
        accountServices.saveAccount(userAccount);

        sendRefundNotification(bookingToCheck, userAccount);

        return true;
    }

    private BigDecimal getPaidAmount(Booking booking) {
        if (booking.getServicePrice() != null) {
            return booking.getServicePrice();
        }
        return BigDecimal.valueOf(booking.getTimeSlot().getDoctorSchedule().getMedicalService().getPrice());
    }

    private void sendRefundNotification(Booking bookingToCheck,
                                        Account userAccount) {
        DoctorSchedule doctorSchedule = bookingToCheck.getTimeSlot().getDoctorSchedule();
        Doctor doctor = doctorSchedule.getDoctor();
        Department department = doctor.getDepartment();

        String formattedDate = doctorSchedule.getDate()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String body = "Số tiền đặt khám khoa "
                + department.getDepartmentName()
                + " với bác sĩ " + doctor.getFullName()
                + " vào ngày " + formattedDate
                + " đã được hoàn lại vào tài khoản của bạn";

        Map<String, String> data = Map.of(
                "title", "Hoàn tiền thành công",
                "body", body,
                "action", "refund",
                "value", "",
                "channelId", "chat"
        );

        Notification notification = new Notification();
        notification.setNotificationId(UUID.randomUUID());
        notification.setTitle("Hoàn tiền thành công");
        notification.setContent(body);
        notification.setData(serializeToJson(data));
        notification.setAccount(userAccount);
        notification.setCreatedAt(Instant.now());
        notification.setLastModifiedAt(Instant.now());
        notification.setDeleted(false);
        notification.setState(NotificationState.NOT_RECEIVED);
        notificationRepository.save(notification);

        firebaseServices.sendNotificationToAccount(userAccount, data);
    }

    private String serializeToJson(Map<String, String> data) {
        try {
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            log.error("Failed to serialize notification data", e);
            return "{}";
        }
    }

    private Booking checkBookingRefundable(String bookingCode,
                                           Conversation conversationToCheck) {
        Booking bookingToCheck = bookingRepository.findByBookingCodeAndDeletedIsFalse(bookingCode)
                .orElseThrow(() -> new BadRequestException("Booking not found", 10020));

        DoctorSchedule doctorSchedule = bookingToCheck.getTimeSlot().getDoctorSchedule();

        if (bookingToCheck.getRefundedTransactionId() != null) {
            throw new BadRequestException("Booking is already refunded", 10021);
        }
        if (!bookingToCheck.getPatientProfile().getAccount().getUserId()
                .equals(conversationToCheck.getAccount().getUserId())) {
            throw new BadRequestException("Booking does not belong to this user", 10022);
        }
        // Can't refund if more than 7 days have passed since the appointment date
        if (doctorSchedule.getDate().plusDays(7).isBefore(LocalDate.now(DateCommon.ZONE))) {
            throw new BadRequestException("Can't refund booking after 7 days", 10023);
        }

        return bookingToCheck;
    }

    private Conversation getConversation(UUID conversationId,
                                         Account staffAccount) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new NotFoundException("Conversation not found"));

        if (staffAccount.getStaff() == null
                || conversation.getSupportAgent() == null
                || !conversation.getSupportAgent().getStaffId().equals(staffAccount.getStaff().getStaffId())) {
            throw new BadRequestException("Conversation not found", 10017);
        }

        return conversation;
    }

    private List<ConversationResponse> getConversationResponses(List<Conversation> conversations) {
        return conversations.stream().map(conversation -> {
            List<Message> messages = messageRepository
                    .findMessagesByConversationAndSequenceNumberLessThanEqualOrderBySequenceNumberDesc(
                            conversation,
                            conversation.getMaxSequenceNumber(),
                            PageRequest.of(0, 1)
                    ).getContent();
            Message lastMessage = messages.isEmpty() ? null : messages.get(0);

            return ConversationResponse.builder()
                    .conversationId(conversation.getConversationId())
                    .userName(conversation.getAccount().getFullName())
                    .avatar(conversation.getAccount().getAvatar())
                    .userId(conversation.getAccount().getUserId())
                    .lastMessage(lastMessage == null ? "" : lastMessage.getMessage())
                    .lastMessageDate(lastMessage == null ? null : lastMessage.getCreatedAt())
                    .lastMessageIsMine(lastMessage != null && lastMessage.isSupportAgent())
                    .build();
        }).toList();
    }

    private UUID sendAndNotify(Conversation conversation,
                               SendMessageRequest request,
                               boolean isStaff) {
        if (conversation.getState() == ConversationState.CLOSED) {
            throw new BadRequestException("Conversation is closed", 10019);
        }
        if (request.message() == null || request.message().isBlank()) {
            throw new BadRequestException("Message is required");
        }

        Message message = new Message();
        message.setConversation(conversation);
        message.setMessage(request.message().trim());
        message.setSupportAgent(isStaff);
        message.setSequenceNumber(conversation.getMaxSequenceNumber() + 1);
        messageRepository.save(message);

        conversation.setMaxSequenceNumber(message.getSequenceNumber());
        conversationRepository.save(conversation);

        Map<String, String> data = Map.of(
                "title", "Tin nhắn mới",
                "body", request.message(),
                "action", "chat",
                "value", "",
                "channelId", "chat"
        );

        if (isStaff) {
            firebaseServices.sendNotificationToAccount(conversation.getAccount(), data);
        }
        // Note: no notification is sent to a support agent when a patient messages —
        // worth deciding how the "someone's waiting" signal should reach agents
        // (broadcast to all agents? a dedicated queue-alert channel?).

        return conversation.getConversationId();
    }
}