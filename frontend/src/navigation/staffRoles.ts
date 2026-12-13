// Which staff role may open which staff screen. Pure data, so it can be unit tested and later
// merged into a shared role -> screen table. Role names are the ones /auth/check-info returns.
import type { StaffStackParamList } from '../types/staff';

export type StaffScreenName = keyof StaffStackParamList;

const DOCTOR: StaffScreenName[] = ['DoctorToday', 'DoctorPatients', 'DoctorExam', 'DoctorPrescription'];
const NURSE: StaffScreenName[] = ['NurseCheckIn', 'NurseCounterBooking'];

/**
 * Staff screens per role, keyed by the role string from /auth/check-info. Same shape as
 * `roleScreens` in the admin branch, so the lists can be merged into it as they are.
 */
export const staffRoleScreens: Record<string, StaffScreenName[]> = {
  Doctor: DOCTOR,
  HeadDoctor: DOCTOR,
  Nurse: NURSE,
  HeadNurse: NURSE,
  Cashier: ['CashierPayment'],
  Pharmacist: ['PharmacistPrescriptions', 'PharmacistPrescriptionDetail', 'PharmacistMedicines'],
  SupportAgent: ['SupportConversations', 'SupportChat'],
  LaboratoryTechnician: [],
};

/** Web paths for `linking.config.screens`. */
export const staffLinking: Record<StaffScreenName, string> = {
  DoctorToday: 'staff/doctor',
  DoctorPatients: 'staff/doctor/schedules/:doctorScheduleId',
  DoctorExam: 'staff/doctor/exams/:medicalExaminationId',
  DoctorPrescription: 'staff/doctor/exams/:medicalExaminationId/prescription',
  NurseCheckIn: 'staff/nurse/check-in',
  NurseCounterBooking: 'staff/nurse/counter-booking',
  CashierPayment: 'staff/cashier',
  PharmacistPrescriptions: 'staff/pharmacist/prescriptions',
  PharmacistPrescriptionDetail: 'staff/pharmacist/prescriptions/:prescriptionId',
  PharmacistMedicines: 'staff/pharmacist/medicines',
  SupportConversations: 'staff/support',
  SupportChat: 'staff/support/:conversationId',
};

export const staffScreensForRole = (role: string | null | undefined): StaffScreenName[] =>
  role && Object.prototype.hasOwnProperty.call(staffRoleScreens, role) ? staffRoleScreens[role] : [];

export const canOpenStaffScreen = (role: string | null | undefined, screen: StaffScreenName) =>
  staffScreensForRole(role).includes(screen);

/** Screens without params that the dashboard shows as tiles. */
export type StaffEntryScreen =
  | 'DoctorToday'
  | 'NurseCheckIn'
  | 'NurseCounterBooking'
  | 'CashierPayment'
  | 'PharmacistPrescriptions'
  | 'PharmacistMedicines'
  | 'SupportConversations';

export interface StaffTile {
  title: string;
  description: string;
  /** An Ionicons glyph name. */
  icon: string;
  route: StaffEntryScreen;
}

const STAFF_TILES: StaffTile[] = [
  { title: 'Lịch khám hôm nay', description: 'Ca khám, bệnh nhân chờ và đang khám', icon: 'medkit-outline', route: 'DoctorToday' },
  { title: 'Tiếp nhận bệnh nhân', description: 'Kiểm tra mã đặt lịch và tạo hồ sơ khám', icon: 'clipboard-outline', route: 'NurseCheckIn' },
  { title: 'Đặt lịch tại quầy', description: 'Đặt lịch khám hôm nay cho bệnh nhân', icon: 'calendar-outline', route: 'NurseCounterBooking' },
  { title: 'Thu ngân', description: 'Tra cứu mã thanh toán và thu tiền mặt', icon: 'cash-outline', route: 'CashierPayment' },
  { title: 'Đơn thuốc chờ cấp', description: 'Xem đơn và xác nhận đã cấp thuốc', icon: 'bandage-outline', route: 'PharmacistPrescriptions' },
  { title: 'Tra cứu thuốc', description: 'Tên thuốc, đơn vị, giá và tồn kho', icon: 'search-outline', route: 'PharmacistMedicines' },
  { title: 'Hỗ trợ khách hàng', description: 'Nhận và trả lời các cuộc trò chuyện', icon: 'chatbubble-ellipses-outline', route: 'SupportConversations' },
];

export const staffTilesForRole = (role: string | null | undefined): StaffTile[] =>
  STAFF_TILES.filter((tile) => canOpenStaffScreen(role, tile.route));
