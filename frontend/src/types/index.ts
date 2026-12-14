import type { NativeStackNavigationProp } from '@react-navigation/native-stack';
import type { StaffStackParamList } from './staff';

export interface User {
  userId: string;
  fullName: string;
  phoneNumber: string;
  email?: string;
  avatar?: string;
  role: string;
  nurseType?: string;
  balance?: number;
}

export type AssistantRole = 'user' | 'assistant';
export interface AssistantMessage { role: AssistantRole; content: string; }
export interface AssistantAnswer { answer: string; sources: string[]; }
export interface AssistantImage { mimeType: string; data: string; }

export type Gender = 'MALE' | 'FEMALE' | 'OTHER';

export interface PatientProfile {
  patientProfileId: string;
  fullName: string;
  dateOfBirth: string;
  phoneNumber: string;
  identityNumber: string | null;
  gender: Gender;
  nationName: string | null;
  provinceName: string | null;
  districtName: string | null;
  wardName: string | null;
  streetName: string | null;
  email: string | null;
  patientCode: string | null;
}

/** Body of POST/PUT /patients/patient-profiles. gender: 0 = MALE, 1 = FEMALE. */
export interface PatientProfileForm {
  fullName: string;
  phoneNumber: string;
  dateOfBirth: string;
  gender: 0 | 1;
  wardId: number;
  streetName: string;
  email?: string;
  identityNumber?: string;
  nationId?: number;
}

export interface Province { provinceId: number; provinceName: string; }
export interface District { districtId: number; districtName: string; }
export interface Ward { wardId: number; wardName: string; }
export interface Nation { nationId: number; nationName: string; }

export interface MedicalRecordGroup {
  profileName: string;
  items: { medicalRecordId: string; departmentName: string; doctorName: string; date: string }[];
}

export interface PrescriptionItem {
  prescriptionItemId: string;
  medicineName: string | null;
  quantity: number;
  dosageInstruction: string | null;
  total: number;
}

export interface MedicalRecordDetail {
  patientProfile: PatientProfile;
  bookingCode: string;
  date: string;
  doctorName: string;
  departmentName: string;
  symptom: string | null;
  diagnosis: string | null;
  icd10Code: string | null;
  icd10Name: string | null;
  icd10Group: string | null;
  prescriptionItems: PrescriptionItem[] | null;
  reExaminationDate: string | null;
}

export interface Department {
  departmentId: number;
  departmentName: string;
  description: string | null;
  deleted: boolean;
}

export interface TimeSlotItem {
  timeSlotId: string;
  timeId: number;
  maxSlot: number;
  currentSlot: number;
}

export interface DoctorScheduleItem {
  doctorScheduleId: string;
  roomName: string;
  serviceName: string;
  date: string;
  scheduleSession: 'MORNING' | 'AFTERNOON' | 'EVENING' | 'NIGHT';
  timeSlots: TimeSlotItem[];
}

export interface DoctorItem {
  doctorId: string;
  doctorName: string;
  avatar: string | null;
  degree: string | null;
  departmentName: string;
  doctorSchedules: DoctorScheduleItem[];
  price: number;
  rating: number;
  totalRating: number;
}

/** Booking details shown before "Tiếp tục" and on the payment screen. */
export interface BookingSummary {
  departmentName: string;
  doctorName: string;
  date: string;
  time: string;
  roomName: string;
  serviceName: string;
  patientName: string;
  price: number;
}

export interface Paginated<T> {
  totalPages: number;
  totalItems: number;
  page: number;
  limit: number;
  items: T[];
}

export type PaymentMethod = 'VNPAY' | 'MOMO' | 'WALLET';

export type PaymentResponse =
  | { paymentMethod: 'VNPAY'; paymentUrl: string }
  | { paymentMethod: 'MOMO'; deepLink: string }
  // On the web the backend returns MoMo's QR payment page instead of an app deep link.
  | { paymentMethod: 'MOMO'; paymentUrl: string }
  | { paymentMethod: 'WALLET'; success: boolean };

export interface TransactionInfo {
  transactionId: string;
  amount: number;
  paymentType: string;
  paymentMethod: string;
  status: 'PENDING' | 'SUCCESS' | 'FAILED';
  createdAt: string;
}

export interface WalletInfo {
  walletCreatedAt: string | null;
  balance: number;
}

export interface BookingItem {
  bookingID: string;
  departmentName: string;
  doctorName: string;
  date: string;
  queueNumber: number;
  status: boolean;
  cancelled: boolean;
}

export interface AccountBooking {
  fullName: string;
  patientProfileId: string;
  bookings: BookingItem[];
}

export interface DataPoint { label: string; value: number; }
export interface PieChartItem { id: number; value: number; label: string; }

export interface DepartmentStatistics {
  departmentId: number;
  departmentName: string;
  headDoctorId: string | null;
  headDoctorName: string | null;
  totalBookings: number;
}

/** GET /admin/statistics */
export interface TotalStatistics {
  topDepartments: DepartmentStatistics[];
  totalPatients: number;
  totalDepartments: number;
  paymentMethodStatistics: PieChartItem[];
}

export interface DoctorStatistics {
  doctorId: string;
  doctorName: string;
  avatar: string | null;
  degree: string | null;
  headDoctor: boolean;
  rating: number;
  totalRatings: number;
  totalBookings: number;
}

/** GET /admin/statistics/{departmentId} */
export interface DepartmentTotalStatistics {
  topDoctors: DoctorStatistics[];
  totalPatients: number;
  totalDoctors: number;
  totalNurses: number;
}

/** Revenue amounts are in thousands of VND. */
export interface RevenuePoint { label: string; total: number; booking: number; test: number; }
export interface DepartmentRevenuePoint {
  label: string;
  total: number;
  examination: number;
  admission: number;
}

/** One page of an admin list; `total` counts all matching items. */
export interface AdminPage<T> { items: T[]; total: number; }

/** Role enum of the backend (account.constant.Role). */
export type BackendRole =
  | 'ADMIN'
  | 'DOCTOR'
  | 'NURSE'
  | 'PHARMACIST'
  | 'CASHIER'
  | 'LABORATORY_TECHNICIAN'
  | 'PATIENT'
  | 'SUPPORT_AGENT';

/** GET /admin/accounts/filtered item. `role` is a Vietnamese label. */
export interface AdminAccount {
  userId: string;
  fullName: string;
  phoneNumber: string;
  departmentName: string | null;
  email: string | null;
  role: string;
  headOfDepartment: boolean;
  deleted: boolean;
}

/** GET /admin/staffs/filtered item. `role` is a Vietnamese label. */
export interface AdminStaff {
  staffId: string;
  fullName: string;
  phoneNumber: string;
  identityNumber: string | null;
  role: string;
  email: string | null;
  departmentName: string | null;
  dateOfBirth: string | null;
  headOfDepartment: boolean;
  degree: string | null;
  nurseType: string | null;
  deleted: boolean;
}

/** GET /admin/departments/filtered and /admin/departments/{id}. */
export interface AdminDepartment {
  departmentId: number;
  departmentName: string;
  description: string | null;
  headDoctorId: string | null;
  headDoctorName: string | null;
  headNurseId: string | null;
  headNurseName: string | null;
  totalDoctors: number;
  deleted: boolean;
}

/** Fields read from the Doctor / Nurse objects of the department endpoints. */
export interface DepartmentMember {
  staffId: string;
  fullName: string;
  phoneNumber?: string | null;
  headOfDepartment?: boolean;
}

export type RoomType =
  | 'EXAMINATION_ROOM'
  | 'TREATMENT_ROOM_STANDARD'
  | 'TREATMENT_ROOM_VIP'
  | 'LABORATORY_ROOM_NORMAL'
  | 'LABORATORY_ROOM_ADMISSION'
  | 'MEETING_ROOM';

export interface AdminRoom {
  roomId: number;
  roomName: string;
  description: string | null;
  roomType: RoomType;
  departmentName: string | null;
  medicalServiceName: string | null;
  capacity: number;
  beingUsed: number;
  deleted: boolean;
}

/** Body of POST /admin/rooms and PUT /admin/rooms/{id}. */
export interface RoomForm {
  roomName: string;
  description: string;
  departmentId: number;
  roomType: RoomType;
  medicalServiceId?: number;
  capacity: number;
}

export type ServiceType = 'MedicalExamination' | 'MedicalTest' | 'Other';

/** The backend does not return a deleted flag for services. */
export interface AdminService {
  serviceId: number;
  serviceName: string;
  description: string | null;
  serviceType: ServiceType;
  price: number;
  departmentName: string | null;
}

export type MedicineUnit = 'TUBE' | 'BOTTLE' | 'BOX' | 'BAG' | 'PIECE' | 'CAPSULE';

export interface AdminMedicine {
  medicineId: number;
  medicineName: string;
  price: number;
  quantity: number;
  unit: MedicineUnit;
  deleted: boolean;
}

/** Body of POST /admin/medicines and PUT /admin/medicines/{id}. */
export interface MedicineForm {
  medicineName: string;
  price: number;
  quantity: number;
  unit: MedicineUnit;
}

/** GET /admin/doctor-schedules/room item. */
export interface AdminDoctorSchedule {
  doctorScheduleId: string;
  scheduleSession: DoctorScheduleItem['scheduleSession'];
  scheduleType: 'EXAMINATION' | 'INPATIENT_EXAMINATION';
  doctorName: string | null;
  doctorDegree: string | null;
  departmentName: string | null;
  serviceName: string | null;
  roomName: string | null;
  numberOfBookings: number;
  slot: number;
  date: string;
}

/** FollowUpReminderResponse (GET /patients/follow-ups) */
export interface FollowUpReminder {
  followUpReminderId: string;
  patientProfileId: string;
  patientName: string | null;
  followUpDate: string;
  departmentName: string | null;
  doctorName: string | null;
  sourceType: 'MEDICAL_EXAMINATION' | 'DISCHARGE';
  state: 'PENDING' | 'SENT' | 'CANCELLED';
}

export type RootStackParamList = {
  Home: undefined;
  Login: undefined;
  Register: undefined;
  Dashboard: undefined;
  ForgotPassword: undefined;
  Assistant: { medicalExaminationId?: string } | undefined;
  Account: undefined;
  ChangePassword: undefined;
  PatientProfiles: undefined;
  PatientProfileForm: { profile?: PatientProfile } | undefined;
  AddProfile: undefined;
  MedicalRecords: undefined;
  MedicalRecordDetail: { medicalRecordId: string };
  DepartmentList: undefined;
  DoctorList: { departmentId: number; departmentName: string };
  DoctorSchedule: { doctor: DoctorItem };
  Payment: {
    patientProfileId: string;
    timeSlotIds: string[];
    total: number;
    summary?: BookingSummary;
  };
  PaymentResult: { transactionId?: string };
  BookingList: undefined;
  AdminStatistics: undefined;
  AdminAccounts: undefined;
  AdminStaffs: undefined;
  AdminDepartments: undefined;
  AdminDepartmentDetail: { departmentId: number };
  AdminRooms: undefined;
  AdminServices: undefined;
  AdminMedicines: undefined;
  AdminSchedules: undefined;
} & StaffStackParamList;

export type RootNavigation = NativeStackNavigationProp<RootStackParamList>;
