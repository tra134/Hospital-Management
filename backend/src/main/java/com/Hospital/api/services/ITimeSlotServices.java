package com.Hospital.api.services;

import com.Hospital.api.entity.TimeSlot;


public interface ITimeSlotServices {
    TimeSlot findTimeSlotByTimeSlotId(String timeSlotId);
}
