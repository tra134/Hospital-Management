package com.Hospital.api.modules.notification.service.impl;

import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.integration.firebase.AccountPushSender;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.dto.response.StaffNotificationResponse;
import com.Hospital.api.modules.notification.entity.StaffNotification;
import com.Hospital.api.modules.notification.event.StaffNotificationEvent;
import com.Hospital.api.modules.notification.repository.StaffNotificationRepository;
import com.Hospital.api.modules.notification.service.IStaffNotificationServices;
import com.Hospital.api.modules.staff.entity.Staff;
import com.Hospital.api.modules.staff.repository.CashierRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.staff.repository.LaboratoryTechnicianRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import com.Hospital.api.modules.staff.repository.PharmacistRepository;
import com.Hospital.api.modules.staff.repository.StaffRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
public class StaffNotificationServicesImpl implements IStaffNotificationServices {
    private final IAccountServices accountServices;
    private final StaffNotificationRepository notificationRepository;
    private final StaffRepository staffRepository;
    private final DoctorRepository doctorRepository;
    private final NurseRepository nurseRepository;
    private final PharmacistRepository pharmacistRepository;
    private final CashierRepository cashierRepository;
    private final LaboratoryTechnicianRepository laboratoryTechnicianRepository;
    private final AccountPushSender pushSender;

    public StaffNotificationServicesImpl(
            IAccountServices accountServices,
            StaffNotificationRepository notificationRepository,
            StaffRepository staffRepository,
            DoctorRepository doctorRepository,
            NurseRepository nurseRepository,
            PharmacistRepository pharmacistRepository,
            CashierRepository cashierRepository,
            LaboratoryTechnicianRepository laboratoryTechnicianRepository,
            AccountPushSender pushSender
    ) {
        this.accountServices = accountServices;
        this.notificationRepository = notificationRepository;
        this.staffRepository = staffRepository;
        this.doctorRepository = doctorRepository;
        this.nurseRepository = nurseRepository;
        this.pharmacistRepository = pharmacistRepository;
        this.cashierRepository = cashierRepository;
        this.laboratoryTechnicianRepository = laboratoryTechnicianRepository;
        this.pushSender = pushSender;
    }

    @Override
    @Transactional(readOnly = true)
    public PaginationResponse<StaffNotificationResponse> getNotifications(String authorization, boolean unreadOnly,
                                                                          int page, int limit) {
        UUID staffId = currentStaffId(authorization);
        int safeLimit = Math.max(limit, 1);
        Pageable pageable = PageRequest.of(Math.max(page - 1, 0), safeLimit);
        Page<StaffNotification> result = unreadOnly
                ? notificationRepository.findByRecipientStaffIdAndReadFalseOrderByCreatedAtDesc(staffId, pageable)
                : notificationRepository.findByRecipientStaffIdOrderByCreatedAtDesc(staffId, pageable);

        return PaginationResponse.<StaffNotificationResponse>builder()
                .page(Math.max(page, 1))
                .limit(safeLimit)
                .totalPages(result.getTotalPages())
                .totalItems((int) result.getTotalElements())
                .items(result.getContent().stream().map(StaffNotificationResponse::from).toList())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public long countUnread(String authorization) {
        return notificationRepository.countByRecipientStaffIdAndReadFalse(currentStaffId(authorization));
    }

    @Override
    @Transactional
    public void markAsRead(String authorization, UUID staffNotificationId) {
        UUID staffId = currentStaffId(authorization);
        StaffNotification notification = notificationRepository
                .findByStaffNotificationIdAndRecipientStaffId(staffNotificationId, staffId)
                .orElseThrow(() -> new BadRequestException("Notification not found", 404));
        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notificationRepository.save(notification);
        }
    }

    @Override
    @Transactional
    public int markAllAsRead(String authorization) {
        return notificationRepository.markAllRead(currentStaffId(authorization), Instant.now());
    }

    @Override
    public int deliver(StaffNotificationEvent event) {
        List<Staff> recipients = resolveRecipients(event);
        if (recipients.isEmpty()) {
            log.info("No recipient for staff notification {} ({})", event.type(), event.recipientRole());
            return 0;
        }

        List<StaffNotification> rows = new ArrayList<>();
        for (Staff staff : recipients) {
            StaffNotification row = new StaffNotification();
            row.setRecipientStaffId(staff.getStaffId());
            row.setRecipientDepartmentId(event.recipientDepartmentId());
            row.setRecipientRole(event.recipientRole());
            row.setType(event.type());
            row.setTitle(cut(event.title(), 255));
            row.setContent(cut(event.content(), 1000));
            row.setReferenceType(event.referenceType());
            row.setReferenceId(event.referenceId());
            rows.add(row);
        }
        notificationRepository.saveAll(rows);

        for (int i = 0; i < rows.size(); i++) {
            push(recipients.get(i), rows.get(i));
        }
        return rows.size();
    }

    // Keeps long text, such as a transfer reason, inside the column.
    private static String cut(String text, int max) {
        return text == null || text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    // Push is best effort: a missing account, no device token or Firebase being off is not an error.
    private void push(Staff staff, StaffNotification row) {
        try {
            Map<String, String> data = new LinkedHashMap<>();
            data.put("type", row.getType().name());
            data.put("referenceType", String.valueOf(row.getReferenceType()));
            data.put("referenceId", String.valueOf(row.getReferenceId()));
            pushSender.push(staff.getAccount(), row.getTitle(), row.getContent(), data);
        } catch (Exception e) {
            log.warn("Push of staff notification to {} failed", staff.getStaffId(), e);
        }
    }

    private List<Staff> resolveRecipients(StaffNotificationEvent event) {
        if (event.recipientStaffId() != null) {
            return staffRepository.findById(event.recipientStaffId())
                    .filter(staff -> !staff.isDeleted())
                    .map(staff -> List.of(staff))
                    .orElseGet(List::of);
        }
        StaffNotificationRole role = event.recipientRole();
        if (role == null) {
            return List.of();
        }
        Integer departmentId = event.recipientDepartmentId();
        List<? extends Staff> staff = switch (role) {
            case LABORATORY_TECHNICIAN -> laboratoryTechnicianRepository.findByDeletedIsFalse();
            case PHARMACIST -> pharmacistRepository.findByDeletedIsFalse();
            case CASHIER -> cashierRepository.findByDeletedIsFalse();
            case HEAD_DOCTOR -> departmentId == null ? List.<Staff>of()
                    : doctorRepository.findByDepartment_DepartmentIdAndHeadOfDepartmentIsTrueAndDeletedIsFalse(
                    departmentId);
            case HEAD_NURSE -> departmentId == null ? List.<Staff>of()
                    : nurseRepository.findByDepartment_DepartmentIdAndHeadOfDepartmentIsTrueAndDeletedIsFalse(
                    departmentId);
        };
        return new ArrayList<>(staff);
    }

    private UUID currentStaffId(String authorization) {
        Account account = accountServices.findAccountByToken(authorization);
        if (account == null) {
            throw new BadRequestException("Invalid token", 401);
        }
        if (account.getStaff() == null) {
            throw new BadRequestException("Only staff have staff notifications", 403);
        }
        return account.getStaff().getStaffId();
    }
}
