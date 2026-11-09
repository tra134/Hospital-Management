package com.Hospital.api.modules.chat.controller;

import com.Hospital.api.modules.chat.constant.MessageDirection;
import com.Hospital.api.modules.booking.dto.request.RefundDataRequest;
import com.Hospital.api.modules.chat.dto.request.AcceptConversationRequest;
import com.Hospital.api.modules.chat.dto.request.SendMessageRequest;
import com.Hospital.api.common.dto.GeneralResponse;
import com.Hospital.api.modules.chat.service.IChatServices;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@PreAuthorize("hasRole('USER') or hasRole('SUPPORT_AGENT')")
public class ChatController {

    private final IChatServices chatServices;

    public ChatController(IChatServices chatServices) {
        this.chatServices = chatServices;
    }

    @PostMapping("/send-message")
    public ResponseEntity<GeneralResponse<UUID>> sendMessage(
            @RequestHeader(name = "Authorization") String token,
            @RequestBody SendMessageRequest request
    ) {
        return ok("Message sent", chatServices.sendMessage(token, request));
    }

    @PostMapping("/accept-conversation")
    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    public ResponseEntity<GeneralResponse<UUID>> acceptConversation(
            @RequestHeader(name = "Authorization") String token,
            @RequestBody AcceptConversationRequest request
    ) {
        return ok("Conversation accepted", chatServices.acceptConversation(token, request.conversationId()));
    }

    @GetMapping("/messages")
    public ResponseEntity<?> getMessages(
            @RequestHeader(name = "Authorization") String token,
            @RequestParam(name = "conversationId", required = false) UUID conversationId,
            @RequestParam(name = "sequenceNumber", defaultValue = "-1") int sequenceNumber,
            @RequestParam(name = "direction", defaultValue = "NEXT") MessageDirection direction
    ) {
        return ok("Messages retrieved", chatServices.getMessages(token, conversationId, sequenceNumber, direction));
    }

    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    @GetMapping("/conversations")
    public ResponseEntity<?> getConversations(@RequestHeader(name = "Authorization") String token) {
        return ok("Conversations retrieved", chatServices.getConversations(token));
    }

    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    @GetMapping("/waiting-conversations")
    public ResponseEntity<?> getWaitingConversations(@RequestHeader(name = "Authorization") String token) {
        return ok("Waiting conversations retrieved", chatServices.getWaitingConversations(token));
    }

    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<?> closeConversation(
            @RequestHeader(name = "Authorization") String token,
            @PathVariable UUID conversationId
    ) {
        return ok("Conversation closed", chatServices.closeConversation(token, conversationId));
    }

    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    @GetMapping("/{conversationId}/refund/check-booking/{bookingCode}")
    public ResponseEntity<?> checkRefundBooking(
            @RequestHeader(name = "Authorization") String token,
            @PathVariable UUID conversationId,
            @PathVariable String bookingCode
    ) {
        return ok("Refund check complete", chatServices.checkRefundBooking(token, conversationId, bookingCode));
    }

    @PreAuthorize("hasRole('SUPPORT_AGENT')")
    @PostMapping("/{conversationId}/refund")
    public ResponseEntity<?> refundBooking(
            @RequestHeader(name = "Authorization") String token,
            @PathVariable UUID conversationId,
            @RequestBody RefundDataRequest request
    ) {
        return ok("Refund processed", chatServices.refundBooking(token, conversationId, request));
    }

    private <T> ResponseEntity<GeneralResponse<T>> ok(String message,
                                                      T data) {
        return ResponseEntity.ok(GeneralResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .statusCode(200)
                .build());
    }
}