package com.Hospital.api.modules.staff.service.impl;

import com.Hospital.api.common.util.DateCommon;
import com.Hospital.api.modules.staff.constant.NurseType;
import com.Hospital.api.modules.organization.constant.RoomType;
import com.Hospital.api.modules.schedule.constant.ScheduleSession;
import com.Hospital.api.modules.schedule.constant.ScheduleType;
import com.Hospital.api.modules.account.entity.Account;
import com.Hospital.api.modules.organization.entity.Department;
import com.Hospital.api.modules.staff.entity.Nurse;
import com.Hospital.api.modules.schedule.entity.NurseSchedule;
import com.Hospital.api.modules.organization.entity.Room;
import com.Hospital.api.modules.schedule.dto.request.CreateExamNurseScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.CreateInpatientNurseScheduleRequest;
import com.Hospital.api.modules.schedule.dto.request.ExamNurseScheduleItemRequest;
import com.Hospital.api.common.dto.PaginationResponse;
import com.Hospital.api.modules.organization.dto.response.RoomResponse;
import com.Hospital.api.modules.staff.dto.response.ActiveNurseResponse;
import com.Hospital.api.modules.schedule.dto.response.DateHasInpatientScheduleResponse;
import com.Hospital.api.modules.schedule.dto.response.ExaminationNurseScheduleResponse;
import com.Hospital.api.modules.schedule.dto.response.NurseDoctorScheduleItemResponse;
import com.Hospital.api.modules.schedule.dto.response.NurseScheduleItemResponse;
import com.Hospital.api.common.exception.BadRequestException;
import com.Hospital.api.common.exception.NotFoundException;
import com.Hospital.api.modules.account.repository.AccountRepository;
import com.Hospital.api.modules.staff.repository.NurseRepository;
import com.Hospital.api.modules.schedule.repository.NurseScheduleRepository;
import com.Hospital.api.modules.organization.repository.RoomRepository;
import com.Hospital.api.security.JwtTokenProvider;
import com.Hospital.api.modules.staff.service.INurseServices;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Service
public class NurseServicesImpl implements INurseServices {

    private final NurseRepository nurseRepository;
    private final NurseScheduleRepository nurseScheduleRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final AccountRepository accountRepository;
    private final RoomRepository roomRepository;

    public NurseServicesImpl(
            NurseRepository nurseRepository,
            NurseScheduleRepository nurseScheduleRepository,
            JwtTokenProvider jwtTokenProvider,
            AccountRepository accountRepository,
            RoomRepository roomRepository
    ) {
        this.nurseRepository = nurseRepository;
        this.nurseScheduleRepository = nurseScheduleRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.accountRepository = accountRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    public List<ActiveNurseResponse> getNursesNotInDepartment() {
        return nurseRepository.findByDepartmentIsNullAndNurseTypeIsNotNullAndDeletedIsFalse().stream()
                .map(ActiveNurseResponse::from)
                .toList();
    }

    @Override
    public boolean deleteHeadNurse(UUID staffId) {
        Nurse nurse = getNurseById(staffId);
        nurse.setHeadOfDepartment(false);
        nurseRepository.save(nurse);
        return true;
    }

    @Override
    public Nurse getNurseById(UUID staffId) {
        return nurseRepository.findById(staffId)
                .orElseThrow(() -> new NotFoundException("Nurse not found"));
    }

    @Override
    public PaginationResponse<ActiveNurseResponse> getPaginationActiveNursesDepartment(
            String authorization,
            String search,
            NurseType nurseType,
            int page,
            int limit
    ) {
        Nurse headNurse = getNurseByToken(authorization);
        Department department = headNurse.getDepartment();

        int safePage = Math.max(page, 0);
        int safeLimit = Math.max(limit, 1);
        Pageable pageable = PageRequest.of(safePage, safeLimit);
        Page<Nurse> nursePage = nurseRepository
                .findByFullNameContainingAndDepartmentAndNurseTypeAndDeletedIsFalse(search, department, nurseType,
                        pageable);

        List<ActiveNurseResponse> responses = nursePage.getContent().stream()
                .map(ActiveNurseResponse::from)
                .toList();

        return PaginationResponse.<ActiveNurseResponse>builder()
                .items(responses)
                .limit(safeLimit)
                .page(safePage)
                .totalItems((int) nursePage.getTotalElements())
                .totalPages(nursePage.getTotalPages())
                .build();
    }

    @Override
    public List<RoomResponse> getRoomsDepartment(String authorization,
                                                 RoomType roomType) {
        Nurse headNurse = getNurseByToken(authorization);
        return roomRepository.findByDepartmentAndRoomTypeAndDeletedIsFalse(headNurse.getDepartment(), roomType)
                .stream()
                .map(RoomResponse::from)
                .toList();
    }

    @Override
    public List<ExaminationNurseScheduleResponse> getExaminationRoomSchedules(String authorization,
                                                                              int roomId) {
        Nurse headNurse = getNurseByToken(authorization);
        Room room = getRoomById(roomId, headNurse.getDepartment());
        if (room.getRoomType() != RoomType.EXAMINATION_ROOM) {
            throw new BadRequestException("Room is not examination room");
        }

        return nurseScheduleRepository.findByRoomAndScheduleTypeAndDeletedIsFalse(room, ScheduleType.EXAMINATION)
                .stream()
                .map(ExaminationNurseScheduleResponse::from)
                .toList();
    }

    @Override
    public boolean createExaminationRoomSchedules(String authorization,
                                                  int roomId,
                                                  CreateExamNurseScheduleRequest request) {
        Nurse headNurse = getNurseByToken(authorization);
        Room room = getRoomById(roomId, headNurse.getDepartment());
        if (room.getRoomType() != RoomType.EXAMINATION_ROOM) {
            throw new BadRequestException("Room is not examination room");
        }

        Nurse nurse = nurseRepository.findById(request.nurseId())
                .orElseThrow(() -> new NotFoundException("Nurse not found"));
        if (nurse.isDeleted() || nurse.getNurseType() != NurseType.CLINICAL_NURSE) {
            throw new NotFoundException("Nurse not found");
        }
        if (!belongsToSameDepartment(nurse, headNurse)) {
            throw new BadRequestException("Nurse is not in department");
        }

        List<NurseSchedule> nurseSchedules = new ArrayList<>();
        for (ExamNurseScheduleItemRequest item : request.schedules()) {
            nurseSchedules.add(createExaminationRoomSchedule(nurse, room, item));
        }

        nurseScheduleRepository.saveAll(nurseSchedules);
        return true;
    }

    @Override
    public boolean createInpatientRoomSchedules(String authorization,
                                                int roomId,
                                                CreateInpatientNurseScheduleRequest request) {
        Nurse headNurse = getNurseByToken(authorization);
        Room room = getRoomById(roomId, headNurse.getDepartment());
        if (room.getRoomType() != RoomType.TREATMENT_ROOM_VIP && room.getRoomType() != RoomType.TREATMENT_ROOM_STANDARD) {
            throw new BadRequestException("Room is not treatment room");
        }

        Nurse nurse = nurseRepository.findById(request.nurseId())
                .orElseThrow(() -> new NotFoundException("Nurse not found"));
        if (nurse.isDeleted() || nurse.getNurseType() != NurseType.INPATIENT_NURSE) {
            throw new NotFoundException("Nurse not found");
        }
        if (!belongsToSameDepartment(nurse, headNurse)) {
            throw new BadRequestException("Nurse is not in department");
        }

        List<NurseSchedule> nurseSchedules = new ArrayList<>();
        addInpatientSchedules(nurseSchedules, nurse, room, request.morning(), ScheduleSession.MORNING);
        addInpatientSchedules(nurseSchedules, nurse, room, request.afternoon(), ScheduleSession.AFTERNOON);
        addInpatientSchedules(nurseSchedules, nurse, room, request.evening(), ScheduleSession.EVENING);
        addInpatientSchedules(nurseSchedules, nurse, room, request.night(), ScheduleSession.NIGHT);

        nurseScheduleRepository.saveAll(nurseSchedules);
        return true;
    }

    private void addInpatientSchedules(List<NurseSchedule> target,
                                       Nurse nurse,
                                       Room room,
                                       List<LocalDate> dates,
                                       ScheduleSession session) {
        if (dates == null) {
            return;
        }
        for (LocalDate date : dates) {
            target.add(createInpatientNurseSchedule(nurse, room, date, session));
        }
    }

    @Override
    public List<NurseScheduleItemResponse> getNurseSchedules(String authorization,
                                                             Integer month,
                                                             Integer year) {
        Nurse nurse = getNurseByToken(authorization);

        if (nurse.getNurseType() == NurseType.CLINICAL_NURSE) {
            return nurse.getNurseSchedules().stream()
                    .filter(schedule -> !schedule.isDeleted() && schedule.getScheduleType() == ScheduleType.EXAMINATION)
                    .map(NurseScheduleItemResponse::from)
                    .toList();
        } else if (nurse.getNurseType() == NurseType.INPATIENT_NURSE) {
            if (month == null || year == null) {
                throw new BadRequestException("Month and year are required");
            }
            return nurseScheduleRepository.findInpatientNurseSchedule(nurse, month, year,
                            ScheduleType.INPATIENT_EXAMINATION)
                    .stream()
                    .map(NurseScheduleItemResponse::from)
                    .toList();
        }
        return List.of();
    }

    @Override
    public DateHasInpatientScheduleResponse getInpatientRoomSchedules(
            String authorization,
            UUID nurseId,
            int roomId,
            int month,
            int year
    ) {
        Nurse headNurse = getNurseByToken(authorization);

        Nurse nurse = nurseRepository.findById(nurseId)
                .orElseThrow(() -> new NotFoundException("Nurse not found"));
        if (nurse.isDeleted() || !belongsToSameDepartment(nurse, headNurse)) {
            throw new NotFoundException("Nurse not found");
        }
        if (nurse.getNurseType() != NurseType.INPATIENT_NURSE) {
            throw new BadRequestException("Nurse is not inpatient nurse");
        }

        Room room = getRoomById(roomId, nurse.getDepartment());
        if (room.getRoomType() != RoomType.TREATMENT_ROOM_VIP && room.getRoomType() != RoomType.TREATMENT_ROOM_STANDARD) {
            throw new BadRequestException("Room is not treatment room");
        }

        return new DateHasInpatientScheduleResponse(
                findScheduledDates(room, nurse, month, year, ScheduleSession.MORNING),
                findScheduledDates(room, nurse, month, year, ScheduleSession.AFTERNOON),
                findScheduledDates(room, nurse, month, year, ScheduleSession.EVENING),
                findScheduledDates(room, nurse, month, year, ScheduleSession.NIGHT)
        );
    }

    private List<LocalDate> findScheduledDates(Room room,
                                               Nurse nurse,
                                               int month,
                                               int year,
                                               ScheduleSession session) {
        return nurseScheduleRepository
                .findInpatientScheduleAlreadyScheduled(room, nurse, month, year, session,
                        ScheduleType.INPATIENT_EXAMINATION)
                .stream()
                .map(NurseSchedule::getDate)
                .toList();
    }

    @Override
    public List<NurseScheduleItemResponse> getInpatientRoomSchedulesByWeek(
            String authorization,
            int roomId,
            Integer week,
            Integer year,
            String name,
            List<ScheduleSession> scheduleSessions
    ) {
        if (scheduleSessions == null || scheduleSessions.isEmpty()) {
            scheduleSessions = List.of(ScheduleSession.MORNING, ScheduleSession.AFTERNOON, ScheduleSession.EVENING,
                    ScheduleSession.NIGHT);
        }
        Map<String, LocalDate> startAndEndOfWeek = DateCommon.getStartAndEndOfWeekAsLocalDate(week, year);
        LocalDate startOfWeek = startAndEndOfWeek.get("startOfWeek");
        LocalDate endOfWeek = startAndEndOfWeek.get("endOfWeek");

        Room room = getRoomById(roomId, getNurseByToken(authorization).getDepartment());
        if (room.getRoomType() != RoomType.TREATMENT_ROOM_VIP && room.getRoomType() != RoomType.TREATMENT_ROOM_STANDARD) {
            throw new BadRequestException("Room is not treatment room");
        }

        return nurseScheduleRepository
                .findInpatientScheduleByWeek(room, startOfWeek, endOfWeek, ScheduleType.INPATIENT_EXAMINATION, name,
                        scheduleSessions)
                .stream()
                .map(NurseScheduleItemResponse::from)
                .toList();
    }

    @Override
    public List<NurseDoctorScheduleItemResponse> getTodayExaminationSchedules(String authorization) {
        LocalDate today = LocalDate.now(DateCommon.ZONE);
        Nurse nurse = getNurseByToken(authorization);

        return nurseScheduleRepository.findTodayExaminationSchedules(nurse, today, ScheduleType.EXAMINATION)
                .stream()
                .map(NurseDoctorScheduleItemResponse::from)
                .toList();
    }

    @Override
    public boolean deleteExaminationRoomSchedule(String authorization,
                                                 UUID scheduleId) {
        Nurse nurse = getNurseByToken(authorization);
        NurseSchedule nurseSchedule = nurseScheduleRepository.findByNurseScheduleId(scheduleId)
                .orElseThrow(() -> new NotFoundException("Schedule not found"));

        if (!belongsToSameDepartment(nurseSchedule.getNurse(), nurse)) {
            throw new NotFoundException("Schedule not found");
        }

        nurseScheduleRepository.delete(nurseSchedule);
        return true;
    }

    private NurseSchedule createExaminationRoomSchedule(Nurse nurse,
                                                        Room room,
                                                        ExamNurseScheduleItemRequest item) {
        nurseScheduleRepository.findAvailableNurseSchedule(nurse, item.dayOfWeek(), item.session(),
                        ScheduleType.EXAMINATION)
                .ifPresent(existing -> {
                    throw new BadRequestException("Nurse is not available - " + existing.getRoom().getRoomName());
                });

        nurseScheduleRepository.findAvailableRoomSchedule(room, item.dayOfWeek(), item.session(),
                        ScheduleType.EXAMINATION)
                .ifPresent(existing -> {
                    throw new BadRequestException("Room is not available");
                });

        NurseSchedule nurseSchedule = new NurseSchedule();
        nurseSchedule.setNurse(nurse);
        nurseSchedule.setNurseName(nurse.getFullName());
        nurseSchedule.setRoom(room);
        nurseSchedule.setRoomName(room.getRoomName());
        nurseSchedule.setScheduleType(ScheduleType.EXAMINATION);
        nurseSchedule.setScheduleSession(item.session());
        nurseSchedule.setDayOfWeek(item.dayOfWeek());
        nurseSchedule.setDeleted(false);
        return nurseSchedule;
    }

    private NurseSchedule createInpatientNurseSchedule(Nurse nurse,
                                                       Room room,
                                                       LocalDate date,
                                                       ScheduleSession session) {
        nurseScheduleRepository.findInpatientAlreadyScheduled(room, date, nurse, session,
                        ScheduleType.INPATIENT_EXAMINATION)
                .ifPresent(existing -> {
                    throw new BadRequestException("Already scheduled");
                });

        NurseSchedule nurseSchedule = new NurseSchedule();
        nurseSchedule.setNurse(nurse);
        nurseSchedule.setNurseName(nurse.getFullName());
        nurseSchedule.setRoom(room);
        nurseSchedule.setRoomName(room.getRoomName());
        nurseSchedule.setScheduleType(ScheduleType.INPATIENT_EXAMINATION);
        nurseSchedule.setScheduleSession(session);
        nurseSchedule.setDate(date);
        nurseSchedule.setDeleted(false);
        return nurseSchedule;
    }

    @Override
    public Nurse getNurseByToken(String token) {
        token = token.substring(7);

        UUID userId = UUID.fromString(jwtTokenProvider.getUserIdFromJwt(token));
        Account account = accountRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Account not found"));
        if (account.isDeleted()) {
            throw new NotFoundException("Account not found");
        }
        if (account.getStaff() == null) {
            throw new NotFoundException("Nurse not found");
        }

        Nurse nurse = nurseRepository.findById(account.getStaff().getStaffId())
                .orElseThrow(() -> new NotFoundException("Nurse not found"));
        if (nurse.isDeleted()) {
            throw new NotFoundException("Nurse not found");
        }

        return nurse;
    }

    @Override
    public boolean deleteAllNurseSchedule(String authorization,
                                          List<UUID> scheduleIds) {
        Nurse headNurse = getNurseByToken(authorization);
        List<NurseSchedule> nurseSchedules = nurseScheduleRepository
                .findByNurseScheduleIdInAndNurse_DepartmentAndScheduleTypeAndDateGreaterThanEqual(
                        scheduleIds,
                        headNurse.getDepartment(),
                        ScheduleType.INPATIENT_EXAMINATION,
                        LocalDate.now(DateCommon.ZONE)
                );

        nurseScheduleRepository.deleteAll(nurseSchedules);
        return true;
    }

    private Room getRoomById(int roomId,
                             Department department) {
        return roomRepository.findRoomByRoomIdAndDepartmentAndDeletedIsFalse(roomId, department)
                .orElseThrow(() -> new NotFoundException("Room not found"));
    }

    private boolean belongsToSameDepartment(Nurse nurse,
                                            Nurse headNurse) {
        if (nurse.getDepartment() == null || headNurse.getDepartment() == null) {
            return false;
        }
        return nurse.getDepartment().getDepartmentId() == headNurse.getDepartment().getDepartmentId();
    }
}