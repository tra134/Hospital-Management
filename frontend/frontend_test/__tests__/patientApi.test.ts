import { addressApi, authApi, patientApi, recordApi, setApiToken } from '../../src/services/api';

global.fetch = jest.fn();

const BASE = 'http://localhost:8080/api';
const ok = (data: unknown) => ({
  json: () => Promise.resolve({ success: true, message: 'ok', data, statusCode: 200 }),
});

function lastCall() {
  const [url, init] = (fetch as jest.Mock).mock.calls[0];
  return { url, init, body: init.body ? JSON.parse(init.body) : undefined };
}

describe('F3a APIs', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    (fetch as jest.Mock).mockResolvedValue(ok(true));
    setApiToken('tok');
  });

  it('changePassword posts the three fields with the token', async () => {
    await authApi.changePassword('old123', 'new123', 'new123');
    const { url, init, body } = lastCall();
    expect(url).toBe(`${BASE}/auth/change-password`);
    expect(init.method).toBe('POST');
    expect(init.headers.Authorization).toBe('Bearer tok');
    expect(body).toEqual({ oldPassword: 'old123', newPassword: 'new123', confirmNewPassword: 'new123' });
  });

  it('create sends gender as a number', async () => {
    await patientApi.create({
      fullName: 'A', phoneNumber: '0912345678', dateOfBirth: '2000-01-31',
      gender: 1, wardId: 7, streetName: '1 Đường A',
    });
    const { url, init, body } = lastCall();
    expect(url).toBe(`${BASE}/patients/patient-profiles`);
    expect(init.method).toBe('POST');
    expect(body.gender).toBe(1);
    expect(body.wardId).toBe(7);
  });

  it('update and remove use the profile id in the path', async () => {
    await patientApi.update('p1', {
      fullName: 'A', phoneNumber: '*******5678', dateOfBirth: '2000-01-31',
      gender: 0, wardId: 7, streetName: 'x',
    });
    expect(lastCall().url).toBe(`${BASE}/patients/patient-profiles/p1`);
    expect(lastCall().init.method).toBe('PUT');

    (fetch as jest.Mock).mockClear();
    await patientApi.remove('p1');
    expect(lastCall().url).toBe(`${BASE}/patients/patient-profiles/p1`);
    expect(lastCall().init.method).toBe('DELETE');
  });

  it('findByInfo sends gender as the enum name', async () => {
    await patientApi.findByInfo('A', 2000, 79, 'FEMALE');
    const { url, body } = lastCall();
    expect(url).toBe(`${BASE}/patients/patient-profiles/search-patient_code`);
    expect(body).toEqual({ fullName: 'A', yearOfBirth: 2000, provinceId: 79, gender: 'FEMALE' });
  });

  it('sendOtp and addProfile bodies', async () => {
    await patientApi.sendOtp('p1', '0912345678');
    expect(lastCall().url).toBe(`${BASE}/patients/patient-profiles/send-otp`);
    expect(lastCall().body).toEqual({ patientProfileId: 'p1', phoneNumber: '0912345678' });

    (fetch as jest.Mock).mockClear();
    await patientApi.addProfile('p1', '123456');
    expect(lastCall().url).toBe(`${BASE}/patients/patient-profiles/add-profile`);
    expect(lastCall().body).toEqual({ patientProfileId: 'p1', otp: '123456' });
  });

  it('address and record URLs', async () => {
    const urls: string[] = [];
    (fetch as jest.Mock).mockImplementation((url: string) => {
      urls.push(url);
      return Promise.resolve(ok([]));
    });
    await addressApi.provinces();
    await addressApi.districts(79);
    await addressApi.wards(760);
    await addressApi.nations();
    await recordApi.list();
    await recordApi.detail('r1');
    expect(urls).toEqual([
      `${BASE}/addresses/provinces`,
      `${BASE}/addresses/districts?provinceId=79`,
      `${BASE}/addresses/wards?districtId=760`,
      `${BASE}/nations`,
      `${BASE}/medical-records`,
      `${BASE}/medical-records/r1`,
    ]);
  });
});
