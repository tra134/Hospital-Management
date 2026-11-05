package com.Hospital.api.modules.chat.service;

import com.Hospital.api.modules.chat.constant.MessageDirection;
import com.Hospital.api.modules.booking.dto.request.RefundDataRequest;
import com.Hospital.api.modules.chat.dto.request.SendMessageRequest;
import com.Hospital.api.modules.booking.dto.response.CheckBookingRefundResponse;
import com.Hospital.api.modules.chat.dto.response.ConversationResponse;
import com.Hospital.api.modules.chat.dto.response.MessagesResponse;

import java.util.List;
import java.util.UUID;

public interface IChatServices {

    UUID sendMessage(String token,
                     SendMessageRequest request);


    UUID acceptConversation(String token,
                            UUID conversationId);

    MessagesResponse getMessages(
            String token,
            UUID conversationId,
            int sequenceNumber,
            MessageDirection direction
    );

    List<ConversationResponse> getConversations(String token);


    List<ConversationResponse> getWaitingConversations(String token);

    boolean closeConversation(String token,
                              UUID conversationId);

    CheckBookingRefundResponse checkRefundBooking(
            String token,
            UUID conversationId,
            String bookingCode
    );

    boolean refundBooking(String token,
                          UUID conversationId,
                          RefundDataRequest request);
}