// Which staff role may open which staff screen. Pure data, so it can be unit tested and later
// merged into a shared role -> screen table. Role names are the ones /auth/check-info returns.
import type { StaffStackParamList } from '../types/staff';

export type StaffScreenName = keyof StaffStackParamList;

const DOCTOR: StaffScreenName[] = [
  'DoctorToday',
  'DoctorPatients',
  'DoctorExam',
  'DoctorPrescription',
  'DoctorTests',
  'DoctorAdmission',
  'DoctorHistory',
  'DoctorInpatients',
  'DoctorTransfer',
  'StaffNotifications',
];
// Inpatient screens are open to every nurse: the backend checks the room schedule of the account.
const NURSE: StaffScreenName[] = [
  'NurseCheckIn',
  'NurseCounterBooking',
  'NurseQueue',
  'InpatientRooms',
  'InpatientBeds',
  'InpatientPatient',
  'StaffNotifications',
];

/**
 * Staff screens per role, keyed by the role string from /auth/check-info. Same shape as
 * `roleScreens` in the admin branch, so the lists can be merged into it as they are.
 */
export const staffRoleScreens: Record<string, StaffScreenName[]> = {
  Doctor: DOCTOR,
  HeadDoctor: [...DOCTOR, 'HeadDoctorSchedule', 'DepartmentTransfers'],
  Nurse: NURSE,
  HeadNurse: [...NURSE, 'HeadNurseSchedule', 'DepartmentTransfers'],
  Cashier: ['CashierPayment', 'StaffNotifications'],
  Pharmacist: ['PharmacistPrescriptions', 'PharmacistPrescriptionDetail', 'PharmacistMedicines', 'StaffNotifications'],
  SupportAgent: ['SupportConversations', 'SupportChat', 'StaffNotifications'],
  LaboratoryTechnician: ['LabQueue', 'LabComplete', 'StaffNotifications'],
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
  LabQueue: 'staff/lab',
  LabComplete: 'staff/lab/tests/:medicalTestId',
  InpatientRooms: 'staff/inpatient',
  InpatientBeds: 'staff/inpatient/beds',
  InpatientPatient: 'staff/inpatient/stays/:hospitalizationId',
  NurseQueue: 'staff/nurse/queue',
  DoctorTests: 'staff/doctor/exams/:medicalExaminationId/tests',
  DoctorAdmission: 'staff/doctor/exams/:medicalExaminationId/admission',
  DoctorHistory: 'staff/doctor/exams/:medicalExaminationId/history/:historyId',
  HeadDoctorSchedule: 'staff/head-doctor/schedule',
  HeadNurseSchedule: 'staff/head-nurse/schedule',
  DepartmentTransfers: 'staff/transfers',
  DoctorInpatients: 'staff/doctor/inpatients',
  DoctorTransfer: 'staff/doctor/transfer/:hospitalAdmissionId',
  StaffNotifications: 'staff/notifications',
};

export const staffScreensForRole = (role: string | null | undefined): StaffScreenName[] =>
  role && Object.prototype.hasOwnProperty.call(staffRoleScreens, role) ? staffRoleScreens[role] : [];

export const canOpenStaffScreen = (role: string | null | undefined, screen: StaffScreenName) =>
  staffScreensForRole(role).includes(screen);

/** Screens without params that the dashboard shows as tiles. */
export type StaffEntryScreen =
  | 'DoctorToday'
  | 'DoctorInpatients'
  | 'NurseCheckIn'
  | 'NurseCounterBooking'
  | 'CashierPayment'
  | 'PharmacistPrescriptions'
  | 'PharmacistMedicines'
  | 'SupportConversations'
  | 'LabQueue'
  | 'InpatientRooms'
  | 'InpatientBeds'
  | 'NurseQueue'
  | 'HeadDoctorSchedule'
  | 'HeadNurseSchedule'
  | 'DepartmentTransfers';

export interface StaffTile {
  title: string;
  description: string;
  /** An Ionicons glyph name. */
  icon: string;
  route: StaffEntryScreen;
}

const STAFF_TILES: StaffTile[] = [
  { title: 'Lịch khám hôm nay', description: 'Ca khám, bệnh nhân chờ và đang khám', icon: 'medkit-outline', route: 'DoctorToday' },
  { title: 'Bệnh nhân nội trú', description: 'Bệnh nhân đang điều trị của bạn, gửi yêu cầu chuyển khoa', icon: 'people-circle-outline', route: 'DoctorInpatients' },
  { title: 'Tiếp nhận bệnh nhân', description: 'Kiểm tra mã đặt lịch và tạo hồ sơ khám', icon: 'clipboard-outline', route: 'NurseCheckIn' },
  { title: 'Đặt lịch tại quầy', description: 'Đặt lịch khám hôm nay cho bệnh nhân', icon: 'calendar-outline', route: 'NurseCounterBooking' },
  { title: 'Gọi số', description: 'Gọi số thứ tự tiếp theo của ca khám', icon: 'megaphone-outline', route: 'NurseQueue' },
  { title: 'Phòng điều trị', description: 'Bệnh nhân nội trú, theo dõi và ra viện', icon: 'bed-outline', route: 'InpatientRooms' },
  { title: 'Xếp giường', description: 'Xếp bệnh nhân nhập viện vào phòng điều trị', icon: 'enter-outline', route: 'InpatientBeds' },
  { title: 'Hàng chờ xét nghiệm', description: 'Nhận mẫu và tải kết quả xét nghiệm', icon: 'flask-outline', route: 'LabQueue' },
  { title: 'Lịch trực bác sĩ', description: 'Xem lịch trực của khoa (chỉ đọc)', icon: 'calendar-number-outline', route: 'HeadDoctorSchedule' },
  { title: 'Lịch trực điều dưỡng', description: 'Xem lịch trực của khoa (chỉ đọc)', icon: 'people-outline', route: 'HeadNurseSchedule' },
  { title: 'Yêu cầu chuyển khoa', description: 'Duyệt bệnh nhân khoa khác chuyển đến, theo dõi yêu cầu đã gửi', icon: 'swap-horizontal-outline', route: 'DepartmentTransfers' },
  { title: 'Thu ngân', description: 'Tra cứu mã thanh toán và thu tiền mặt', icon: 'cash-outline', route: 'CashierPayment' },
  { title: 'Đơn thuốc chờ cấp', description: 'Xem đơn và xác nhận đã cấp thuốc', icon: 'bandage-outline', route: 'PharmacistPrescriptions' },
  { title: 'Tra cứu thuốc', description: 'Tên thuốc, đơn vị, giá và tồn kho', icon: 'search-outline', route: 'PharmacistMedicines' },
  { title: 'Hỗ trợ khách hàng', description: 'Nhận và trả lời các cuộc trò chuyện', icon: 'chatbubble-ellipses-outline', route: 'SupportConversations' },
];

export const staffTilesForRole = (role: string | null | undefined): StaffTile[] =>
  STAFF_TILES.filter((tile) => canOpenStaffScreen(role, tile.route));
