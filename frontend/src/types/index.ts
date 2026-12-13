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
} & StaffStackParamList;

export type RootNavigation = NativeStackNavigationProp<RootStackParamList>;
