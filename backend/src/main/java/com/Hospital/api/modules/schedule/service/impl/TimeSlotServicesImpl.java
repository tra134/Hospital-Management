package com.Hospital.api.modules.schedule.service.impl;

import com.Hospital.api.modules.schedule.entity.TimeSlot;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.schedule.repository.TimeSlotRepository;
import com.Hospital.api.modules.schedule.service.ITimeSlotServices;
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