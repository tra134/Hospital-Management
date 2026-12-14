package com.Hospital.api.security;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.repository.AccountRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import org.springframework.beans.factory.annotation.Value;

import java.util.UUID;


@Service
public class CustomUserDetailsService implements UserDetailsService {
    private final AccountRepository accountRepository;

    @Value("${security.secret.hash}")
    private String secretHashPassword;

    private CustomUserDetailsService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String emailOrPhoneNumber) throws UsernameNotFoundException {
        Account account = emailOrPhoneNumber.contains("@")
                ? accountRepository.findAccountByEmailAndDeletedIsFalse(emailOrPhoneNumber)
                : accountRepository.findAccountByPhoneNumberAndDeletedIsFalse(emailOrPhoneNumber);

        if (account == null) {
            throw new UsernameNotFoundException("User not found");
        }
        return new CustomUserDetails(account, secretHashPassword);
    }

    /** Wraps an account that was already read, so login does not read it a second time. */
    public CustomUserDetails toUserDetails(Account account) {
        return new CustomUserDetails(account, secretHashPassword);
    }

    public UserDetails loadUserById(String userId) throws UsernameNotFoundException {
        Account account = accountRepository.findAccountByUserIdAndDeletedIsFalse(UUID.fromString(userId));

        if (account == null) {
            throw new UsernameNotFoundException("User not found");
        }

        return new CustomUserDetails(account, secretHashPassword);

    }

}
