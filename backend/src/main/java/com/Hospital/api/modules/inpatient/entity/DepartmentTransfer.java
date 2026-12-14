package com.Hospital.api.modules.inpatient.entity;

import com.Hospital.api.modules.inpatient.constant.DepartmentTransferState;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.staff.entity.Staff;
import jakarta.persistence.*;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import org.hibernate.annotations.Nationalized;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * A request to move an inpatient to another department, and what came of it. Rows are never
 * removed, so the list of transfers of one admission is its department history. An accepted
 * transfer also keeps the bed fee of the room the patient left, so the bill can charge each stay
 * at the rate and for the days it really lasted.
 */
@Entity
@Table(name = "department_transfer")
@Getter
@Setter
@NoArgsConstructor
@ToString(onlyExplicitlyIncluded = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class DepartmentTransfer {

    @Id
    @EqualsAndHashCode.Include
    @ToString.Include
    private UUID departmentTransferId;

    @Enumerated(EnumType.STRING)
    @ToString.Include
    private DepartmentTransferState state;

    @Nationalized
    @Column(length = 1000)
    private String reason;

    @Nationalized
    @Column(length = 1000)
    private String rejectReason;

    private Instant requestedAt;
    private Instant respondedAt;

    // --- Filled when the transfer is accepted ---

    /** Day of the move. The old room is charged up to this day, the new room from this day. */
    private LocalDate transferDate;

    /** First day the patient stayed in the room they left. */
    private LocalDate previousRoomStartDate;

    private BigDecimal previousRoomFee;

    @Enumerated(EnumType.STRING)
    private RoomType previousRoomType;

    // --- Relationships ---
    @ManyToOne(fetch = FetchType.LAZY)
    private HospitalAdmission hospitalAdmission;

    @ManyToOne(fetch = FetchType.LAZY)
    private Department fromDepartment;

    @ManyToOne(fetch = FetchType.LAZY)
    private Department toDepartment;

    /** The doctor who asked for the transfer. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Doctor requestedBy;

    /** The doctor treating the patient before the move. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Doctor fromDoctor;

    /** The doctor who takes over. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Doctor toDoctor;

    @ManyToOne(fetch = FetchType.LAZY)
    private Room fromRoom;

    @ManyToOne(fetch = FetchType.LAZY)
    private Room toRoom;

    /** The head doctor or head nurse who accepted or rejected. */
    @ManyToOne(fetch = FetchType.LAZY)
    private Staff respondedBy;

    @PrePersist
    private void onCreate() {
        if (this.departmentTransferId == null) {
            this.departmentTransferId = UUID.randomUUID();
        }
        if (this.state == null) {
            this.state = DepartmentTransferState.REQUESTED;
        }
        if (this.requestedAt == null) {
            this.requestedAt = Instant.now();
        }
    }
}
