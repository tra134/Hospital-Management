import {
  canAccess,
  commonScreens,
  roleScreens,
  screensForRole,
  signedOutScreens,
} from '../../src/navigation/roleScreens';
import { linking } from '../../src/navigation/linking';

const patientOnly = ['Account', 'PatientProfiles', 'DepartmentList', 'DoctorList', 'Payment', 'BookingList'] as const;
const adminOnly = [
  'AdminStatistics',
  'AdminAccounts',
  'AdminStaffs',
  'AdminDepartments',
  'AdminDepartmentDetail',
  'AdminRooms',
  'AdminServices',
  'AdminMedicines',
  'AdminSchedules',
] as const;
const staffRoles = ['Doctor', 'HeadDoctor', 'Nurse', 'HeadNurse', 'Cashier', 'Pharmacist', 'LaboratoryTechnician', 'SupportAgent'];

describe('screensForRole', () => {
  it('puts Dashboard first so it stays the initial signed-in route', () => {
    for (const role of ['User', 'Admin', ...staffRoles, 'Unknown']) {
      expect(screensForRole(role)[0]).toBe('Dashboard');
    }
  });

  it('gives every role the common screens', () => {
    for (const role of ['User', 'Admin', ...staffRoles]) {
      expect(screensForRole(role)).toEqual(expect.arrayContaining(commonScreens));
    }
  });

  it('has no duplicates', () => {
    for (const role of Object.keys(roleScreens)) {
      const screens = screensForRole(role);
      expect(new Set(screens).size).toBe(screens.length);
    }
  });

  it('gives an unknown, empty or missing role only the common screens', () => {
    expect(screensForRole('Hacker')).toEqual(commonScreens);
    expect(screensForRole('')).toEqual(commonScreens);
    expect(screensForRole(undefined)).toEqual(commonScreens);
    expect(screensForRole(null)).toEqual(commonScreens);
  });

  it('ignores Object.prototype keys used as a role', () => {
    expect(screensForRole('constructor')).toEqual(commonScreens);
    expect(screensForRole('toString')).toEqual(commonScreens);
  });

  it('never includes signed-out-only screens', () => {
    for (const role of Object.keys(roleScreens)) {
      expect(screensForRole(role)).not.toContain('Login');
      expect(screensForRole(role)).not.toContain('Register');
    }
    expect(signedOutScreens).toEqual(['Home', 'Login', 'Register', 'ForgotPassword']);
  });
});

describe('canAccess', () => {
  it('lets patients use patient screens but not admin screens', () => {
    for (const s of patientOnly) expect(canAccess('User', s)).toBe(true);
    for (const s of adminOnly) expect(canAccess('User', s)).toBe(false);
  });

  it('lets admins use admin screens but not patient booking screens', () => {
    for (const s of adminOnly) expect(canAccess('Admin', s)).toBe(true);
    for (const s of patientOnly) expect(canAccess('Admin', s)).toBe(false);
  });

  it('keeps staff roles out of patient and admin screens', () => {
    for (const role of staffRoles) {
      for (const s of [...patientOnly, ...adminOnly]) expect(canAccess(role, s)).toBe(false);
      expect(canAccess(role, 'Assistant')).toBe(true);
      expect(canAccess(role, 'ChangePassword')).toBe(true);
    }
  });

  it('is case-sensitive like the role from /auth/check-info', () => {
    expect(canAccess('admin', 'AdminAccounts')).toBe(false);
  });
});

describe('linking', () => {
  it('has a path for every screen any role can open', () => {
    const paths = linking.config?.screens ?? {};
    const all = new Set([...signedOutScreens, ...Object.keys(roleScreens).flatMap(screensForRole)]);
    for (const name of all) expect(paths).toHaveProperty(name);
  });
});

describe('staff screens in the shared role table', () => {
  it('lets each staff role open its own screens and no other role', () => {
    expect(canAccess('Pharmacist', 'PharmacistPrescriptions')).toBe(true);
    expect(canAccess('Doctor', 'DoctorExam')).toBe(true);
    expect(canAccess('HeadNurse', 'NurseCheckIn')).toBe(true);
    expect(canAccess('Cashier', 'CashierPayment')).toBe(true);
    expect(canAccess('SupportAgent', 'SupportChat')).toBe(true);
    expect(canAccess('User', 'PharmacistPrescriptions')).toBe(false);
    expect(canAccess('Doctor', 'CashierPayment')).toBe(false);
    expect(canAccess('Admin', 'DoctorExam')).toBe(false);
  });
});
