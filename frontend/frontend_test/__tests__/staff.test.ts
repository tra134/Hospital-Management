import {
  canOpenStaffScreen,
  staffLinking,
  staffRoleScreens,
  staffScreensForRole,
  staffTilesForRole,
} from '../../src/navigation/staffRoles';
import {
  formatDay,
  isAgentMessage,
  isIsoDate,
  paymentCodeKind,
  unwrap,
  validateAddMedicine,
} from '../../src/utils/staff';
import { ApiError } from '../../src/services/api';
import type { AddMedicineForm } from '../../src/types/staff';

describe('staff role screens', () => {
  it('keys roles by the check-info role strings', () => {
    expect(Object.keys(staffRoleScreens).sort()).toEqual(
      ['Cashier', 'Doctor', 'HeadDoctor', 'HeadNurse', 'LaboratoryTechnician', 'Nurse', 'Pharmacist', 'SupportAgent'],
    );
  });

  it('gives each role only its own screens', () => {
    expect(canOpenStaffScreen('Doctor', 'DoctorExam')).toBe(true);
    expect(canOpenStaffScreen('HeadDoctor', 'DoctorPrescription')).toBe(true);
    expect(canOpenStaffScreen('Nurse', 'DoctorExam')).toBe(false);
    expect(canOpenStaffScreen('Pharmacist', 'PharmacistPrescriptionDetail')).toBe(true);
    expect(canOpenStaffScreen('Cashier', 'PharmacistMedicines')).toBe(false);
    expect(canOpenStaffScreen('User', 'CashierPayment')).toBe(false);
    expect(canOpenStaffScreen(undefined, 'CashierPayment')).toBe(false);
  });

  it('returns nothing for patients, admins, unknown roles and prototype keys', () => {
    expect(staffScreensForRole('User')).toEqual([]);
    expect(staffScreensForRole('Admin')).toEqual([]);
    expect(staffScreensForRole('toString')).toEqual([]);
    expect(staffScreensForRole(null)).toEqual([]);
  });

  it('every staff screen belongs to a role and has a unique path', () => {
    const assigned = new Set(Object.values(staffRoleScreens).flat());
    expect([...assigned].sort()).toEqual(Object.keys(staffLinking).sort());
    const paths = Object.values(staffLinking);
    expect(new Set(paths).size).toBe(paths.length);
  });

  it('dashboard tiles point only at screens the role can open', () => {
    expect(staffTilesForRole('Nurse').map((t) => t.route)).toEqual(['NurseCheckIn', 'NurseCounterBooking', 'NurseQueue', 'InpatientRooms', 'InpatientBeds']);
    expect(staffTilesForRole('Pharmacist').map((t) => t.route)).toEqual(['PharmacistPrescriptions', 'PharmacistMedicines']);
    expect(staffTilesForRole('LaboratoryTechnician').map((t) => t.route)).toEqual(['LabQueue']);
    for (const role of Object.keys(staffRoleScreens)) {
      for (const tile of staffTilesForRole(role)) expect(canOpenStaffScreen(role, tile.route)).toBe(true);
    }
  });
});

describe('staff helpers', () => {
  const form: AddMedicineForm = {
    medicineId: 1,
    quantity: 10,
    days: 5,
    quantityPerTime: 1,
    timesPerDay: 2,
    morning: true,
    noon: false,
    afternoon: false,
    evening: true,
  };

  it('validateAddMedicine mirrors AddMedicineRequest', () => {
    expect(validateAddMedicine(form)).toBe('');
    expect(validateAddMedicine({ ...form, quantity: 0 })).not.toBe('');
    expect(validateAddMedicine({ ...form, quantity: 1.5 })).not.toBe('');
    expect(validateAddMedicine({ ...form, days: 91 })).not.toBe('');
    expect(validateAddMedicine({ ...form, quantityPerTime: 0 })).not.toBe('');
    expect(validateAddMedicine({ ...form, quantityPerTime: 0.125 })).not.toBe('');
    expect(validateAddMedicine({ ...form, quantityPerTime: 0.5 })).toBe('');
    expect(validateAddMedicine({ ...form, quantityPerTime: 0.29 })).toBe('');
    expect(validateAddMedicine({ ...form, timesPerDay: 3 })).toBe('Số lần mỗi ngày phải bằng số buổi đã chọn');
    expect(validateAddMedicine({ ...form, morning: false, evening: false, timesPerDay: 0 })).toBe(
      'Chọn ít nhất một buổi uống',
    );
    expect(validateAddMedicine({ ...form, note: 'x'.repeat(501) })).not.toBe('');
  });

  it('paymentCodeKind reads the MT / HA / DI / RX prefix', () => {
    expect(paymentCodeKind('MT123')).toBe('Xét nghiệm');
    expect(paymentCodeKind(' ha9 ')).toBe('Tạm ứng nhập viện');
    expect(paymentCodeKind('DI9')).toBe('Xuất viện');
    expect(paymentCodeKind('rxABC')).toBe('Tiền thuốc');
    expect(paymentCodeKind('BK1')).toBeNull();
  });

  it('formatDay and isIsoDate', () => {
    expect(formatDay('2026-12-13')).toBe('13/12/2026');
    expect(formatDay('2026-12-13T08:00:00Z')).toBe('13/12/2026');
    expect(formatDay(null)).toBe('');
    expect(isIsoDate('2026-02-28')).toBe(true);
    expect(isIsoDate('2026-02-30')).toBe(false);
    expect(isIsoDate('13/12/2026')).toBe(false);
  });

  it('isAgentMessage accepts either JSON name', () => {
    const base = { messageId: 'm', message: 'hi', sequenceNumber: 1, createdAt: null };
    expect(isAgentMessage({ ...base, isSupportAgent: true })).toBe(true);
    expect(isAgentMessage({ ...base, supportAgent: true })).toBe(true);
    expect(isAgentMessage(base)).toBe(false);
  });

  it('unwrap returns data or throws the server or network message', async () => {
    await expect(unwrap(Promise.resolve({ success: true, message: 'ok', data: 5 }))).resolves.toBe(5);
    await expect(unwrap(Promise.resolve({ success: false, message: 'Booking not found', data: null }))).rejects.toThrow(
      'Booking not found',
    );
    await expect(unwrap(Promise.reject(new ApiError('offline')))).rejects.toThrow('offline');
    await expect(unwrap(Promise.reject(new TypeError('x')))).rejects.toThrow('Đã có lỗi xảy ra');
  });
});
