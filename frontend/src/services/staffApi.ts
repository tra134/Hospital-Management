import { apiRequest } from './api';
import type { Paginated, PrescriptionItem } from '../types';
import type {
  AddMedicineForm,
  AdmissionDetails,
  AdmissionForm,
  AdmissionInfo,
  BillDetails,
  ChatMessages,
  DailyDetail,
  DailyDetailForm,
  DischargeDetails,
  DischargeForm,
  DischargeMedicine,
  AcceptTransferForm,
  DepartmentTransfer,
  DepartmentTransferState,
  DoctorHospitalAdmission,
  DoctorTest,
  HeadDoctorMember,
  HeadTreatmentRoom,
  StaffNotification,
  HeadDoctorDaySchedule,
  HeadNurseSchedule,
  HistoryRecord,
  InpatientPatient,
  LabQueueItem,
  LabResultFile,
  LabRoom,
  LabTestRecord,
  MedicalTestState,
  QueueInfo,
  StaffDoctor,
  StaffRoom,
  TestService,
  TreatmentMedicine,
  TreatmentMedicineForm,
  TreatmentRoom,
  Conversation,
  CounterBookingResult,
  DoctorExamRecord,
  DoctorTodaySchedule,
  ExamRecordItem,
  Icd10Item,
  MedicalExamState,
  Medicine,
  NurseBookingCheck,
  NurseDoctorSchedule,
  PharmacistPrescription,
  StaffPatientProfile,
  UpdateExamRecordForm,
} from '../types/staff';

const q = encodeURIComponent;
const RECORDS = '/doctor/medical-records';

export const doctorApi = {
  todaySchedules: () => apiRequest<DoctorTodaySchedule[]>('/doctor/doctor-schedules'),

  countRecords: (doctorScheduleId: string) =>
    apiRequest<{ waiting: string; processing: string }>(
      `/doctor/doctor-schedules/${doctorScheduleId}/medical-records/count`
    ),

  /** page is 0-based here, unlike /doctors. */
  records: (doctorScheduleId: string, state: MedicalExamState, patientName = '', page = 0, size = 20) =>
    apiRequest<Paginated<ExamRecordItem>>(
      `/doctor/doctor-schedules/${doctorScheduleId}/medical-records?state=${state}` +
        `&patientName=${q(patientName)}&page=${page}&size=${size}`
    ),

  accept: (medicalExaminationId: string, doctorScheduleId: string) =>
    apiRequest<ExamRecordItem>(`${RECORDS}/${medicalExaminationId}/accept/${doctorScheduleId}`, {
      method: 'PUT',
    }),

  record: (medicalExaminationId: string) =>
    apiRequest<DoctorExamRecord>(`${RECORDS}/${medicalExaminationId}`),

  updateRecord: (medicalExaminationId: string, form: UpdateExamRecordForm) =>
    apiRequest<DoctorExamRecord>(`${RECORDS}/${medicalExaminationId}`, {
      method: 'PUT',
      body: JSON.stringify(form),
    }),

  complete: (medicalExaminationId: string) =>
    apiRequest<ExamRecordItem>(`${RECORDS}/${medicalExaminationId}/complete`, { method: 'PUT' }),

  prescription: (medicalExaminationId: string) =>
    apiRequest<PrescriptionItem[]>(`${RECORDS}/${medicalExaminationId}/medicines`),

  addMedicine: (medicalExaminationId: string, form: AddMedicineForm) =>
    apiRequest<PrescriptionItem[]>(`${RECORDS}/${medicalExaminationId}/medicines`, {
      method: 'POST',
      body: JSON.stringify(form),
    }),

  removeMedicine: (medicalExaminationId: string, prescriptionItemId: string) =>
    apiRequest<PrescriptionItem[]>(
      `${RECORDS}/${medicalExaminationId}/medicines/${prescriptionItemId}`,
      { method: 'DELETE' }
    ),

  medicines: (query: string, limit = 10) =>
    apiRequest<Medicine[]>(`/doctor/medicines?q=${q(query)}&limit=${limit}`),

  tests: (medicalExaminationId: string) =>
    apiRequest<DoctorTest[]>(`${RECORDS}/${medicalExaminationId}/medical-test`),

  testServices: () => apiRequest<TestService[]>('/doctor/medical-tests'),

  createTest: (medicalExaminationId: string, serviceId: number, note?: string) =>
    apiRequest<DoctorTest[]>(`${RECORDS}/${medicalExaminationId}/medical-test`, {
      method: 'POST',
      body: JSON.stringify({ serviceId, note }),
    }),

  deleteTest: (medicalExaminationId: string, medicalTestId: string) =>
    apiRequest<DoctorTest[]>(`${RECORDS}/${medicalExaminationId}/medical-test/${medicalTestId}`, {
      method: 'DELETE',
    }),

  admit: (medicalExaminationId: string, form: AdmissionForm) =>
    apiRequest<AdmissionInfo>(`${RECORDS}/${medicalExaminationId}/hospital-admission`, {
      method: 'POST',
      body: JSON.stringify(form),
    }),

  history: (medicalExaminationId: string, historyId: string) =>
    apiRequest<HistoryRecord>(`${RECORDS}/${medicalExaminationId}/history/${historyId}`),

  icd10: (query: string, limit = 10) =>
    apiRequest<Icd10Item[]>(`/icd10?q=${q(query)}&limit=${limit}`),
};

export const nurseApi = {
  checkBooking: (bookingCode: string, roomId: number) =>
    apiRequest<NurseBookingCheck>(
      `/nurse/bookings/check-booking?bookingCode=${q(bookingCode)}&roomId=${roomId}`
    ),

  /** For a booking whose profile already has a patient code. */
  checkInPatient: (bookingCode: string, roomId: number) =>
    apiRequest<ExamRecordItem>('/nurse/medical-exams/patient', {
      method: 'POST',
      body: JSON.stringify({ bookingCode, roomId }),
    }),

  /** First visit: the backend creates the patient code. identityNumber is optional. */
  checkInNewPatient: (bookingCode: string, roomId: number, identityNumber?: string) =>
    apiRequest<ExamRecordItem>('/nurse/medical-exams/non-patient', {
      method: 'POST',
      body: JSON.stringify({ bookingCode, roomId, identityNumber }),
    }),

  searchProfiles: (patientName: string, identityNumber = '') =>
    apiRequest<StaffPatientProfile[]>(
      `/nurse/patient-profiles?patientName=${q(patientName)}&identityNumber=${q(identityNumber)}`
    ),

  doctorSchedules: (departmentId: number) =>
    apiRequest<NurseDoctorSchedule[]>(`/nurse/doctor-schedules?departmentId=${departmentId}`),

  createBooking: (patientProfileId: string, doctorScheduleId: string) =>
    apiRequest<CounterBookingResult>('/nurse/bookings', {
      method: 'POST',
      body: JSON.stringify({ patientProfileId, doctorScheduleId }),
    }),
};

export const cashierApi = {
  bill: (paymentCode: string) => apiRequest<BillDetails>(`/cashiers/payments/${q(paymentCode)}`),

  // The endpoint requires an `origin` header. Browsers replace it with the page origin;
  // native apps have none, so the app scheme is sent instead.
  payCash: (paymentCode: string) =>
    apiRequest<{ paymentMethod: 'CASH'; success: boolean }>('/cashiers/payments', {
      method: 'POST',
      headers: { origin: 'hospitalmanagement://' },
      body: JSON.stringify({ paymentCode, paymentMethod: 'CASH' }),
    }),
};

export const pharmacistApi = {
  /** page is 1-based. */
  pending: (page = 1, limit = 10) =>
    apiRequest<Paginated<PharmacistPrescription>>(
      `/pharmacist/prescriptions?page=${page}&limit=${limit}`
    ),

  prescription: (prescriptionId: string) =>
    apiRequest<PharmacistPrescription>(`/pharmacist/prescriptions/${prescriptionId}`),

  dispense: (prescriptionId: string) =>
    apiRequest<PharmacistPrescription>(`/pharmacist/prescriptions/${prescriptionId}/dispense`, {
      method: 'PUT',
    }),

  medicines: (query: string, limit = 20) =>
    apiRequest<Medicine[]>(`/pharmacist/medicines?q=${q(query)}&limit=${limit}`),
};

export const supportApi = {
  waiting: () => apiRequest<Conversation[]>('/chat/waiting-conversations'),
  mine: () => apiRequest<Conversation[]>('/chat/conversations'),

  accept: (conversationId: string) =>
    apiRequest<string>('/chat/accept-conversation', {
      method: 'POST',
      body: JSON.stringify({ conversationId }),
    }),

  /** Latest page of messages (sequenceNumber -1 = from the newest, going back). */
  messages: (conversationId: string) =>
    apiRequest<ChatMessages>(
      `/chat/messages?conversationId=${conversationId}&sequenceNumber=-1&direction=PREVIOUS`
    ),

  send: (conversationId: string, message: string) =>
    apiRequest<string>('/chat/send-message', {
      method: 'POST',
      body: JSON.stringify({ conversationId, message }),
    }),

  close: (conversationId: string) =>
    apiRequest<boolean>(`/chat/${conversationId}`, { method: 'DELETE' }),
};

const LAB = '/doctor/medical-tests';

export const labApi = {
  rooms: () => apiRequest<LabRoom[]>(`${LAB}/lab-rooms`),

  /** page is 0-based. */
  queue: (roomId: number, state: MedicalTestState, search = '', page = 0, size = 10) =>
    apiRequest<Paginated<LabQueueItem>>(
      `${LAB}/lab-rooms/${roomId}?state=${state}&search=${q(search)}&page=${page}&size=${size}`
    ),

  accept: (medicalTestId: string) => apiRequest<unknown>(`${LAB}/${medicalTestId}/accept`, { method: 'PUT' }),

  record: (medicalTestId: string) => apiRequest<LabTestRecord>(`${LAB}/${medicalTestId}`),

  /** Multipart: apiRequest leaves Content-Type to the runtime for a FormData body. */
  complete: (medicalTestId: string, testResult: string, file?: LabResultFile) => {
    const body = new FormData();
    body.append('testResult', testResult);
    // The three-argument append (with a file name) is the web signature; the RN typings lack it.
    if (file) (body as unknown as { append(k: string, v: Blob, name: string): void }).append('file', file.file, file.name);
    return apiRequest<boolean>(`${LAB}/${medicalTestId}/complete`, {
      method: 'PUT',
      body,
    });
  },
};

const INPATIENT = '/inpatient-nurse';
const stay = (hospitalizationId: string) => `${INPATIENT}/hospitalization/${hospitalizationId}`;

export const inpatientApi = {
  rooms: () => apiRequest<StaffRoom[]>(`${INPATIENT}/treatment-room`),

  patients: (roomId: number, patientName = '') =>
    apiRequest<InpatientPatient[]>(
      `${INPATIENT}/treatment-room/${roomId}/patients?patientName=${q(patientName)}`
    ),

  info: (hospitalizationId: string) => apiRequest<AdmissionInfo>(`${stay(hospitalizationId)}/general-info`),

  /** date is yyyy-MM-dd. */
  daily: (hospitalizationId: string, date: string) =>
    apiRequest<DailyDetail>(`${stay(hospitalizationId)}/details?date=${date}`),

  saveDaily: (hospitalizationId: string, form: DailyDetailForm) =>
    apiRequest<DailyDetail>(`${stay(hospitalizationId)}/details`, {
      method: 'POST',
      body: JSON.stringify(form),
    }),

  medicines: (hospitalizationId: string, date: string) =>
    apiRequest<TreatmentMedicine[]>(`${stay(hospitalizationId)}/medicines?date=${date}`),

  addMedicine: (hospitalizationId: string, form: TreatmentMedicineForm) =>
    apiRequest<unknown>(`${stay(hospitalizationId)}/medicines`, {
      method: 'POST',
      body: JSON.stringify(form),
    }),

  removeMedicine: (hospitalizationId: string, treatmentMedicineId: string, fromTomorrow = false) =>
    apiRequest<unknown>(
      `${stay(hospitalizationId)}/medicines/${treatmentMedicineId}?tomorrow=${fromTomorrow}`,
      { method: 'DELETE' }
    ),

  tests: (hospitalizationId: string, date: string) =>
    apiRequest<DoctorTest[]>(`${stay(hospitalizationId)}/medical-tests-by-date?date=${date}`),

  testServices: () => apiRequest<TestService[]>(`${INPATIENT}/medical-test-services`),

  createTest: (hospitalizationId: string, serviceId: number, note?: string) =>
    apiRequest<boolean>(`${stay(hospitalizationId)}/medical-tests`, {
      method: 'POST',
      body: JSON.stringify({ serviceId, note }),
    }),

  deleteTest: (hospitalizationId: string, medicalTestId: string) =>
    apiRequest<boolean>(`${stay(hospitalizationId)}/medical-tests/${medicalTestId}`, { method: 'DELETE' }),

  doctors: () => apiRequest<StaffDoctor[]>(`${INPATIENT}/doctors`),

  discharge: (hospitalizationId: string) =>
    apiRequest<DischargeDetails>(`${stay(hospitalizationId)}/discharge`),

  saveDischarge: (hospitalizationId: string, form: DischargeForm) =>
    apiRequest<DischargeDetails>(`${stay(hospitalizationId)}/discharge`, {
      method: 'PUT',
      body: JSON.stringify(form),
    }),

  /** The backend confirms with GET. */
  confirmDischarge: (hospitalizationId: string) =>
    apiRequest<boolean>(`${stay(hospitalizationId)}/discharge-confirm`),

  dischargeMedicines: (hospitalizationId: string) =>
    apiRequest<DischargeMedicine[]>(`${stay(hospitalizationId)}/discharge-medicines`),

  addDischargeMedicine: (hospitalizationId: string, form: AddMedicineForm) =>
    apiRequest<unknown>(`${stay(hospitalizationId)}/discharge-medicines`, {
      method: 'POST',
      body: JSON.stringify(form),
    }),

  removeDischargeMedicine: (hospitalizationId: string, prescriptionItemId: string) =>
    apiRequest<unknown>(`${stay(hospitalizationId)}/discharge-medicines/${prescriptionItemId}`, {
      method: 'DELETE',
    }),

  searchMedicines: (query: string, limit = 10) =>
    apiRequest<Medicine[]>(`/doctor/medicines?q=${q(query)}&limit=${limit}`),
};

const ADMISSIONS = '/nurse/hospital-admissions';

export const bedApi = {
  treatmentRooms: (roomType = 'TREATMENT_ROOM_STANDARD') =>
    apiRequest<TreatmentRoom[]>(`${ADMISSIONS}/treatment-rooms?roomType=${roomType}`),

  admission: (hospitalAdmissionCode: string) =>
    apiRequest<AdmissionDetails>(`${ADMISSIONS}/${q(hospitalAdmissionCode)}`),

  assign: (roomId: number, hospitalAdmissionCode: string) =>
    apiRequest<boolean>(ADMISSIONS, {
      method: 'POST',
      body: JSON.stringify({ roomId, hospitalAdmissionCode }),
    }),
};

export const queueApi = {
  get: (doctorScheduleId: string) =>
    apiRequest<QueueInfo>(`/nurse/queue-number-schedules/${doctorScheduleId}`),

  next: (doctorScheduleId: string) =>
    apiRequest<QueueInfo>(`/nurse/queue-number-schedules/${doctorScheduleId}`, { method: 'POST' }),
};

/** Read-only schedule views of the department heads. date is yyyy-MM-dd. */
export const headScheduleApi = {
  doctorRooms: () => apiRequest<StaffRoom[]>('/head-doctor/schedules/examination-rooms'),

  doctorDay: (roomId: number, date: string) =>
    apiRequest<HeadDoctorDaySchedule>(`/head-doctor/schedules?roomId=${roomId}&date=${date}`),

  nurseRooms: () => apiRequest<StaffRoom[]>('/head-nurse/schedules/rooms?roomType=EXAMINATION_ROOM'),

  nurseRoomWeek: (roomId: number) =>
    apiRequest<HeadNurseSchedule[]>(`/head-nurse/schedules/rooms/${roomId}/examination-room-schedules`),
};

/** The doctor's own inpatients (a head doctor sees the department). Page numbers start at 1. */
export const doctorAdmissionApi = {
  list: (page = 1, limit = 10) =>
    apiRequest<Paginated<DoctorHospitalAdmission>>(
      `/doctor/hospital-admissions?state=BEING_TREATED&page=${page}&limit=${limit}`,
    ),
};

const TRANSFERS = '/department-transfers';

/** Page numbers start at 1 here. */
export const transferApi = {
  request: (hospitalAdmissionId: string, toDepartmentId: number, reason: string) =>
    apiRequest<DepartmentTransfer>(TRANSFERS, {
      method: 'POST',
      body: JSON.stringify({ hospitalAdmissionId, toDepartmentId, reason }),
    }),

  incoming: (state?: DepartmentTransferState, page = 1, limit = 10) =>
    apiRequest<Paginated<DepartmentTransfer>>(`${TRANSFERS}/incoming${transferQuery(state, page, limit)}`),

  outgoing: (state?: DepartmentTransferState, page = 1, limit = 10) =>
    apiRequest<Paginated<DepartmentTransfer>>(`${TRANSFERS}/outgoing${transferQuery(state, page, limit)}`),

  accept: (departmentTransferId: string, form: AcceptTransferForm) =>
    apiRequest<DepartmentTransfer>(`${TRANSFERS}/${departmentTransferId}/accept`, {
      method: 'PUT',
      body: JSON.stringify(form),
    }),

  reject: (departmentTransferId: string, reason: string) =>
    apiRequest<DepartmentTransfer>(`${TRANSFERS}/${departmentTransferId}/reject`, {
      method: 'PUT',
      body: JSON.stringify({ reason }),
    }),

  history: (hospitalAdmissionId: string) =>
    apiRequest<DepartmentTransfer[]>(`${TRANSFERS}/admission/${hospitalAdmissionId}`),

  /** Rooms and doctors a head doctor can pick; a head nurse uses inpatientApi.treatmentRooms / doctors. */
  headDoctorRooms: () => apiRequest<HeadTreatmentRoom[]>('/head-doctor/schedules/treatment-rooms'),
  headDoctorMembers: () => apiRequest<HeadDoctorMember[]>('/head-doctor/schedules/active-doctors'),
};

function transferQuery(state: DepartmentTransferState | undefined, page: number, limit: number) {
  return `?${state ? `state=${state}&` : ''}page=${page}&limit=${limit}`;
}

const NOTIFICATIONS = '/staff-notifications';

export const notificationApi = {
  list: (unreadOnly = false, page = 1, limit = 10) =>
    apiRequest<Paginated<StaffNotification>>(`${NOTIFICATIONS}?unreadOnly=${unreadOnly}&page=${page}&limit=${limit}`),

  unreadCount: () => apiRequest<{ unread: number }>(`${NOTIFICATIONS}/unread-count`),

  markRead: (staffNotificationId: string) =>
    apiRequest<boolean>(`${NOTIFICATIONS}/${staffNotificationId}/read`, { method: 'PUT' }),

  markAllRead: () => apiRequest<{ updated: number }>(`${NOTIFICATIONS}/read-all`, { method: 'PUT' }),
};
