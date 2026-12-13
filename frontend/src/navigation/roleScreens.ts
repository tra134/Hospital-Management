import type { RootStackParamList } from '../types';
import { staffRoleScreens } from './staffRoles';

export type ScreenName = keyof RootStackParamList;

/** Screens shown only when signed out. */
export const signedOutScreens: ScreenName[] = ['Home', 'Login', 'Register', 'ForgotPassword'];

/** Screens every signed-in role can open. 'Dashboard' stays first: it is the initial route. */
export const commonScreens: ScreenName[] = ['Dashboard', 'Home', 'Assistant', 'ChangePassword'];

/**
 * Extra screens per role, keyed by the role string from /auth/check-info.
 * Roles with no entry (or an empty list) get only `commonScreens`.
 * To add screens for a role, add its names to that role's list.
 */
export const roleScreens: Record<string, ScreenName[]> = {
  User: [
    'Account',
    'PatientProfiles',
    'PatientProfileForm',
    'AddProfile',
    'MedicalRecords',
    'MedicalRecordDetail',
    'DepartmentList',
    'DoctorList',
    'DoctorSchedule',
    'Payment',
    'PaymentResult',
    'BookingList',
  ],
  Admin: [
    'AdminStatistics',
    'AdminAccounts',
    'AdminStaffs',
    'AdminDepartments',
    'AdminDepartmentDetail',
    'AdminRooms',
    'AdminServices',
    'AdminMedicines',
    'AdminSchedules',
  ],
  // Staff lists live in staffRoles.ts next to the staff screens.
  Doctor: staffRoleScreens.Doctor,
  HeadDoctor: staffRoleScreens.HeadDoctor,
  Nurse: staffRoleScreens.Nurse,
  HeadNurse: staffRoleScreens.HeadNurse,
  Cashier: staffRoleScreens.Cashier,
  Pharmacist: staffRoleScreens.Pharmacist,
  LaboratoryTechnician: staffRoleScreens.LaboratoryTechnician,
  SupportAgent: staffRoleScreens.SupportAgent,
};

/** Signed-in screens for a role, common screens first, without duplicates. */
export function screensForRole(role: string | null | undefined): ScreenName[] {
  const extra = role && Object.prototype.hasOwnProperty.call(roleScreens, role) ? roleScreens[role] : [];
  return [...new Set([...commonScreens, ...extra])];
}

export function canAccess(role: string | null | undefined, screen: ScreenName): boolean {
  return screensForRole(role).includes(screen);
}
