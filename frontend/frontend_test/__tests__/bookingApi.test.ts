import {
  bookingApi,
  setApiToken,
  transactionApi,
  transactionIdFromVnPayUrl,
  walletApi,
} from '../../src/services/api';

global.fetch = jest.fn();

const BASE = 'http://localhost:8080/api';
const ok = (data: unknown) => ({
  json: () => Promise.resolve({ success: true, message: 'ok', data, statusCode: 200 }),
});

function call(i = 0) {
  const [url, init] = (fetch as jest.Mock).mock.calls[i];
  return { url, init, body: init.body ? JSON.parse(init.body) : undefined };
}

describe('F2 booking APIs', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    (fetch as jest.Mock).mockResolvedValue(ok([]));
    setApiToken('tok');
  });

  it('read URLs', async () => {
    await bookingApi.departments();
    await bookingApi.doctors(3, 2, 10);
    await bookingApi.list();
    await walletApi.info();
    await transactionApi.get('t1');
    const urls = (fetch as jest.Mock).mock.calls.map((c) => c[0]);
    expect(urls).toEqual([
      `${BASE}/departments`,
      `${BASE}/doctors?departmentId=3&page=2&limit=10`,
      `${BASE}/booking`,
      `${BASE}/wallet/wallet-info`,
      `${BASE}/transactions/t1`,
    ]);
    expect(call().init.headers.Authorization).toBe('Bearer tok');
  });

  it('create always sends mobile: true', async () => {
    await bookingApi.create('p1', ['0-abc'], 'WALLET', '123456');
    const { url, init, body } = call();
    expect(url).toBe(`${BASE}/booking`);
    expect(init.method).toBe('POST');
    expect(body).toEqual({
      patientProfileId: 'p1',
      timeSlotIds: ['0-abc'],
      paymentMethod: 'WALLET',
      mobile: true,
      pinCode: '123456',
    });
  });
});

describe('transactionIdFromVnPayUrl', () => {
  const id = '3f2c1a9e-1111-4222-8333-944455556666';

  it('reads the id from an encoded vnp_OrderInfo', () => {
    const url = `https://sandbox.vnpayment.vn/pay?vnp_Amount=100&vnp_OrderInfo=Thanh+toan+don+hang%3A${id}&vnp_TxnRef=1`;
    expect(transactionIdFromVnPayUrl(url)).toBe(id);
  });

  it('returns null when the parameter is missing', () => {
    expect(transactionIdFromVnPayUrl('https://sandbox.vnpayment.vn/pay?vnp_Amount=100')).toBeNull();
  });
});
