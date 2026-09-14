package com.Hospital.api.services;

import com.Hospital.api.constant.MessageDirection;
import com.Hospital.api.dto.request.RefundDataRequest;
import com.Hospital.api.dto.request.chat.SendMessageRequest;
import com.Hospital.api.dto.response.CheckBookingRefundResponse;
import com.Hospital.api.dto.response.chat.ConversationResponse;
import com.Hospital.api.dto.response.chat.MessagesResponse;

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