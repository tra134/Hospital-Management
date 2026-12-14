// Pure helpers shared by the staff screens.
import { ApiError } from '../services/api';
import type { StaffScreenName } from '../navigation/staffRoles';
import { canOpenStaffScreen } from '../navigation/staffRoles';
import type {
  AddMedicineForm,
  ChatMessage,
  DepartmentTransferState,
  ScheduleSession,
  StaffNotification,
  StaffNotificationType,
} from '../types/staff';

/** Vietnamese texts for the backend messages the staff screens care about. */
const FRIENDLY_MESSAGES: Record<string, string> = {
  'Medical test is not paid': 'Xét nghiệm chưa được thanh toán. Bệnh nhân cần thanh toán trước khi nhận mẫu hoặc trả kết quả.',
  'Discharge fee is not paid': 'Viện phí ra viện chưa được thanh toán nên chưa thể xác nhận ra viện.',
  'Hospital admission has been paid': 'Đợt nhập viện đã được thanh toán ra viện nên không thể thay đổi nữa.',
};

/** Vietnamese texts for the error codes of department transfers, admissions and rooms (statusCode). */
export const ERROR_CODE_MESSAGES: Record<number, string> = {
  10070: 'Chỉ có thể chuyển khoa cho bệnh nhân đang điều trị nội trú.',
  10071: 'Bệnh nhân đang ở khoa này rồi, hãy chọn khoa khác.',
  10072: 'Đã có một yêu cầu chuyển khoa đang chờ khoa đích trả lời.',
  10012: 'Đợt nhập viện đã được thanh toán nên không thể thay đổi nữa.',
  10062: 'Phòng điều trị đã đầy, hãy chọn phòng khác.',
  10074: 'Bệnh nhân đã có một đợt nhập viện đang mở.',
  10075: 'Đơn thuốc đã thanh toán nên không thể sửa thuốc.',
};

/** Replaces a known error code or backend message by a friendly Vietnamese one; others stay as they are. */
export const friendlyMessage = (message: string, code?: number) =>
  (code !== undefined ? ERROR_CODE_MESSAGES[code] : undefined) ?? FRIENDLY_MESSAGES[message] ?? message;

/** Resolves to `data`, or throws an Error whose message can be shown to the user. */
export async function unwrap<T>(
  request: Promise<{ success: boolean; message: string; data: T; statusCode?: number }>
): Promise<T> {
  let response;
  try {
    response = await request;
  } catch (e) {
    throw new Error(e instanceof ApiError ? friendlyMessage(e.message) : 'Đã có lỗi xảy ra');
  }
  if (!response.success) throw new Error(friendlyMessage(response.message || 'Đã có lỗi xảy ra', response.statusCode));
  return response.data;
}

export const errorText = (e: unknown) => (e instanceof Error ? e.message : 'Đã có lỗi xảy ra');

export const SESSION_LABELS: Record<ScheduleSession, string> = {
  MORNING: 'Sáng',
  AFTERNOON: 'Chiều',
  EVENING: 'Tối',
  NIGHT: 'Đêm',
};

/** yyyy-MM-dd (or an ISO date-time) to dd/MM/yyyy; anything else is returned as is. */
export const formatDay = (value: string | null | undefined) => {
  if (!value) return '';
  const [year, month, day] = value.slice(0, 10).split('-');
  return year && month && day ? `${day}/${month}/${year}` : value;
};

export const formatMoney = (value: number) => `${value.toLocaleString('vi-VN')} đ`;

/** yyyy-MM-dd that is a real calendar date. */
export const isIsoDate = (value: string) => {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false;
  const date = new Date(`${value}T00:00:00Z`);
  return !isNaN(date.getTime()) && date.toISOString().slice(0, 10) === value;
};

/** Mirrors the AddMedicineRequest rules. Returns a Vietnamese message, or '' when valid. */
export function validateAddMedicine(form: AddMedicineForm): string {
  if (!Number.isInteger(form.quantity) || form.quantity <= 0) return 'Số lượng phải là số nguyên lớn hơn 0';
  if (!Number.isInteger(form.days) || form.days <= 0 || form.days > 90) return 'Số ngày phải từ 1 đến 90';
  if (!(form.quantityPerTime > 0) || form.quantityPerTime >= 1000) return 'Liều mỗi lần phải lớn hơn 0';
  const hundredths = form.quantityPerTime * 100;
  if (Math.abs(Math.round(hundredths) - hundredths) > 1e-6)
    return 'Liều mỗi lần tối đa 2 chữ số thập phân';
  const selected = [form.morning, form.noon, form.afternoon, form.evening].filter(Boolean).length;
  if (selected === 0) return 'Chọn ít nhất một buổi uống';
  if (selected !== form.timesPerDay) return 'Số lần mỗi ngày phải bằng số buổi đã chọn';
  if (form.note && form.note.length > 500) return 'Ghi chú tối đa 500 ký tự';
  return '';
}

/** Prefix of a cashier payment code, as CashierServicesImpl reads it. */
export function paymentCodeKind(code: string): string | null {
  const prefix = code.trim().slice(0, 2).toUpperCase();
  if (prefix === 'MT') return 'Xét nghiệm';
  if (prefix === 'HA') return 'Tạm ứng nhập viện';
  if (prefix === 'DI') return 'Xuất viện';
  if (prefix === 'RX') return 'Tiền thuốc';
  return null;
}

/** Jackson may name the record component `isSupportAgent` either way. */
export const isAgentMessage = (message: ChatMessage) =>
  !!(message.isSupportAgent ?? message.supportAgent);

/** Looks like 36 or 36.5. Empty is allowed (not recorded). */
export const isTemperature = (v: string) => v === '' || /^\d{2}(\.\d{1,2})?$/.test(v);
/** Looks like 120/80. Empty is allowed. */
export const isBloodPressure = (v: string) => v === '' || /^\d{2,3}\/\d{2,3}$/.test(v);
/** 2 or 3 digits. Empty is allowed. */
export const isHeartRate = (v: string) => v === '' || /^\d{2,3}$/.test(v);

/** Mirrors UpdateDailyHospitalAdmissionDetailsRequest. Returns a Vietnamese message, or '' when valid. */
export function validateDailyDetail(form: { date: string; temperature: string; bloodPressure: string; heartRate: string }): string {
  if (!isIsoDate(form.date)) return 'Ngày có dạng yyyy-mm-dd';
  if (!isTemperature(form.temperature)) return 'Nhiệt độ có dạng 36 hoặc 36.5';
  if (!isBloodPressure(form.bloodPressure)) return 'Huyết áp có dạng 120/80';
  if (!isHeartRate(form.heartRate)) return 'Nhịp tim gồm 2 hoặc 3 chữ số';
  return '';
}

/** Mirrors HospitalAdmissionRequest. The admission date cannot be in the future. */
export function validateAdmission(
  form: { admissionDate: string; diagnosis: string; symptom: string },
  today: string
): string {
  if (!isIsoDate(form.admissionDate)) return 'Ngày nhập viện có dạng yyyy-mm-dd';
  if (form.admissionDate > today) return 'Ngày nhập viện không được ở tương lai';
  if (!form.diagnosis.trim()) return 'Vui lòng nhập chẩn đoán';
  if (!form.symptom.trim()) return 'Vui lòng nhập triệu chứng';
  return '';
}

/** yyyy-MM-dd of the local day. */
export const todayIso = (now = new Date()) =>
  `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;

export const TEST_STATE_LABELS = { WAITING: 'Chờ', PROCESSING: 'Đang xử lý', DONE: 'Hoàn tất' } as const;

/** Backend day of week of the nurse schedules: 1 = Monday ... 7 = Sunday. */
export const DAY_LABELS: Record<number, string> = {
  1: 'Thứ hai', 2: 'Thứ ba', 3: 'Thứ tư', 4: 'Thứ năm', 5: 'Thứ sáu', 6: 'Thứ bảy', 7: 'Chủ nhật',
};

export const TRANSFER_STATE_LABELS: Record<DepartmentTransferState, string> = {
  REQUESTED: 'Chờ trả lời',
  ACCEPTED: 'Đã chấp nhận',
  REJECTED: 'Đã từ chối',
};

/** Vietnamese title per notification type; the backend title is the fallback for new types. */
export const NOTIFICATION_TITLES: Record<StaffNotificationType, string> = {
  MEDICAL_TEST_ORDERED: 'Có chỉ định xét nghiệm mới',
  MEDICAL_TEST_RESULT_READY: 'Có kết quả xét nghiệm',
  PRESCRIPTION_READY: 'Đơn thuốc chờ cấp',
  DEPARTMENT_TRANSFER_REQUESTED: 'Yêu cầu chuyển khoa mới',
  DEPARTMENT_TRANSFER_ACCEPTED: 'Yêu cầu chuyển khoa đã được chấp nhận',
  DEPARTMENT_TRANSFER_REJECTED: 'Yêu cầu chuyển khoa bị từ chối',
  PAYMENT_REQUIRED: 'Cần thu tiền',
};

export const notificationTitle = (n: Pick<StaffNotification, 'type' | 'title'>) =>
  NOTIFICATION_TITLES[n.type] ?? n.title ?? 'Thông báo';

export interface NotificationTarget {
  name: StaffScreenName;
  params?: Record<string, string>;
}

/** Screen to open for a notification, or null when this role has nothing to open for it. */
export function notificationTarget(
  n: Pick<StaffNotification, 'referenceType' | 'referenceId'> & { type?: StaffNotification['type'] },
  role: string | null | undefined
): NotificationTarget | null {
  const id = n.referenceId ?? '';
  const pick = (name: StaffScreenName, params?: Record<string, string>) =>
    canOpenStaffScreen(role, name) ? { name, params } : null;
  switch (n.referenceType) {
    case 'MEDICAL_TEST':
      return (
        (id ? pick('LabComplete', { medicalTestId: id }) : null) ??
        pick('CashierPayment') ??
        pick('DoctorToday')
      );
    case 'PRESCRIPTION':
      return (id ? pick('PharmacistPrescriptionDetail', { prescriptionId: id }) : null) ?? pick('CashierPayment');
    case 'DEPARTMENT_TRANSFER':
      // The answer to a transfer the doctor asked for: back to their inpatient list.
      if (n.type === 'DEPARTMENT_TRANSFER_ACCEPTED' || n.type === 'DEPARTMENT_TRANSFER_REJECTED') {
        return pick('DoctorInpatients') ?? pick('DepartmentTransfers');
      }
      return pick('DepartmentTransfers');
    case 'HOSPITAL_ADMISSION':
      return pick('CashierPayment') ?? pick('InpatientBeds');
    default:
      return null;
  }
}

/** The bell shows at most "99+". */
export const unreadBadge = (count: number) => (count > 99 ? '99+' : String(count));
