package com.Hospital.api.modules.address.service.impl;

import com.Hospital.api.modules.address.entity.Nation;
import com.Hospital.api.modules.address.repository.NationRepository;
import com.Hospital.api.modules.address.service.INationServices;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NationServicesImpl implements INationServices {
    private final NationRepository nationRepository;

    public NationServicesImpl(NationRepository nationRepository) {
        this.nationRepository = nationRepository;
    }

    @Override
    public List<Nation> findAll() {
        return nationRepository.findAll();
    }
}
