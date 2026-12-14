// Pure helpers shared by the staff screens.
import { ApiError } from '../services/api';
import type { AddMedicineForm, ChatMessage, ScheduleSession } from '../types/staff';

/** Resolves to `data`, or throws an Error whose message can be shown to the user. */
export async function unwrap<T>(
  request: Promise<{ success: boolean; message: string; data: T }>
): Promise<T> {
  let response;
  try {
    response = await request;
  } catch (e) {
    throw new Error(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
  }
  if (!response.success) throw new Error(response.message || 'Đã có lỗi xảy ra');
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
