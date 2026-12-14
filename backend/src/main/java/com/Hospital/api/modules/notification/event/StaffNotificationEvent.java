package com.Hospital.api.modules.notification.event;

import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;

import java.util.UUID;

/**
 * Published by the clinical services; a listener turns it into one {@code staff_notification} row
 * per staff member. Address it to one staff member, or to a role (with a department for the head roles).
 */
public record StaffNotificationEvent(
        UUID recipientStaffId,
        Integer recipientDepartmentId,
        StaffNotificationRole recipientRole,
        StaffNotificationType type,
        String title,
        String content,
        String referenceType,
        String referenceId
) {
    public static StaffNotificationEvent toStaff(UUID staffId, StaffNotificationType type, String title,
                                                 String content, String referenceType, Object referenceId) {
        return new StaffNotificationEvent(staffId, null, null, type, title, content, referenceType,
                String.valueOf(referenceId));
    }

    public static StaffNotificationEvent toRole(StaffNotificationRole role, Integer departmentId,
                                                StaffNotificationType type, String title, String content,
                                                String referenceType, Object referenceId) {
        return new StaffNotificationEvent(null, departmentId, role, type, title, content, referenceType,
                String.valueOf(referenceId));
    }
}
