package com.Hospital.api.modules.inpatient.event;

import java.util.UUID;

/** Published when the inpatient nurse confirms a discharge. Listeners run after the change commits. */
public record DischargeConfirmedEvent(UUID hospitalAdmissionId) {
}
