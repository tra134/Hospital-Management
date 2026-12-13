// Pure helpers for the admin screens (no React Native imports, so Jest can load them).
import type { BackendRole, MedicineUnit, RoomType, ServiceType } from '../types';

export const ADMIN_PAGE_SIZE = 10;

/** Number of pages for `total` items; at least 1 so the pager always shows "1 / 1". */
export const pageCount = (total: number, limit: number) =>
  Math.max(1, Math.ceil(Math.max(total, 0) / Math.max(limit, 1)));

export type StatusFilter = 'all' | 'active' | 'deleted';

export const statusOptions: { id: StatusFilter; label: string }[] = [
  { id: 'all', label: 'Tất cả trạng thái' },
  { id: 'active', label: 'Đang hoạt động' },
  { id: 'deleted', label: 'Đã xoá' },
];

/** Maps the status filter to the `deleted` values sent to the backend. */
export const deletedValues = (status: StatusFilter): boolean[] | undefined =>
  status === 'active' ? [false] : status === 'deleted' ? [true] : undefined;

export const roleOptions: { id: BackendRole; label: string }[] = [
  { id: 'PATIENT', label: 'Bệnh nhân' },
  { id: 'ADMIN', label: 'Quản trị viên' },
  { id: 'DOCTOR', label: 'Bác sĩ' },
  { id: 'NURSE', label: 'Điều dưỡng' },
  { id: 'CASHIER', label: 'Thu ngân' },
  { id: 'PHARMACIST', label: 'Dược sĩ' },
  { id: 'LABORATORY_TECHNICIAN', label: 'Kỹ thuật viên xét nghiệm' },
  { id: 'SUPPORT_AGENT', label: 'Nhân viên hỗ trợ' },
];

export const staffRoleOptions = roleOptions.filter((o) => o.id !== 'PATIENT');

export const roomTypeLabels: Record<RoomType, string> = {
  EXAMINATION_ROOM: 'Phòng khám',
  TREATMENT_ROOM_STANDARD: 'Phòng điều trị thường',
  TREATMENT_ROOM_VIP: 'Phòng điều trị VIP',
  LABORATORY_ROOM_NORMAL: 'Phòng xét nghiệm',
  LABORATORY_ROOM_ADMISSION: 'Phòng xét nghiệm nội trú',
  MEETING_ROOM: 'Phòng họp',
};

export const isLaboratoryRoom = (type: RoomType) =>
  type === 'LABORATORY_ROOM_NORMAL' || type === 'LABORATORY_ROOM_ADMISSION';

/** Only treatment rooms use the capacity; the backend stores 0 for the others. */
export const isTreatmentRoom = (type: RoomType) =>
  type === 'TREATMENT_ROOM_STANDARD' || type === 'TREATMENT_ROOM_VIP';

export const serviceTypeLabels: Record<ServiceType, string> = {
  MedicalExamination: 'Khám bệnh',
  MedicalTest: 'Xét nghiệm',
  Other: 'Khác',
};

export const medicineUnitLabels: Record<MedicineUnit, string> = {
  TUBE: 'Tuýp',
  BOTTLE: 'Chai',
  BOX: 'Hộp',
  BAG: 'Túi',
  PIECE: 'Viên',
  CAPSULE: 'Viên nang',
};

export const sessionLabels: Record<string, string> = {
  MORNING: 'Buổi sáng',
  AFTERNOON: 'Buổi chiều',
  EVENING: 'Buổi tối',
  NIGHT: 'Ban đêm',
};

/** Options for a SelectSheet built from a label map. */
export const optionsOf = <K extends string>(labels: Record<K, string>) =>
  (Object.keys(labels) as K[]).map((id) => ({ id, label: labels[id] }));

/** `1500000` → `1.500.000 đ`. */
export const formatMoney = (value: number) => `${Math.round(value).toLocaleString('vi-VN')} đ`;

/** `2026-12-13` → `13/12/2026`; other values are returned unchanged. */
export const formatIsoDate = (iso: string) => {
  const match = /^(\d{4})-(\d{2})-(\d{2})/.exec(iso);
  return match ? `${match[3]}/${match[2]}/${match[1]}` : iso;
};

/** Local calendar date as yyyy-MM-dd (not UTC, unlike toISOString). */
export const toIsoDateLocal = (date: Date) => {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
};
