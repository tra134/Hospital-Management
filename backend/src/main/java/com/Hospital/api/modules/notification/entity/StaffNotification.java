package com.Hospital.api.modules.notification.entity;

import com.Hospital.api.modules.notification.constant.StaffNotificationRole;
import com.Hospital.api.modules.notification.constant.StaffNotificationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.time.Instant;
import java.util.UUID;

/**
 * A message between hospital departments. A notification sent to a role or department is stored
 * once per staff member who should see it, so each person has their own read flag.
 * {@code recipientDepartmentId} and {@code recipientRole} only record how it was addressed.
 */
@Entity
@Table(name = "staff_notification", indexes = @Index(name = "idx_staff_notification_recipient",
        columnList = "recipient_staff_id, is_read, created_at"))
@Getter
@Setter
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class StaffNotification {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID staffNotificationId;

    private UUID recipientStaffId;

    private Integer recipientDepartmentId;

    @Enumerated(EnumType.STRING)
    private StaffNotificationRole recipientRole;

    @Enumerated(EnumType.STRING)
    @ToString.Include
    private StaffNotificationType type;

    @Nationalized
    private String title;

    @Nationalized
    @Column(length = 1000)
    private String content;

    /** What the notification is about, for example MEDICAL_TEST or DEPARTMENT_TRANSFER. */
    private String referenceType;

    private String referenceId;

    @Column(name = "is_read")
    private boolean read;

    private Instant readAt;

    private Instant createdAt;

    @PrePersist
    private void onCreate() {
        if (this.staffNotificationId == null) {
            this.staffNotificationId = UUID.randomUUID();
        }
        this.createdAt = Instant.now();
    }
}
