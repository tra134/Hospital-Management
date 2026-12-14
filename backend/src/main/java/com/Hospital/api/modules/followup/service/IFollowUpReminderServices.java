package com.Hospital.api.modules.followup.service;

import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.followup.dto.response.FollowUpReminderResponse;
import com.Hospital.api.modules.inpatient.entity.Discharge;

import java.util.List;

public interface IFollowUpReminderServices {

    /** Creates, moves or cancels the reminder for the record's re-examination date. */
    void syncFromMedicalRecord(MedicalExaminationRecord record);

    /** Same, for the re-examination date of a discharge. */
    void syncFromDischarge(Discharge discharge);

    /** The signed-in account's reminders from today on, over all its patient profiles. */
    List<FollowUpReminderResponse> getMyReminders(String authorization);

    /** Reminds patients whose visit is today or tomorrow. Returns how many were reminded. */
    int sendDueReminders();
}
