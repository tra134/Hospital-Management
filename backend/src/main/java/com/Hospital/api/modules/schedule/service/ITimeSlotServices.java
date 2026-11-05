package com.Hospital.api.modules.schedule.service;

import com.Hospital.api.modules.schedule.entity.TimeSlot;


public interface ITimeSlotServices {
    TimeSlot findTimeSlotByTimeSlotId(String timeSlotId);
}
