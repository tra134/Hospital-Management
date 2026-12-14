import { authApi, setApiToken, setUnauthorizedHandler } from '../../src/services/api';
import { demoRoles, isDemoLoginEnabled } from '../../src/utils/demoLogin';
import { screensForRole } from '../../src/navigation/roleScreens';

global.fetch = jest.fn();

describe('demo login helpers', () => {
  it('offers exactly one button per system role, in the agreed order', () => {
    expect(demoRoles.map((r) => r.role)).toEqual([
      'Admin',
      'User',
      'Doctor',
      'HeadDoctor',
      'Nurse',
      'HeadNurse',
      'Cashier',
      'Pharmacist',
      'SupportAgent',
      'LaboratoryTechnician',
    ]);
    expect(demoRoles.map((r) => r.label)).toEqual([
      'Admin',
      'Bệnh nhân',
      'Bác sĩ',
      'Trưởng khoa',
      'Y tá',
      'Điều dưỡng trưởng',
      'Thu ngân',
      'Dược sĩ',
      'Hỗ trợ',
      'Kỹ thuật viên XN',
    ]);
  });

  it('gives every role an icon and a 6-digit hex color', () => {
    for (const item of demoRoles) {
      expect(item.icon).toMatch(/^[a-z-]+$/);
      expect(item.color).toMatch(/^#[0-9A-F]{6}$/i);
    }
  });

  it('uses role names the navigator knows, so each lands on its Dashboard', () => {
    for (const { role } of demoRoles) {
      expect(screensForRole(role)[0]).toBe('Dashboard');
    }
  });

  it('is enabled only when EXPO_PUBLIC_DEMO_LOGIN is exactly "true"', () => {
    expect(isDemoLoginEnabled('true')).toBe(true);
    expect(isDemoLoginEnabled(undefined)).toBe(false);
    expect(isDemoLoginEnabled('')).toBe(false);
    expect(isDemoLoginEnabled('false')).toBe(false);
    expect(isDemoLoginEnabled('1')).toBe(false);
    expect(isDemoLoginEnabled('TRUE')).toBe(false);
  });

  it('reads EXPO_PUBLIC_DEMO_LOGIN by default', () => {
    const before = process.env.EXPO_PUBLIC_DEMO_LOGIN;
    process.env.EXPO_PUBLIC_DEMO_LOGIN = 'true';
    expect(isDemoLoginEnabled()).toBe(true);
    delete process.env.EXPO_PUBLIC_DEMO_LOGIN;
    expect(isDemoLoginEnabled()).toBe(false);
    if (before !== undefined) process.env.EXPO_PUBLIC_DEMO_LOGIN = before;
  });
});

describe('authApi.demoLogin', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    setApiToken(null);
    setUnauthorizedHandler(null);
  });

  it('posts only the role and returns the token like a normal login', async () => {
    const body = { success: true, message: 'Login success', data: 'demo-token', statusCode: 200 };
    (fetch as jest.Mock).mockResolvedValue({ status: 200, json: () => Promise.resolve(body) });

    const result = await authApi.demoLogin('HeadNurse');

    expect(fetch).toHaveBeenCalledWith('http://localhost:8080/api/auth/demo-login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ role: 'HeadNurse' }),
    });
    expect(result).toEqual(body);
  });

  it('passes the backend error through when demo login is rate limited', async () => {
    const body = { success: false, message: 'Too many demo logins, try again later', data: null, statusCode: 429 };
    (fetch as jest.Mock).mockResolvedValue({ status: 429, json: () => Promise.resolve(body) });

    const result = await authApi.demoLogin('Admin');

    expect(result.success).toBe(false);
    expect(result.message).toBe('Too many demo logins, try again later');
  });
});
