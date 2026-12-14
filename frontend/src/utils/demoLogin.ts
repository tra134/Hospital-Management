// Demo login ("Đăng nhập thử"). Pure data and helpers so they can be unit tested.

/** Role strings accepted by POST /auth/demo-login; the same names /auth/check-info returns. */
export type DemoRole =
  | 'Admin'
  | 'User'
  | 'Doctor'
  | 'HeadDoctor'
  | 'Nurse'
  | 'HeadNurse'
  | 'Cashier'
  | 'Pharmacist'
  | 'SupportAgent'
  | 'LaboratoryTechnician';

/** `icon` is an Ionicons name, cast at the call site like `staffTilesForRole`. */
export const demoRoles: { role: DemoRole; label: string; icon: string; color: string }[] = [
  { role: 'Admin', label: 'Admin', icon: 'shield-checkmark-outline', color: '#1D4874' },
  { role: 'User', label: 'Bệnh nhân', icon: 'person-outline', color: '#2F6FAE' },
  { role: 'Doctor', label: 'Bác sĩ', icon: 'medkit-outline', color: '#5E97CC' },
  { role: 'HeadDoctor', label: 'Trưởng khoa', icon: 'ribbon-outline', color: '#255A8F' },
  { role: 'Nurse', label: 'Y tá', icon: 'bandage-outline', color: '#3F7FBE' },
  { role: 'HeadNurse', label: 'Điều dưỡng trưởng', icon: 'people-outline', color: '#2A6399' },
  { role: 'Cashier', label: 'Thu ngân', icon: 'cash-outline', color: '#6A9FD1' },
  { role: 'Pharmacist', label: 'Dược sĩ', icon: 'medical-outline', color: '#3474B3' },
  { role: 'SupportAgent', label: 'Hỗ trợ', icon: 'chatbubbles-outline', color: '#4F8CC6' },
  { role: 'LaboratoryTechnician', label: 'Kỹ thuật viên XN', icon: 'flask-outline', color: '#535C6B' },
];

/**
 * The demo block shows only when EXPO_PUBLIC_DEMO_LOGIN is exactly "true". Expo inlines
 * `process.env.EXPO_PUBLIC_*` at build time, so it must be read by its full name.
 */
export function isDemoLoginEnabled(value: string | undefined = process.env.EXPO_PUBLIC_DEMO_LOGIN): boolean {
  return value === 'true';
}
