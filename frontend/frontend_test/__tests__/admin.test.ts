import {
  deletedValues,
  formatIsoDate,
  formatMoney,
  isLaboratoryRoom,
  isTreatmentRoom,
  optionsOf,
  pageCount,
  roleOptions,
  roomTypeLabels,
  staffRoleOptions,
  toIsoDateLocal,
} from '../../src/utils/admin';

describe('pageCount', () => {
  it('rounds up and never returns less than 1', () => {
    expect(pageCount(0, 10)).toBe(1);
    expect(pageCount(10, 10)).toBe(1);
    expect(pageCount(11, 10)).toBe(2);
    expect(pageCount(25, 5)).toBe(5);
  });
  it('guards against bad input', () => {
    expect(pageCount(-3, 10)).toBe(1);
    expect(pageCount(7, 0)).toBe(7);
  });
});

describe('deletedValues', () => {
  it('maps the status filter to the deleted column values', () => {
    expect(deletedValues('all')).toBeUndefined();
    expect(deletedValues('active')).toEqual([false]);
    expect(deletedValues('deleted')).toEqual([true]);
  });
});

describe('role options', () => {
  it('match the backend Role enum, and staff options exclude PATIENT', () => {
    expect(roleOptions.map((o) => o.id).sort()).toEqual(
      ['ADMIN', 'CASHIER', 'DOCTOR', 'LABORATORY_TECHNICIAN', 'NURSE', 'PATIENT', 'PHARMACIST', 'SUPPORT_AGENT'].sort()
    );
    expect(staffRoleOptions.map((o) => o.id)).not.toContain('PATIENT');
    expect(staffRoleOptions).toHaveLength(roleOptions.length - 1);
  });
});

describe('room types', () => {
  it('classifies laboratory and treatment rooms', () => {
    expect(isLaboratoryRoom('LABORATORY_ROOM_NORMAL')).toBe(true);
    expect(isLaboratoryRoom('LABORATORY_ROOM_ADMISSION')).toBe(true);
    expect(isLaboratoryRoom('EXAMINATION_ROOM')).toBe(false);
    expect(isTreatmentRoom('TREATMENT_ROOM_VIP')).toBe(true);
    expect(isTreatmentRoom('TREATMENT_ROOM_STANDARD')).toBe(true);
    expect(isTreatmentRoom('MEETING_ROOM')).toBe(false);
  });
  it('optionsOf keeps every key with its label', () => {
    const options = optionsOf(roomTypeLabels);
    expect(options).toHaveLength(6);
    expect(options[0]).toEqual({ id: 'EXAMINATION_ROOM', label: 'Phòng khám' });
  });
});

describe('formatting', () => {
  it('formats money in VND', () => {
    expect(formatMoney(1500000)).toMatch(/^1.500.000 đ$/);
    expect(formatMoney(0)).toBe('0 đ');
  });
  it('formats ISO dates as DD/MM/YYYY and leaves other text alone', () => {
    expect(formatIsoDate('2026-12-13')).toBe('13/12/2026');
    expect(formatIsoDate('2026-12-13T08:00:00')).toBe('13/12/2026');
    expect(formatIsoDate('abc')).toBe('abc');
  });
  it('toIsoDateLocal uses the local calendar date', () => {
    expect(toIsoDateLocal(new Date(2026, 0, 5, 23, 59))).toBe('2026-01-05');
  });
});
