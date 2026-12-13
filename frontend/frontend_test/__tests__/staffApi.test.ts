import { setApiToken } from '../../src/services/api';
import { cashierApi, doctorApi, nurseApi, pharmacistApi, supportApi } from '../../src/services/staffApi';

global.fetch = jest.fn();

const BASE = 'http://localhost:8080/api';
const ok = (data: unknown) => ({
  json: () => Promise.resolve({ success: true, message: 'ok', data, statusCode: 200 }),
});

function call(i = 0) {
  const [url, init] = (fetch as jest.Mock).mock.calls[i];
  return { url: url.replace(BASE, ''), init, body: init.body ? JSON.parse(init.body) : undefined };
}

describe('staff APIs', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    (fetch as jest.Mock).mockResolvedValue(ok([]));
    setApiToken('tok');
  });

  it('doctor URLs and methods', async () => {
    await doctorApi.todaySchedules();
    await doctorApi.records('s1', 'WAITING', 'Nguyễn A');
    await doctorApi.accept('r1', 's1');
    await doctorApi.complete('r1');
    await doctorApi.removeMedicine('r1', 'i1');
    await doctorApi.medicines('para', 5);
    expect(call(0).url).toBe('/doctor/doctor-schedules');
    expect(call(1).url).toBe(
      `/doctor/doctor-schedules/s1/medical-records?state=WAITING&patientName=${encodeURIComponent('Nguyễn A')}&page=0&size=20`,
    );
    expect([call(2).url, call(2).init.method]).toEqual(['/doctor/medical-records/r1/accept/s1', 'PUT']);
    expect([call(3).url, call(3).init.method]).toEqual(['/doctor/medical-records/r1/complete', 'PUT']);
    expect([call(4).url, call(4).init.method]).toEqual(['/doctor/medical-records/r1/medicines/i1', 'DELETE']);
    expect(call(5).url).toBe('/doctor/medicines?q=para&limit=5');
    expect(call(0).init.headers.Authorization).toBe('Bearer tok');
  });

  it('doctor update body matches UpdateMedicalRecordRequest', async () => {
    await doctorApi.updateRecord('r1', { symptom: 's', diagnosis: 'd', icd10Code: 'J00' });
    expect(call().init.method).toBe('PUT');
    expect(call().body).toEqual({ symptom: 's', diagnosis: 'd', icd10Code: 'J00' });
  });

  it('nurse check-in picks the endpoint by registration', async () => {
    await nurseApi.checkBooking('BK 1', 3);
    await nurseApi.checkInPatient('BK1', 3);
    await nurseApi.checkInNewPatient('BK1', 3);
    await nurseApi.createBooking('p1', 's1');
    expect(call(0).url).toBe('/nurse/bookings/check-booking?bookingCode=BK%201&roomId=3');
    expect([call(1).url, call(1).body]).toEqual(['/nurse/medical-exams/patient', { bookingCode: 'BK1', roomId: 3 }]);
    // identityNumber is dropped from the JSON when absent.
    expect([call(2).url, call(2).body]).toEqual(['/nurse/medical-exams/non-patient', { bookingCode: 'BK1', roomId: 3 }]);
    expect(call(3).body).toEqual({ patientProfileId: 'p1', doctorScheduleId: 's1' });
  });

  it('cashier pays cash with the required origin header', async () => {
    await cashierApi.bill('MT1');
    await cashierApi.payCash('MT1');
    expect(call(0).url).toBe('/cashiers/payments/MT1');
    expect(call(1).init.method).toBe('POST');
    expect(call(1).init.headers.origin).toBe('hospitalmanagement://');
    expect(call(1).body).toEqual({ paymentCode: 'MT1', paymentMethod: 'CASH' });
  });

  it('pharmacist URLs', async () => {
    await pharmacistApi.pending(2, 5);
    await pharmacistApi.prescription('p1');
    await pharmacistApi.dispense('p1');
    await pharmacistApi.medicines('amo');
    expect(call(0).url).toBe('/pharmacist/prescriptions?page=2&limit=5');
    expect(call(1).url).toBe('/pharmacist/prescriptions/p1');
    expect([call(2).url, call(2).init.method]).toEqual(['/pharmacist/prescriptions/p1/dispense', 'PUT']);
    expect(call(3).url).toBe('/pharmacist/medicines?q=amo&limit=20');
  });

  it('support URLs', async () => {
    await supportApi.waiting();
    await supportApi.accept('c1');
    await supportApi.messages('c1');
    await supportApi.send('c1', 'hello');
    await supportApi.close('c1');
    expect(call(0).url).toBe('/chat/waiting-conversations');
    expect(call(1).body).toEqual({ conversationId: 'c1' });
    expect(call(2).url).toBe('/chat/messages?conversationId=c1&sequenceNumber=-1&direction=PREVIOUS');
    expect(call(3).body).toEqual({ conversationId: 'c1', message: 'hello' });
    expect([call(4).url, call(4).init.method]).toEqual(['/chat/c1', 'DELETE']);
  });
});
