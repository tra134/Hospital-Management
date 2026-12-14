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
  { role: 'Admin', label: 'Admin', icon: 'shield-checkmark-outline', color: '#463A82' },
  { role: 'User', label: 'Bệnh nhân', icon: 'person-outline', color: '#6B58B5' },
  { role: 'Doctor', label: 'Bác sĩ', icon: 'medkit-outline', color: '#8F7FCF' },
  { role: 'HeadDoctor', label: 'Trưởng khoa', icon: 'ribbon-outline', color: '#574799' },
  { role: 'Nurse', label: 'Y tá', icon: 'bandage-outline', color: '#7D6CC0' },
  { role: 'HeadNurse', label: 'Điều dưỡng trưởng', icon: 'people-outline', color: '#5E4DA3' },
  { role: 'Cashier', label: 'Thu ngân', icon: 'cash-outline', color: '#9A8CD6' },
  { role: 'Pharmacist', label: 'Dược sĩ', icon: 'medical-outline', color: '#6F5FB8' },
  { role: 'SupportAgent', label: 'Hỗ trợ', icon: 'chatbubbles-outline', color: '#8574CC' },
  { role: 'LaboratoryTechnician', label: 'Kỹ thuật viên XN', icon: 'flask-outline', color: '#5F5C74' },
];

/**
 * The demo block shows only when EXPO_PUBLIC_DEMO_LOGIN is exactly "true". Expo inlines
 * `process.env.EXPO_PUBLIC_*` at build time, so it must be read by its full name.
 */
export function isDemoLoginEnabled(value: string | undefined = process.env.EXPO_PUBLIC_DEMO_LOGIN): boolean {
  return value === 'true';
}
