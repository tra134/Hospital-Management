import { setApiToken } from '../../src/services/api';
import { bedApi, doctorApi, headScheduleApi, inpatientApi, labApi, queueApi } from '../../src/services/staffApi';
import { canOpenStaffScreen, staffLinking, staffScreensForRole, staffTilesForRole } from '../../src/navigation/staffRoles';
import {
  DAY_LABELS,
  friendlyMessage,
  unwrap,
  validateAdmission,
  validateDailyDetail,
} from '../../src/utils/staff';

global.fetch = jest.fn();
const BASE = 'http://localhost:8080/api';
const ok = (data: unknown) => ({
  json: () => Promise.resolve({ success: true, message: 'ok', data, statusCode: 200 }),
});
const call = (i = 0) => {
  const [url, init] = (fetch as jest.Mock).mock.calls[i];
  return { url: url.replace(BASE, ''), init, body: typeof init.body === 'string' ? JSON.parse(init.body) : init.body };
};

describe('remaining staff screens: roles', () => {
  it('lab technician gets the lab screens and a tile', () => {
    expect(staffScreensForRole('LaboratoryTechnician')).toEqual(['LabQueue', 'LabComplete', 'StaffNotifications']);
    expect(staffTilesForRole('LaboratoryTechnician').map((t) => t.route)).toEqual(['LabQueue']);
  });

  it('nurses get queue and inpatient screens, head roles also their schedule view', () => {
    for (const screen of ['NurseQueue', 'InpatientRooms', 'InpatientBeds', 'InpatientPatient'] as const) {
      expect(canOpenStaffScreen('Nurse', screen)).toBe(true);
      expect(canOpenStaffScreen('HeadNurse', screen)).toBe(true);
      expect(canOpenStaffScreen('Doctor', screen)).toBe(false);
    }
    expect(canOpenStaffScreen('HeadNurse', 'HeadNurseSchedule')).toBe(true);
    expect(canOpenStaffScreen('Nurse', 'HeadNurseSchedule')).toBe(false);
    expect(canOpenStaffScreen('HeadDoctor', 'HeadDoctorSchedule')).toBe(true);
    expect(canOpenStaffScreen('Doctor', 'HeadDoctorSchedule')).toBe(false);
  });

  it('doctors get test, admission and history screens, lab technicians do not', () => {
    for (const screen of ['DoctorTests', 'DoctorAdmission', 'DoctorHistory'] as const) {
      expect(canOpenStaffScreen('Doctor', screen)).toBe(true);
      expect(canOpenStaffScreen('LaboratoryTechnician', screen)).toBe(false);
    }
  });

  it('has web paths with the params of each screen', () => {
    expect(staffLinking.LabComplete).toContain(':medicalTestId');
    expect(staffLinking.InpatientPatient).toContain(':hospitalizationId');
    expect(staffLinking.DoctorHistory).toContain(':historyId');
  });
});

describe('remaining staff screens: helpers', () => {
  it('translates the known backend messages', () => {
    expect(friendlyMessage('Medical test is not paid')).toMatch(/chưa được thanh toán/);
    expect(friendlyMessage('Hospital admission has been paid')).toMatch(/thanh toán ra viện/);
    expect(friendlyMessage('Something else')).toBe('Something else');
  });

  it('unwrap shows the friendly message for a failed response', async () => {
    await expect(
      unwrap(Promise.resolve({ success: false, message: 'Hospital admission has been paid', data: { errorCode: 10012 } })),
    ).rejects.toThrow(/thanh toán ra viện/);
  });

  it('validates the daily detail like the backend', () => {
    const base = { date: '2026-12-01', temperature: '36.5', bloodPressure: '120/80', heartRate: '80' };
    expect(validateDailyDetail(base)).toBe('');
    expect(validateDailyDetail({ ...base, temperature: '', bloodPressure: '', heartRate: '' })).toBe('');
    expect(validateDailyDetail({ ...base, temperature: '3.5' })).toMatch(/Nhiệt độ/);
    expect(validateDailyDetail({ ...base, bloodPressure: '120-80' })).toMatch(/Huyết áp/);
    expect(validateDailyDetail({ ...base, heartRate: '8' })).toMatch(/Nhịp tim/);
    expect(validateDailyDetail({ ...base, date: '2026-13-01' })).toMatch(/Ngày/);
  });

  it('validates the admission slip', () => {
    const base = { admissionDate: '2026-12-01', diagnosis: 'A', symptom: 'B' };
    expect(validateAdmission(base, '2026-12-14')).toBe('');
    expect(validateAdmission({ ...base, admissionDate: '2026-12-20' }, '2026-12-14')).toMatch(/tương lai/);
    expect(validateAdmission({ ...base, diagnosis: ' ' }, '2026-12-14')).toMatch(/chẩn đoán/);
    expect(validateAdmission({ ...base, symptom: '' }, '2026-12-14')).toMatch(/triệu chứng/);
  });

  it('labels the days of the week', () => {
    expect(DAY_LABELS[1]).toBe('Thứ hai');
    expect(DAY_LABELS[7]).toBe('Chủ nhật');
  });
});

describe('remaining staff APIs', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    (fetch as jest.Mock).mockResolvedValue(ok([]));
    setApiToken('tok');
  });

  it('lab URLs', async () => {
    await labApi.rooms();
    await labApi.queue(3, 'PROCESSING', 'an');
    await labApi.accept('t1');
    await labApi.record('t1');
    expect(call(0).url).toBe('/doctor/medical-tests/lab-rooms');
    expect(call(1).url).toBe('/doctor/medical-tests/lab-rooms/3?state=PROCESSING&search=an&page=0&size=10');
    expect([call(2).url, call(2).init.method]).toEqual(['/doctor/medical-tests/t1/accept', 'PUT']);
    expect(call(3).url).toBe('/doctor/medical-tests/t1');
  });

  it('lab complete sends multipart with the token and no JSON content type', async () => {
    await labApi.complete('t1', 'Âm tính', { name: 'kq.pdf', file: new Blob(['x']) });
    const { url, init, body } = call();
    expect([url, init.method]).toEqual(['/doctor/medical-tests/t1/complete', 'PUT']);
    expect(init.headers.Authorization).toBe('Bearer tok');
    expect(init.headers['Content-Type']).toBeUndefined();
    expect(body).toBeInstanceOf(FormData);
    expect(body.get('testResult')).toBe('Âm tính');
    expect((body.get('file') as File).name).toBe('kq.pdf');
  });

  it('inpatient URLs and methods', async () => {
    await inpatientApi.rooms();
    await inpatientApi.patients(2, 'An');
    await inpatientApi.daily('h1', '2026-12-01');
    await inpatientApi.saveDaily('h1', { date: '2026-12-01', heartRate: '80' });
    await inpatientApi.removeMedicine('h1', 'm1', true);
    await inpatientApi.deleteTest('h1', 't1');
    await inpatientApi.confirmDischarge('h1');
    await inpatientApi.removeDischargeMedicine('h1', 'p1');
    const urls = [0, 1, 2, 3, 4, 5, 6, 7].map((i) => [call(i).url, call(i).init.method ?? 'GET']);
    expect(urls).toEqual([
      ['/inpatient-nurse/treatment-room', 'GET'],
      ['/inpatient-nurse/treatment-room/2/patients?patientName=An', 'GET'],
      ['/inpatient-nurse/hospitalization/h1/details?date=2026-12-01', 'GET'],
      ['/inpatient-nurse/hospitalization/h1/details', 'POST'],
      ['/inpatient-nurse/hospitalization/h1/medicines/m1?tomorrow=true', 'DELETE'],
      ['/inpatient-nurse/hospitalization/h1/medical-tests/t1', 'DELETE'],
      ['/inpatient-nurse/hospitalization/h1/discharge-confirm', 'GET'],
      ['/inpatient-nurse/hospitalization/h1/discharge-medicines/p1', 'DELETE'],
    ]);
    expect(call(3).body).toEqual({ date: '2026-12-01', heartRate: '80' });
  });

  it('bed assignment', async () => {
    await bedApi.admission('HA 1');
    await bedApi.assign(5, 'HA1');
    expect(call(0).url).toBe('/nurse/hospital-admissions/HA%201');
    expect([call(1).url, call(1).init.method, call(1).body]).toEqual([
      '/nurse/hospital-admissions',
      'POST',
      { roomId: 5, hospitalAdmissionCode: 'HA1' },
    ]);
  });

  it('doctor test, admission and history', async () => {
    await doctorApi.createTest('e1', 7, 'gấp');
    await doctorApi.deleteTest('e1', 't1');
    await doctorApi.admit('e1', { admissionDate: '2026-12-01', diagnosis: 'd', symptom: 's' });
    await doctorApi.history('e1', 'h1');
    expect([call(0).url, call(0).init.method, call(0).body]).toEqual([
      '/doctor/medical-records/e1/medical-test',
      'POST',
      { serviceId: 7, note: 'gấp' },
    ]);
    expect([call(1).url, call(1).init.method]).toEqual(['/doctor/medical-records/e1/medical-test/t1', 'DELETE']);
    expect([call(2).url, call(2).init.method]).toEqual(['/doctor/medical-records/e1/hospital-admission', 'POST']);
    expect(call(3).url).toBe('/doctor/medical-records/e1/history/h1');
  });

  it('queue and head schedules', async () => {
    await queueApi.get('s1');
    await queueApi.next('s1');
    await headScheduleApi.doctorDay(4, '2026-12-14');
    await headScheduleApi.nurseRoomWeek(9);
    expect([call(0).url, call(0).init.method ?? 'GET']).toEqual(['/nurse/queue-number-schedules/s1', 'GET']);
    expect(call(1).init.method).toBe('POST');
    expect(call(2).url).toBe('/head-doctor/schedules?roomId=4&date=2026-12-14');
    expect(call(3).url).toBe('/head-nurse/schedules/rooms/9/examination-room-schedules');
  });
});
