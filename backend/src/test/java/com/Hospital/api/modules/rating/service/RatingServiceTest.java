package com.Hospital.api.modules.rating.service;

import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.account.service.IAccountServices;
import com.Hospital.api.modules.booking.entity.Booking;
import com.Hospital.api.modules.staff.entity.Doctor;
import com.Hospital.api.modules.schedule.entity.DoctorSchedule;
import com.Hospital.api.modules.examination.entity.MedicalExaminationRecord;
import com.Hospital.api.modules.patient.entity.Patient;
import com.Hospital.api.modules.rating.entity.Rating;
import com.Hospital.api.modules.rating.dto.request.AddRatingRequest;
import com.Hospital.api.modules.rating.dto.response.RatingResponse;
import com.Hospital.api.common.exception.AccessDeniedException;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.patient.entity.PatientProfile;
import com.Hospital.api.modules.booking.repository.BookingRepository;
import com.Hospital.api.modules.staff.repository.DoctorRepository;
import com.Hospital.api.modules.rating.repository.RatingRepository;
import com.Hospital.api.modules.patient.service.IPatientServices;
import com.Hospital.api.modules.rating.service.impl.RatingServicesImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock
    private RatingRepository ratingRepository;

    @Mock
    private DoctorRepository doctorRepository;

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private IPatientServices patientServices;

    @Mock
    private IAccountServices accountServices;

    @InjectMocks
    private RatingServicesImpl ratingServices;

    private UUID bookingId;
    private UUID doctorId;
    private UUID patientId;
    private UUID staffId;
    private UUID doctorScheduleId;
    private UUID medicalExamRecordId;

    private Booking booking;
    private Account caller;
    private Doctor doctor;
    private Patient patient;
    private DoctorSchedule doctorSchedule;
    private MedicalExaminationRecord medicalExaminationRecord;

    @BeforeEach
    void setUp() {
        bookingId = UUID.randomUUID();
        doctorId = UUID.randomUUID();
        patientId = UUID.randomUUID();
        staffId = UUID.randomUUID();
        doctorScheduleId = UUID.randomUUID();
        medicalExamRecordId = UUID.randomUUID();

        doctor = new Doctor();
        doctor.setStaffId(staffId);
        doctor.setRating(4.0);

        doctorSchedule = new DoctorSchedule();
        doctorSchedule.setDoctorScheduleId(doctorScheduleId);
        doctorSchedule.setDoctor(doctor);

        medicalExaminationRecord = new MedicalExaminationRecord();
        medicalExaminationRecord.setMedicalExaminationRecordId(medicalExamRecordId);
        medicalExaminationRecord.setDoctorSchedule(doctorSchedule);

        patient = new Patient();
        patient.setPatientId(patientId);
        patient.setPatientCode("BN12345678");

        booking = new Booking();
        booking.setBookingId(bookingId);
        booking.setRated(false);
        booking.setMedicalExaminationRecord(medicalExaminationRecord);

        caller = new Account();
        caller.setUserId(UUID.randomUUID());
        lenient().when(accountServices.findAccountByToken("Bearer t")).thenReturn(caller);

        PatientProfile patientProfile = new PatientProfile();
        patientProfile.setPatient(patient);
        patientProfile.setAccount(caller);
        booking.setPatientProfile(patientProfile);
    }

    @Test
    @DisplayName("Add rating for an already rated booking should be rejected")
    void addRating_alreadyRated_throwsBadRequest() {
        AddRatingRequest request = new AddRatingRequest(5, "Again", "BN12345678", bookingId);
        booking.setRated(true);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> ratingServices.addRating("Bearer t", request))
                .isInstanceOf(BadRequestException.class);

        verify(doctorRepository, never()).save(any());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add rating without a medical examination record should be 404, not NPE")
    void addRating_noExaminationRecord_throwsNotFound() {
        AddRatingRequest request = new AddRatingRequest(5, "Early", "BN12345678", bookingId);
        booking.setMedicalExaminationRecord(null);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> ratingServices.addRating("Bearer t", request))
                .isInstanceOf(NotFoundException.class);

        verify(doctorRepository, never()).save(any());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add rating with a patient code that does not own the booking should be denied")
    void addRating_patientDoesNotOwnBooking_throwsAccessDenied() {
        AddRatingRequest request = new AddRatingRequest(5, "Not mine", "BN99999999", bookingId);
        Patient other = new Patient();
        other.setPatientId(UUID.randomUUID());
        other.setPatientCode("BN99999999");
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(patientServices.findPatientByPatientCode("BN99999999")).thenReturn(other);

        assertThatThrownBy(() -> ratingServices.addRating("Bearer t", request))
                .isInstanceOf(AccessDeniedException.class);

        verify(doctorRepository, never()).save(any());
        verify(ratingRepository, never()).save(any());
    }

    @Test
    @DisplayName("Add rating with full data should succeed")
    void addRating_success() {
        AddRatingRequest request = new AddRatingRequest(5, "Great doctor", "BN12345678", bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(patientServices.findPatientByPatientCode("BN12345678")).thenReturn(patient);
        when(ratingRepository.countByDoctorAndDeletedIsFalse(doctor)).thenReturn(2L);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        when(doctorRepository.save(any(Doctor.class))).thenReturn(doctor);
        when(ratingRepository.save(any(Rating.class))).thenReturn(new Rating());

        RatingResponse response = ratingServices.addRating("Bearer t", request);

        assertThat(response).isNotNull();
        assertThat(response.rated()).isTrue();

        verify(bookingRepository).findById(bookingId);
        verify(patientServices).findPatientByPatientCode("BN12345678");
        verify(bookingRepository).save(booking);
        verify(doctorRepository).save(doctor);
        verify(ratingRepository).save(any(Rating.class));
        assertThat(booking.isRated()).isTrue();
        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.review()).isEqualTo("Great doctor");
    }

    @Test
    @DisplayName("Add rating should update doctor average rating correctly")
    void addRating_updatesDoctorAverageRating() {
        AddRatingRequest request = new AddRatingRequest(4, "Good", "BN12345678", bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(patientServices.findPatientByPatientCode("BN12345678")).thenReturn(patient);
        when(ratingRepository.countByDoctorAndDeletedIsFalse(doctor)).thenReturn(3L);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        when(doctorRepository.save(any(Doctor.class))).thenReturn(doctor);
        when(ratingRepository.save(any(Rating.class))).thenReturn(new Rating());

        ratingServices.addRating("Bearer t", request);

        // Existing total = 4.0 * 3 = 12.0, new average = (12.0 + 4) / 4 = 4.0
        assertThat(doctor.getRating()).isEqualTo(4.0);
    }

    @Test
    @DisplayName("Add rating for non-existing booking should throw")
    void addRating_bookingNotFound_throwsException() {
        AddRatingRequest request = new AddRatingRequest(5, "Great", "BN12345678", bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingServices.addRating("Bearer t", request))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Phiếu đặt khám không tồn tại");

        verify(bookingRepository).findById(bookingId);
        verify(patientServices, never()).findPatientByPatientCode(anyString());
    }

    @Test
    @DisplayName("Add rating without review should still succeed")
    void addRating_nullReview_success() {
        AddRatingRequest request = new AddRatingRequest(3, null, "BN12345678", bookingId);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));
        when(patientServices.findPatientByPatientCode("BN12345678")).thenReturn(patient);
        when(ratingRepository.countByDoctorAndDeletedIsFalse(doctor)).thenReturn(0L);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);
        when(doctorRepository.save(any(Doctor.class))).thenReturn(doctor);
        when(ratingRepository.save(any(Rating.class))).thenReturn(new Rating());

        RatingResponse response = ratingServices.addRating("Bearer t", request);

        assertThat(response).isNotNull();
        verify(ratingRepository).save(any(Rating.class));
    }

    @Test
    @DisplayName("Get rating by booking ID should return rating data")
    void getRatingByBookingId_success() {
        Rating rating = new Rating();
        rating.setRatingPoint(5);
        rating.setReview("Excellent");
        booking.setRated(true);
        booking.setRating(rating);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        RatingResponse response = ratingServices.getRatingByBookingId(bookingId);

        assertThat(response).isNotNull();
        assertThat(response.rated()).isTrue();
        assertThat(response.rating()).isEqualTo(5);
        assertThat(response.review()).isEqualTo("Excellent");
    }

    @Test
    @DisplayName("Get rating for non-existing booking should throw")
    void getRatingByBookingId_bookingNotFound_throwsException() {
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ratingServices.getRatingByBookingId(bookingId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Phiếu đặt khám không tồn tại");

        verify(bookingRepository).findById(bookingId);
    }

    @Test
    @DisplayName("Get rating when patient has not been examined should throw")
    void getRatingByBookingId_noMedicalExaminationRecord_throwsException() {
        booking.setMedicalExaminationRecord(null);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> ratingServices.getRatingByBookingId(bookingId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Bệnh nhân chưa khám bệnh");
    }

    @Test
    @DisplayName("Get rating when patient has not rated yet should throw")
    void getRatingByBookingId_notRated_throwsException() {
        booking.setRated(false);

        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> ratingServices.getRatingByBookingId(bookingId))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("Bệnh nhân chưa đánh giá");
    }

    @Test
    @DisplayName("Rating a booking that belongs to another account is denied before anything is saved")
    void addRating_callerIsNotOwner_throwsAccessDenied() {
        AddRatingRequest request = new AddRatingRequest(5, "Not mine", "BN12345678", bookingId);
        Account stranger = new Account();
        stranger.setUserId(UUID.randomUUID());
        when(accountServices.findAccountByToken("Bearer stranger")).thenReturn(stranger);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> ratingServices.addRating("Bearer stranger", request))
                .isInstanceOf(AccessDeniedException.class);

        verify(ratingRepository, never()).save(any());
        verify(doctorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Rating a booking whose profile has no account is denied")
    void addRating_profileWithoutAccount_throwsAccessDenied() {
        AddRatingRequest request = new AddRatingRequest(5, "Orphan", "BN12345678", bookingId);
        booking.getPatientProfile().setAccount(null);
        when(bookingRepository.findById(bookingId)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> ratingServices.addRating("Bearer t", request))
                .isInstanceOf(AccessDeniedException.class);
    }
}
