package com.Hospital.api.modules.rating.service.impl;

import com.Hospital.api.modules.rating.dto.request.AddRatingRequest;
import com.Hospital.api.modules.rating.dto.response.RatingResponse;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.rating.entity.Rating;
import com.Hospital.api.common.exception.AccessDeniedException;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.rating.repository.RatingRepository;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.rating.service.IRatingServices;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class RatingServicesImpl implements IRatingServices {

    private final RatingRepository ratingRepository;
    private final DoctorRepository doctorRepository;
    private final BookingRepository bookingRepository;
    private final IPatientServices patientServices;
    private final IAccountServices accountServices;

    public RatingServicesImpl(
            RatingRepository ratingRepository,
            DoctorRepository doctorRepository,
            BookingRepository bookingRepository,
            IPatientServices patientServices,
            IAccountServices accountServices
    ) {
        this.ratingRepository = ratingRepository;
        this.doctorRepository = doctorRepository;
        this.bookingRepository = bookingRepository;
        this.patientServices = patientServices;
        this.accountServices = accountServices;
    }

    @Override
    @Transactional
    public RatingResponse addRating(String authorization, AddRatingRequest request) {
        Account account = accountServices.findAccountByToken(authorization);
        Booking booking = bookingRepository.findById(request.bookingId())
                .orElseThrow(() -> new NotFoundException("Phiếu đặt khám không tồn tại"));
        // Only the account that owns the booked profile may rate it.
        PatientProfile bookedProfile = booking.getPatientProfile();
        if (bookedProfile == null || bookedProfile.getAccount() == null
                || !bookedProfile.getAccount().getUserId().equals(account.getUserId())) {
            throw new AccessDeniedException("Phiếu đặt khám không thuộc về tài khoản này");
        }
        if (booking.isRated()) {
            throw new BadRequestException("Phiếu đặt khám đã được đánh giá");
        }
        if (booking.getMedicalExaminationRecord() == null) {
            throw new NotFoundException("Bệnh nhân chưa khám bệnh");
        }
        Doctor doctor = booking.getMedicalExaminationRecord().getDoctorSchedule().getDoctor();
        Patient patient = patientServices.findPatientByPatientCode(request.patientCode());
        if (booking.getPatientProfile() == null
                || booking.getPatientProfile().getPatient() == null
                || !patient.getPatientId().equals(booking.getPatientProfile().getPatient().getPatientId())) {
            throw new AccessDeniedException("Phiếu đặt khám không thuộc về bệnh nhân này");
        }

        Rating rating = new Rating();
        rating.setDoctor(doctor);
        rating.setPatient(patient);
        rating.setReview(request.review());
        rating.setBooking(booking);
        rating.setRatingPoint(request.rating());

        updateDoctorAverageRating(doctor, request.rating());

        booking.setRated(true);
        bookingRepository.save(booking);
        ratingRepository.save(rating);
        booking.setRating(rating);

        return RatingResponse.from(booking);
    }

    private void updateDoctorAverageRating(Doctor doctor,
                                           int newRating) {
        long existingRatingCount = ratingRepository.countByDoctorAndDeletedIsFalse(doctor);
        double currentTotal = doctor.getRating() * existingRatingCount;
        double newAverage = (currentTotal + newRating) / (existingRatingCount + 1);

        doctor.setRating(Math.round(newAverage * 10) / 10.0);
        doctorRepository.save(doctor);
    }

    @Override
    public RatingResponse getRatingByBookingId(UUID bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new NotFoundException("Phiếu đặt khám không tồn tại"));

        if (booking.getMedicalExaminationRecord() == null) {
            throw new NotFoundException("Bệnh nhân chưa khám bệnh");
        }
        if (!booking.isRated()) {
            throw new NotFoundException("Bệnh nhân chưa đánh giá");
        }

        return RatingResponse.from(booking);
    }
}