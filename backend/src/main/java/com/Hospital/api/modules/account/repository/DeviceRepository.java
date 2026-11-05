package com.Hospital.api.modules.account.repository;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.entity.Device;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeviceRepository extends JpaRepository<Device, String> {

    Optional<Device> findByDeviceIdAndJwtTokenId(String deviceId, String jwtTokenId);

    // Note: does not filter deleted=false — confirm this is safe for how it's used,
    // particularly if it's involved in JWT/session validation (see checkAuthorizationDevice).
    Optional<Device> findByJwtTokenId(String jwtTokenId);

    List<Device> findDevicesByAccountAndDeletedIsFalse(Account account);

    Optional<Device> findByAccountAndJwtTokenId(Account account, String jwtTokenId);

    @Query("SELECT d FROM Device d WHERE d.account = ?1 AND d.jwtTokenId != ?2")
    List<Device> findOtherDevices(Account account, String jwtTokenId);
}