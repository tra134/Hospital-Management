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
  /** DONE means the doctor finished the visit; the backend then refuses edits. */
  state: MedicalExamState;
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
export type MedicalTestState = 'WAITING' | 'PROCESSING' | 'DONE';

/** LabRoomResponse (GET /doctor/medical-tests/lab-rooms) */
export interface LabRoom {
  roomId: number;
  roomName: string;
  serviceName: string | null;
  current: number;
  total: number;
}

/** SearchMedicalTestResponse */
export interface LabQueueItem {
  medicalTestId: string;
  patientName: string;
  patientCode: string | null;
  note: string | null;
  serviceName: string;
  queueNumber: number;
  state: MedicalTestState;
  paid: boolean;
}

/** MedicalTestRecordResponse */
export interface LabTestRecord {
  medicalTestId: string;
  patientName: string;
  patientGender: Gender | null;
  patientDateOfBirth: string | null;
  patientCode: string | null;
  patientAddress: string | null;
  patientPhoneNumber: string | null;
  note: string | null;
  serviceName: string | null;
  queueNumber: number;
  state: MedicalTestState;
}

/** A file picked on the web for the multipart complete request. */
export interface LabResultFile { name: string; file: Blob }

/** MedicalServiceResponse */
export interface TestService {
  serviceId: number;
  serviceName: string;
  price: number;
}

/** DoctorMedicalTestResponse */
export interface DoctorTest {
  medicalTestId: string;
  medicalTestCode: string | null;
  serviceName: string;
  note: string | null;
  date: string | null;
  price: number | null;
  resultUrl: string | null;
  testResult: string | null;
  queueNumber: number;
  roomName: string | null;
}

/** HospitalAdmissionRequest */
export interface AdmissionForm {
  admissionDate: string;
  diagnosis: string;
  symptom: string;
  underlyingDisease?: string;
  historyOfAllergy?: string;
  icd10Code?: string;
}

/** HistoryMedicalRecordResponse */
export interface HistoryRecord {
  createdAt: string | null;
  symptom: string | null;
  diagnosis: string | null;
  date: string | null;
  doctorName: string | null;
  medicalTests: DoctorTest[];
  prescriptionItems: { prescriptionItemId: string; medicineName: string | null; quantity: number; dosageInstruction: string | null }[] | null;
  reExaminationDate: string | null;
}

/** QueueBookingResponse */
export interface QueueInfo {
  currentQueueNumber: number;
  maxQueueNumber: number;
  leftQueueNumber: number;
  roomName: string | null;
  departmentName: string | null;
  queueBookingItems: { queueNumber: number; fullName: string }[];
}

/** RoomResponse */
export interface StaffRoom {
  roomId: number;
  roomName: string;
  description: string | null;
  capacity: number;
  beingUsed: number;
}

/** InpatientPatientResponse */
export interface InpatientPatient {
  hospitalAdmissionId: string;
  patientCode: string | null;
  patientName: string | null;
  admissionDate: string | null;
}

/** TreatmentRoomDetailsResponse */
export interface TreatmentRoom {
  roomId: number;
  roomName: string;
  roomDescription: string | null;
  capacity: number;
  beingUsed: number;
}

/** HospitalAdmissionDetailsRequest (GET /nurse/hospital-admissions/{code}) */
export interface AdmissionDetails {
  hospitalAdmissionId: string;
  hospitalAdmissionCode: string;
  patientName: string | null;
  patientCode: string | null;
  doctorName: string | null;
  diagnosis: string | null;
  symptom: string | null;
  admissionDate: string | null;
  /** True while the patient waits for a bed. */
  paid: boolean;
}

/** HospitalAdmissionResponse (general-info) */
export interface AdmissionInfo {
  hospitalAdmissionId: string;
  hospitalAdmissionCode: string;
  admissionDate: string | null;
  patientName: string | null;
  patientCode: string | null;
  underlyingDisease: string | null;
  allergy: string | null;
  departmentName: string | null;
  roomName: string | null;
  dischargePaid: boolean;
  dischargeSummary: string | null;
}

/** HospitalizationDetailResponse */
export interface DailyDetail {
  hospitalizationDate: string | null;
  bloodPressure: string | null;
  diagnosis: string | null;
  diseaseProgression: string | null;
  heartRate: string | null;
  symptom: string | null;
  temperature: string | null;
  doctorId: string | null;
  doctorName: string | null;
}

/** UpdateDailyHospitalAdmissionDetailsRequest */
export interface DailyDetailForm {
  date: string;
  symptom?: string;
  diseaseProgression?: string;
  diagnosis?: string;
  temperature?: string;
  bloodPressure?: string;
  heartRate?: string;
  doctorId?: string;
}

/** TreatmentMedicineResponse */
export interface TreatmentMedicine {
  treatmentMedicineId: string;
  medicineName: string;
  quantityPerTime: number;
  quantity: number;
  note: string | null;
  morning: boolean;
  afternoon: boolean;
  evening: boolean;
  night: boolean;
  usageDate: string | null;
}

/** CreateTreatmentMedicineRequest */
export interface TreatmentMedicineForm {
  medicineId: number;
  note?: string;
  quantityPerTime: number;
  morning: boolean;
  afternoon: boolean;
  evening: boolean;
  night: boolean;
  date: string;
}

/** DischargeDetailsResponse and UpdateDischargeDetailsRequest */
export interface DischargeDetails {
  dischargeSummary: string | null;
  treatments: string | null;
  note: string | null;
  dischargeDate: string | null;
  reExaminationDate: string | null;
  doctorId: string | null;
  doctorName: string | null;
}

export interface DischargeForm {
  dischargeSummary: string;
  treatments?: string;
  note?: string;
  reExaminationDate?: string;
  doctorId?: string;
}

/** DoctorDetailsRequest */
export interface StaffDoctor { doctorId: string; doctorName: string | null }

/** PrescriptionItemResponse */
export interface DischargeMedicine {
  prescriptionItemId: string;
  medicineName: string | null;
  quantity: number;
  dosageInstruction: string | null;
}

/** ScheduleRoomItemResponse; `doctor` is the Doctor entity. */
export interface HeadDoctorSlot {
  doctorScheduleId: string | null;
  slot: number;
  doctor: { fullName?: string | null } | null;
  numberOfBookings: number;
}

export interface HeadDoctorDaySchedule {
  morning: HeadDoctorSlot | null;
  afternoon: HeadDoctorSlot | null;
  evening: HeadDoctorSlot | null;
  night: HeadDoctorSlot | null;
}

/** ExaminationNurseScheduleResponse */
export interface HeadNurseSchedule {
  nurseScheduleId: string;
  nurseName: string | null;
  dayOfWeek: number;
  roomName: string | null;
  scheduleSession: ScheduleSession;
}

export type DepartmentTransferState = 'REQUESTED' | 'ACCEPTED' | 'REJECTED';

/** DepartmentTransferResponse */
export interface DepartmentTransfer {
  departmentTransferId: string;
  hospitalAdmissionId: string;
  hospitalAdmissionCode: string;
  patientName: string | null;
  state: DepartmentTransferState;
  fromDepartmentId: number | null;
  fromDepartmentName: string | null;
  toDepartmentId: number | null;
  toDepartmentName: string | null;
  reason: string | null;
  rejectReason: string | null;
  requestedByName: string | null;
  fromDoctorName: string | null;
  toDoctorName: string | null;
  fromRoomName: string | null;
  toRoomName: string | null;
  respondedByName: string | null;
  requestedAt: string | null;
  respondedAt: string | null;
  transferDate: string | null;
}

/** AcceptDepartmentTransferRequest. doctorId may be left out by a head doctor (they take the patient). */
export interface AcceptTransferForm { roomId: number; doctorId?: string }

/** DoctorHospitalAdmissionResponse (GET /doctor/hospital-admissions) */
export interface DoctorHospitalAdmission {
  hospitalAdmissionId: string;
  hospitalAdmissionCode: string;
  patientName: string | null;
  patientCode: string | null;
  admissionDate: string | null;
  state: 'WAITING_FOR_PAYMENT' | 'WAITING_FOR_TREATMENT' | 'BEING_TREATED' | 'DISCHARGED';
  diagnosis: string | null;
  departmentName: string | null;
  roomName: string | null;
  doctorName: string | null;
}

/** StaffNotificationType */
export type StaffNotificationType =
  | 'MEDICAL_TEST_ORDERED'
  | 'MEDICAL_TEST_RESULT_READY'
  | 'PRESCRIPTION_READY'
  | 'DEPARTMENT_TRANSFER_REQUESTED'
  | 'DEPARTMENT_TRANSFER_ACCEPTED'
  | 'DEPARTMENT_TRANSFER_REJECTED'
  | 'PAYMENT_REQUIRED';

/** StaffNotificationResponse */
export interface StaffNotification {
  staffNotificationId: string;
  type: StaffNotificationType;
  title: string | null;
  content: string | null;
  /** MEDICAL_TEST, PRESCRIPTION, DEPARTMENT_TRANSFER or HOSPITAL_ADMISSION. */
  referenceType: string | null;
  referenceId: string | null;
  read: boolean;
  readAt: string | null;
  createdAt: string | null;
}

/** ActiveDoctorResponse (GET /head-doctor/schedules/active-doctors) */
export interface HeadDoctorMember { staffId: string; fullName: string | null }

/** RoomResponse (GET /head-doctor/schedules/treatment-rooms) */
export interface HeadTreatmentRoom { roomId: number; roomName: string; capacity: number; beingUsed: number }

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
  LabQueue: undefined;
  LabComplete: { medicalTestId: string };
  InpatientRooms: undefined;
  InpatientBeds: undefined;
  InpatientPatient: { hospitalizationId: string; patientName: string };
  NurseQueue: undefined;
  DoctorTests: { medicalExaminationId: string };
  DoctorAdmission: { medicalExaminationId: string };
  DoctorHistory: { medicalExaminationId: string; historyId: string };
  HeadDoctorSchedule: undefined;
  HeadNurseSchedule: undefined;
  DepartmentTransfers: undefined;
  DoctorInpatients: undefined;
  DoctorTransfer: { hospitalAdmissionId: string; patientName: string };
  StaffNotifications: undefined;
};
