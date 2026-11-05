package com.Hospital.api.modules.payment.service;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.payment.dto.request.OpenWalletRequest;
import com.Hospital.api.modules.payment.dto.request.TopUpWalletRequest;
import com.Hospital.api.modules.payment.dto.response.PaymentResponse;
import com.Hospital.api.modules.payment.dto.response.WalletInfoResponse;
import com.Hospital.api.modules.payment.dto.response.WalletStatisticResponse;

public interface IWalletServices {
    PaymentResponse topUpWallet(String authorization, TopUpWalletRequest request, String origin);

    boolean openWallet(String authorization, OpenWalletRequest request);

    boolean checkWalletCode(String authorization, String code);

    boolean checkWalletCode(Account account, String code);

    WalletInfoResponse getWalletInfo(String authorization);

    WalletStatisticResponse getWalletStatistic(String authorization, int month, int year);
}
