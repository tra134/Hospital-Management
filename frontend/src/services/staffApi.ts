import { apiRequest } from './api';
import type { Paginated, PrescriptionItem } from '../types';
import type {
  AddMedicineForm,
  BillDetails,
  ChatMessages,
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
