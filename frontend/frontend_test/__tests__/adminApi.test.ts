import { ApiError, adminApi, setApiToken, toQuery, unwrap } from '../../src/services/api';

global.fetch = jest.fn();

const API = 'http://localhost:8080/api';

const respond = (body: unknown) =>
  (fetch as jest.Mock).mockResolvedValue({ status: 200, json: () => Promise.resolve(body) });

const ok = (data: unknown) => ({ success: true, message: 'ok', data, statusCode: 200 });

describe('toQuery', () => {
  it('repeats array keys, encodes values and skips undefined', () => {
    expect(toQuery({ search: 'Nguyễn A', page: 0, roles: ['DOCTOR', 'NURSE'], status: undefined })).toBe(
      '?search=Nguy%E1%BB%85n%20A&page=0&roles=DOCTOR&roles=NURSE'
    );
  });
  it('returns an empty string when nothing is left', () => {
    expect(toQuery({})).toBe('');
    expect(toQuery({ a: undefined, b: [] })).toBe('');
  });
  it('keeps false and 0', () => {
    expect(toQuery({ deleted: [false], page: 0 })).toBe('?deleted=false&page=0');
  });
});

describe('unwrap', () => {
  it('returns data on success', () => {
    expect(unwrap(ok([1, 2]))).toEqual([1, 2]);
  });
  it('throws an ApiError with the backend message on failure', () => {
    expect(() => unwrap({ success: false, message: 'Room not found', data: null, statusCode: 404 })).toThrow(
      new ApiError('Room not found', 404)
    );
  });
});

describe('adminApi', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    setApiToken('admin-token');
  });
  afterAll(() => setApiToken(null));

  it('lists accounts with role and status filters and normalises the page', async () => {
    respond(ok({ accounts: [{ userId: 'u1' }], total: 12, page: 1, limit: 10 }));
    const page = await adminApi.accounts({ search: 'an', page: 1, limit: 10, deleted: [false] }, ['DOCTOR']);
    expect(fetch).toHaveBeenCalledWith(
      `${API}/admin/accounts/filtered?search=an&page=1&limit=10&accountRole=DOCTOR&accountStatus=false`,
      expect.objectContaining({ headers: expect.objectContaining({ Authorization: 'Bearer admin-token' }) })
    );
    expect(page).toEqual({ items: [{ userId: 'u1' }], total: 12 });
  });

  it('leaves out filters that are not set', async () => {
    respond(ok({ staffs: [], total: 0 }));
    await adminApi.staffs({ search: '', page: 0, limit: 10 });
    expect((fetch as jest.Mock).mock.calls[0][0]).toBe(`${API}/admin/staffs/filtered?search=&page=0&limit=10`);
  });

  it('reads the right list key for each endpoint', async () => {
    respond(ok({ medicalServices: [{ serviceId: 3 }], total: 1 }));
    expect(await adminApi.services({ search: '', page: 0, limit: 5 }, ['MedicalTest'])).toEqual({
      items: [{ serviceId: 3 }],
      total: 1,
    });
    expect((fetch as jest.Mock).mock.calls[0][0]).toContain('serviceTypes=MedicalTest');

    respond(ok({ rooms: [], total: 0 }));
    await adminApi.rooms({ search: 'P', page: 2, limit: 5, deleted: [true] }, ['EXAMINATION_ROOM']);
    expect((fetch as jest.Mock).mock.calls[1][0]).toBe(
      `${API}/admin/rooms/filtered?search=P&page=2&limit=5&roomType=EXAMINATION_ROOM&status=true`
    );
  });

  it('throws the backend message when a list fails', async () => {
    respond({ success: false, message: 'Access denied', data: null, statusCode: 403 });
    await expect(adminApi.medicines({ search: '', page: 0, limit: 5 })).rejects.toThrow('Access denied');
  });

  it('sends create and update bodies as JSON', async () => {
    respond(ok({}));
    await adminApi.createMedicine({ medicineName: 'Paracetamol', price: 2000, quantity: 10, unit: 'BOX' });
    expect(fetch).toHaveBeenLastCalledWith(
      `${API}/admin/medicines`,
      expect.objectContaining({
        method: 'POST',
        body: JSON.stringify({ medicineName: 'Paracetamol', price: 2000, quantity: 10, unit: 'BOX' }),
      })
    );

    await adminApi.updateServicePrice(4, 200000);
    expect(fetch).toHaveBeenLastCalledWith(
      `${API}/admin/services/4`,
      expect.objectContaining({ method: 'PUT', body: JSON.stringify({ price: 200000 }) })
    );
  });

  it('uses DELETE and PUT .../restore for soft delete', async () => {
    respond(ok(true));
    await adminApi.deleteAccount('u1');
    expect(fetch).toHaveBeenLastCalledWith(`${API}/admin/accounts/u1`, expect.objectContaining({ method: 'DELETE' }));
    await adminApi.restoreRoom(7);
    expect(fetch).toHaveBeenLastCalledWith(`${API}/admin/rooms/7/restore`, expect.objectContaining({ method: 'PUT' }));
  });

  it('adds and removes department members', async () => {
    respond(ok(true));
    await adminApi.addDepartmentMember(2, 'doctors', 'd1');
    expect(fetch).toHaveBeenLastCalledWith(`${API}/admin/departments/2/doctors/d1`, expect.objectContaining({ method: 'PUT' }));
    await adminApi.removeDepartmentMember(2, 'nurses', 'n1');
    expect(fetch).toHaveBeenLastCalledWith(`${API}/admin/departments/2/nurses/n1`, expect.objectContaining({ method: 'DELETE' }));
  });

  it('asks for room schedules by room id and ISO date', async () => {
    respond(ok([]));
    await adminApi.roomSchedules(5, '2026-12-13');
    expect((fetch as jest.Mock).mock.calls[0][0]).toBe(`${API}/admin/doctor-schedules/room?roomId=5&date=2026-12-13`);
  });
});
