package com.Hospital.api.modules.followup.repository;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.followup.constant.FollowUpSource;
import com.Hospital.api.modules.followup.constant.FollowUpState;
import com.Hospital.api.modules.followup.entity.FollowUpReminder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FollowUpReminderRepository extends JpaRepository<FollowUpReminder, UUID> {

    Optional<FollowUpReminder> findBySourceTypeAndSourceId(FollowUpSource sourceType, UUID sourceId);

    // Reminders still to send whose visit is from today to tomorrow.
    List<FollowUpReminder> findByStateAndFollowUpDateBetween(FollowUpState state, LocalDate from, LocalDate to);

    List<FollowUpReminder> findByPatientProfile_AccountAndStateNotAndFollowUpDateGreaterThanEqualOrderByFollowUpDateAsc(
            Account account, FollowUpState state, LocalDate from);
}
