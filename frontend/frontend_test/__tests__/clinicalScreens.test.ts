import { setApiToken } from '../../src/services/api';
import { followUpApi } from '../../src/services/api';
import { notificationApi, transferApi } from '../../src/services/staffApi';
import {
  ERROR_CODE_MESSAGES,
  NOTIFICATION_TITLES,
  friendlyMessage,
  notificationTarget,
  notificationTitle,
  unreadBadge,
  unwrap,
} from '../../src/utils/staff';
import { canOpenStaffScreen, staffLinking, staffTilesForRole } from '../../src/navigation/staffRoles';
import { linking } from '../../src/navigation/linking';
import { roleScreens, screensForRole } from '../../src/navigation/roleScreens';

global.fetch = jest.fn();

const BASE = 'http://localhost:8080/api';
const ok = (data: unknown) => ({
  json: () => Promise.resolve({ success: true, message: 'ok', data, statusCode: 200 }),
});
function call(i = 0) {
  const [url, init] = (fetch as jest.Mock).mock.calls[i];
  return { url: url.replace(BASE, ''), init, body: init.body ? JSON.parse(init.body) : undefined };
}

describe('clinical screens: role mapping and linking', () => {
  it('heads answer transfers, only doctors request them', () => {
    expect(canOpenStaffScreen('HeadDoctor', 'DepartmentTransfers')).toBe(true);
    expect(canOpenStaffScreen('HeadNurse', 'DepartmentTransfers')).toBe(true);
    expect(canOpenStaffScreen('Doctor', 'DepartmentTransfers')).toBe(false);
    expect(canOpenStaffScreen('Nurse', 'DepartmentTransfers')).toBe(false);
    expect(canOpenStaffScreen('Doctor', 'DoctorInpatients')).toBe(true);
    expect(canOpenStaffScreen('HeadDoctor', 'DoctorInpatients')).toBe(true);
    expect(canOpenStaffScreen('Nurse', 'DoctorInpatients')).toBe(false);
    expect(staffLinking.DoctorInpatients).toBe('staff/doctor/inpatients');
    expect(staffTilesForRole('Doctor').map((t) => t.route)).toContain('DoctorInpatients');
    expect(canOpenStaffScreen('Doctor', 'DoctorTransfer')).toBe(true);
    expect(canOpenStaffScreen('HeadDoctor', 'DoctorTransfer')).toBe(true);
    expect(canOpenStaffScreen('Nurse', 'DoctorTransfer')).toBe(false);
  });

  it('every staff role has notifications, patients and admins do not', () => {
    for (const role of ['Doctor', 'HeadDoctor', 'Nurse', 'HeadNurse', 'Cashier', 'Pharmacist', 'LaboratoryTechnician', 'SupportAgent']) {
      expect(canOpenStaffScreen(role, 'StaffNotifications')).toBe(true);
      expect(screensForRole(role)).toContain('StaffNotifications');
    }
    expect(roleScreens.User).not.toContain('StaffNotifications');
    expect(canOpenStaffScreen('User', 'StaffNotifications')).toBe(false);
  });

  it('has a tile for heads only and web paths in the linking config', () => {
    expect(staffTilesForRole('HeadNurse').map((t) => t.route)).toContain('DepartmentTransfers');
    expect(staffTilesForRole('Doctor').map((t) => t.route)).not.toContain('DepartmentTransfers');
    expect(staffLinking.DepartmentTransfers).toBe('staff/transfers');
    expect(staffLinking.StaffNotifications).toBe('staff/notifications');
    expect(staffLinking.DoctorTransfer).toBe('staff/doctor/transfer/:hospitalAdmissionId');
    const screens = linking.config!.screens as Record<string, string>;
    expect(screens.DepartmentTransfers).toBe('staff/transfers');
    expect(screens.StaffNotifications).toBe('staff/notifications');
  });
});

describe('error codes and notification helpers', () => {
  it('translates the transfer error codes', () => {
    for (const code of [10070, 10071, 10072, 10012, 10062, 10074]) {
      expect(ERROR_CODE_MESSAGES[code]).toBeTruthy();
      expect(friendlyMessage('Some english text', code)).toBe(ERROR_CODE_MESSAGES[code]);
    }
    expect(friendlyMessage('Other', 400)).toBe('Other');
  });

  it('unwrap uses statusCode of a failed response', async () => {
    const failed = Promise.resolve({ success: false, message: 'Room is full', data: null, statusCode: 10062 });
    await expect(unwrap(failed)).rejects.toThrow(ERROR_CODE_MESSAGES[10062]);
  });

  it('has a Vietnamese title for each notification type', () => {
    expect(Object.keys(NOTIFICATION_TITLES)).toHaveLength(7);
    expect(notificationTitle({ type: 'PRESCRIPTION_READY', title: 'x' })).toBe('Đơn thuốc chờ cấp');
    expect(notificationTitle({ type: 'NEW_TYPE' as never, title: 'Tiêu đề' })).toBe('Tiêu đề');
  });

  it('picks the screen from referenceType and role', () => {
    expect(notificationTarget({ referenceType: 'MEDICAL_TEST', referenceId: 't1' }, 'LaboratoryTechnician')).toEqual({
      name: 'LabComplete',
      params: { medicalTestId: 't1' },
    });
    expect(notificationTarget({ referenceType: 'MEDICAL_TEST', referenceId: 't1' }, 'Cashier')?.name).toBe('CashierPayment');
    expect(notificationTarget({ referenceType: 'PRESCRIPTION', referenceId: 'p1' }, 'Pharmacist')).toEqual({
      name: 'PharmacistPrescriptionDetail',
      params: { prescriptionId: 'p1' },
    });
    expect(notificationTarget({ referenceType: 'DEPARTMENT_TRANSFER', referenceId: 'd1' }, 'HeadNurse')?.name).toBe('DepartmentTransfers');
    for (const type of ['DEPARTMENT_TRANSFER_ACCEPTED', 'DEPARTMENT_TRANSFER_REJECTED'] as const) {
      expect(notificationTarget({ type, referenceType: 'DEPARTMENT_TRANSFER', referenceId: 'd1' }, 'Doctor')?.name).toBe('DoctorInpatients');
      expect(notificationTarget({ type, referenceType: 'DEPARTMENT_TRANSFER', referenceId: 'd1' }, 'HeadDoctor')?.name).toBe('DoctorInpatients');
    }
    expect(notificationTarget({ type: 'DEPARTMENT_TRANSFER_REQUESTED', referenceType: 'DEPARTMENT_TRANSFER', referenceId: 'd1' }, 'HeadDoctor')?.name).toBe('DepartmentTransfers');
    expect(notificationTarget({ referenceType: 'DEPARTMENT_TRANSFER', referenceId: 'd1' }, 'Doctor')).toBeNull();
    expect(notificationTarget({ referenceType: 'HOSPITAL_ADMISSION', referenceId: 'a1' }, 'Cashier')?.name).toBe('CashierPayment');
    expect(notificationTarget({ referenceType: null, referenceId: null }, 'Cashier')).toBeNull();
  });

  it('caps the badge at 99+', () => {
    expect(unreadBadge(5)).toBe('5');
    expect(unreadBadge(100)).toBe('99+');
  });
});

describe('transfer, notification and follow-up APIs', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    (fetch as jest.Mock).mockResolvedValue(ok([]));
    setApiToken('tok');
  });

  it('transfer requests', async () => {
    await transferApi.request('a1', 3, 'Cần mổ');
    await transferApi.incoming('REQUESTED', 1, 10);
    await transferApi.outgoing(undefined, 2, 5);
    await transferApi.accept('t1', { roomId: 7, doctorId: 'd1' });
    await transferApi.reject('t1', 'Hết giường');
    await transferApi.history('a1');
    expect([call(0).url, call(0).init.method, call(0).body]).toEqual([
      '/department-transfers', 'POST', { hospitalAdmissionId: 'a1', toDepartmentId: 3, reason: 'Cần mổ' },
    ]);
    expect(call(1).url).toBe('/department-transfers/incoming?state=REQUESTED&page=1&limit=10');
    expect(call(2).url).toBe('/department-transfers/outgoing?page=2&limit=5');
    expect([call(3).url, call(3).init.method, call(3).body]).toEqual([
      '/department-transfers/t1/accept', 'PUT', { roomId: 7, doctorId: 'd1' },
    ]);
    expect([call(4).url, call(4).init.method, call(4).body]).toEqual([
      '/department-transfers/t1/reject', 'PUT', { reason: 'Hết giường' },
    ]);
    expect(call(5).url).toBe('/department-transfers/admission/a1');
    expect(call(0).init.headers.Authorization).toBe('Bearer tok');
  });

  it('notification requests', async () => {
    await notificationApi.list(true, 2, 20);
    await notificationApi.unreadCount();
    await notificationApi.markRead('n1');
    await notificationApi.markAllRead();
    expect(call(0).url).toBe('/staff-notifications?unreadOnly=true&page=2&limit=20');
    expect(call(1).url).toBe('/staff-notifications/unread-count');
    expect([call(2).url, call(2).init.method]).toEqual(['/staff-notifications/n1/read', 'PUT']);
    expect([call(3).url, call(3).init.method]).toEqual(['/staff-notifications/read-all', 'PUT']);
  });

  it('follow-ups and head doctor pickers', async () => {
    await followUpApi.list();
    await transferApi.headDoctorRooms();
    await transferApi.headDoctorMembers();
    expect(call(0).url).toBe('/patients/follow-ups');
    expect(call(1).url).toBe('/head-doctor/schedules/treatment-rooms');
    expect(call(2).url).toBe('/head-doctor/schedules/active-doctors');
  });
});
