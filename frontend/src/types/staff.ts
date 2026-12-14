// Response and request shapes of the staff endpoints (doctor, nurse, cashier, pharmacist, support).
// Each comment names the backend record the shape mirrors.
import type { Gender } from './index';

export type ScheduleSession = 'MORNING' | 'AFTERNOON' | 'EVENING' | 'NIGHT';
export type MedicalExamState = 'WAITING' | 'PROCESSING' | 'DONE';
export type MedicineUnit = 'TUBE' | 'BOTTLE' | 'BOX' | 'BAG' | 'PIECE' | 'CAPSULE';

/** DoctorScheduleItemResponse (GET /doctor/doctor-schedules) */
export interface DoctorTodaySchedule {
  doctorScheduleId: string;
  roomName: string | null;
  serviceName: string | null;
  date: string;
  scheduleSession: ScheduleSession;
}

/** MedicalExaminationRecordItemResponse */
export interface ExamRecordItem {
  medicalExaminationRecordId: string;
  patientName: string | null;
  patientCode: string | null;
  symptom: string | null;
  diagnosis: string | null;
  state: MedicalExamState;
}

/** MedicalRecordPatient */
export interface ExamPatient {
  fullName: string;
  gender: Gender | null;
  dateOfBirth: string | null;
  address: string | null;
  street: string | null;
  ward: string | null;
  district: string | null;
  province: string | null;
  nationality: string | null;
  phoneNumber: string | null;
  patientCode: string | null;
}

/** DoctorMedicalRecordResponse (GET /doctor/medical-records/{id}) */
export interface DoctorExamRecord {
  patient: ExamPatient;
  createdAt: string;
  symptom: string | null;
  diagnosis: string | null;
  icd10Code: string | null;
  icd10Name: string | null;
  icd10Group: string | null;
  history: { medicalRecordId: string; date: string | null; departmentName: string | null }[];
  dateOfReExamination: string | null;
}

/** UpdateMedicalRecordRequest. dateOfReExamination is yyyy-MM-dd. */
export interface UpdateExamRecordForm {
  symptom: string;
  diagnosis: string;
  dateOfReExamination?: string;
  icd10Code?: string;
}

/** Icd10Response */
export interface Icd10Item { code: string; name: string; group: string | null; }

/** Medicine entity, returned as-is by GET /doctor/medicines and /pharmacist/medicines. */
export interface Medicine {
  medicineId: number;
  medicineName: string;
  price: number;
  quantity: number;
  unit: MedicineUnit | null;
  deleted: boolean;
}

/** AddMedicineRequest */
export interface AddMedicineForm {
  medicineId: number;
  quantity: number;
  timesPerDay: number;
  days: number;
  quantityPerTime: number;
  morning: boolean;
  noon: boolean;
  afternoon: boolean;
  evening: boolean;
  note?: string;
}

/** PatientProfileItemResponse (unmasked, for nurses) */
export interface StaffPatientProfile {
  patientProfileId: string;
  fullName: string;
  dateOfBirth: string | null;
  phoneNumber: string | null;
  identityNumber: string | null;
  gender: Gender | null;
  provinceName: string | null;
  patientCode: string | null;
  patientId: string | null;
}

/** NurseBookingItemResponse (GET /nurse/bookings/check-booking) */
export interface NurseBookingCheck {
  bookingId: string;
  bookingCode: string;
  patientProfile: StaffPatientProfile;
  queueNumber: number;
}

/** DoctorScheduleRoomResponse (GET /nurse/doctor-schedules) */
export interface NurseDoctorSchedule {
  doctorScheduleId: string;
  scheduleSession: ScheduleSession;
  doctorName: string | null;
  departmentName: string | null;
  serviceName: string | null;
  roomName: string | null;
  price: number;
  numberOfBookings: number;
  slot: number;
  date: string;
}

/** MedicalRecordItemResponse (POST /nurse/bookings) */
export interface CounterBookingResult {
  bookingCode: string;
  queueNumber: number;
  roomName: string | null;
  departmentName: string | null;
  doctorName: string | null;
  date: string | null;
  scheduleSession: ScheduleSession | null;
  price: number;
  patientName: string | null;
}

/** BillDetailsResponse (GET /cashiers/payments/{code}) */
export interface BillDetails {
  code: string;
  id: string;
  patientName: string;
  patientDateOfBirth: string | null;
  phoneNumber: string | null;
  issuedDate: string | null;
  amount: number;
  paymentType: 'MEDICAL_TEST' | 'ADVANCE_FEE' | 'DISCHARGE' | 'PRESCRIPTION' | string;
  note: string | null;
}

/** PharmacistPrescriptionResponse */
export interface PharmacistPrescription {
  prescriptionId: string;
  prescriptionCode: string;
  patientName: string | null;
  patientDateOfBirth: string | null;
  doctorName: string | null;
  departmentName: string | null;
  diagnosis: string | null;
  createdAt: string | null;
  totalCost: number;
  dispensed: boolean;
  pharmacistName: string | null;
  items: {
    prescriptionItemId: string;
    medicineId: number | null;
    medicineName: string | null;
    unit: MedicineUnit | null;
    quantity: number;
    stock: number | null;
    dosageInstruction: string | null;
    totalCost: number;
  }[];
}

/** ConversationResponse */
export interface Conversation {
  conversationId: string;
  userId: string;
  userName: string | null;
  lastMessage: string | null;
  lastMessageDate: string | null;
}

/** MessagesResponse.MessageResponse. The boolean may arrive as `isSupportAgent` or `supportAgent`. */
export interface ChatMessage {
  messageId: string;
  message: string;
  sequenceNumber: number;
  isSupportAgent?: boolean;
  supportAgent?: boolean;
  createdAt: string | null;
}

export interface ChatMessages {
  conversationId: string | null;
  conversationState: string | null;
  messages: ChatMessage[];
}

/** Routes of the staff screens. Entry screens take no params, so the dashboard can open them. */
export type StaffStackParamList = {
  DoctorToday: undefined;
  DoctorPatients: { doctorScheduleId: string; title: string };
  DoctorExam: { medicalExaminationId: string };
  DoctorPrescription: { medicalExaminationId: string; patientName: string };
  NurseCheckIn: undefined;
  NurseCounterBooking: undefined;
  CashierPayment: undefined;
  PharmacistPrescriptions: undefined;
  PharmacistPrescriptionDetail: { prescriptionId: string };
  PharmacistMedicines: undefined;
  SupportConversations: undefined;
  SupportChat: { conversationId: string; userName: string };
};
