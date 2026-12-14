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
  { role: 'Admin', label: 'Admin', icon: 'shield-checkmark-outline', color: '#023E8A' },
  { role: 'User', label: 'Bệnh nhân', icon: 'person-outline', color: '#0077B6' },
  { role: 'Doctor', label: 'Bác sĩ', icon: 'medkit-outline', color: '#00A6C8' },
  { role: 'HeadDoctor', label: 'Trưởng khoa', icon: 'ribbon-outline', color: '#6C3FC5' },
  { role: 'Nurse', label: 'Y tá', icon: 'bandage-outline', color: '#D9487D' },
  { role: 'HeadNurse', label: 'Điều dưỡng trưởng', icon: 'people-outline', color: '#B0306A' },
  { role: 'Cashier', label: 'Thu ngân', icon: 'cash-outline', color: '#1E9E5A' },
  { role: 'Pharmacist', label: 'Dược sĩ', icon: 'medical-outline', color: '#138D75' },
  { role: 'SupportAgent', label: 'Hỗ trợ', icon: 'chatbubbles-outline', color: '#D9820B' },
  { role: 'LaboratoryTechnician', label: 'Kỹ thuật viên XN', icon: 'flask-outline', color: '#5A6B7B' },
];

/**
 * The demo block shows only when EXPO_PUBLIC_DEMO_LOGIN is exactly "true". Expo inlines
 * `process.env.EXPO_PUBLIC_*` at build time, so it must be read by its full name.
 */
export function isDemoLoginEnabled(value: string | undefined = process.env.EXPO_PUBLIC_DEMO_LOGIN): boolean {
  return value === 'true';
}
