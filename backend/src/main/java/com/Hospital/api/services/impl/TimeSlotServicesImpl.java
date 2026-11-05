package com.Hospital.api.services.impl;

import com.Hospital.api.entity.TimeSlot;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.repository.TimeSlotRepository;
import com.Hospital.api.services.ITimeSlotServices;
import org.springframework.stereotype.Service;

@Service
public class TimeSlotServicesImpl implements ITimeSlotServices {
    private final TimeSlotRepository timeSlotRepository;

    public TimeSlotServicesImpl(TimeSlotRepository timeSlotRepository) {
        this.timeSlotRepository = timeSlotRepository;
    }

    @Override
    public TimeSlot findTimeSlotByTimeSlotId(String timeSlotId) {
        return timeSlotRepository.findById(timeSlotId)
                .orElseThrow(() -> new NotFoundException("Time slot not found"));
    }
}