package com.Hospital.api.modules.payment.event;

import java.util.UUID;

/** Published when a discharge payment succeeds. Listeners run after the payment commits. */
public record DischargePaidEvent(UUID transactionId) {
}
