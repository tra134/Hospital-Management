export const colors = {
  primary: '#0077B6',
  primaryLight: '#90E0EF',
  primaryDark: '#023E8A',
  secondary: '#00B4D8',
  accent: '#48CAE4',
  background: '#F8FDFF',
  surface: '#FFFFFF',
  surfaceAlt: '#F0F7FA',
  text: '#1B1B1B',
  textSecondary: '#5A6B7B',
  textLight: '#8899AA',
  border: '#D6E8F0',
  borderLight: '#E8F4F8',
  success: '#2ECC71',
  warning: '#F39C12',
  error: '#E74C3C',
  white: '#FFFFFF',
  black: '#1B1B1B',
  overlay: 'rgba(0, 0, 0, 0.4)',
  gradient: {
    primary: ['#0077B6', '#00B4D8'] as const,
    light: ['#F0F7FA', '#E8F4F8'] as const,
    hero: ['#023E8A', '#0077B6', '#00B4D8'] as const,
    heroSubtle: ['#E8F4F8', '#F0F7FA', '#F8FDFF'] as const,
    heroLeft: ['#023E8A', '#005A9E'] as const,
    card: ['#FFFFFF', '#F8FDFF'] as const,
    medical: ['#0077B6', '#48CAE4', '#90E0EF'] as const,
    warmWhite: ['#FFFFFF', '#FAFCFF'] as const,
  },
};

export const spacing = {
  xs: 4,
  sm: 8,
  md: 16,
  lg: 24,
  xl: 32,
  xxl: 48,
};

export const borderRadius = {
  sm: 8,
  md: 12,
  lg: 16,
  xl: 24,
  full: 9999,
};

export const typography = {
  h1: { fontSize: 32, fontWeight: '700' as const, lineHeight: 40 },
  h2: { fontSize: 24, fontWeight: '700' as const, lineHeight: 32 },
  h3: { fontSize: 20, fontWeight: '600' as const, lineHeight: 28 },
  body: { fontSize: 16, fontWeight: '400' as const, lineHeight: 24 },
  bodySmall: { fontSize: 14, fontWeight: '400' as const, lineHeight: 20 },
  caption: { fontSize: 12, fontWeight: '400' as const, lineHeight: 16 },
  button: { fontSize: 16, fontWeight: '600' as const, lineHeight: 24 },
};

export const shadows = {
  sm: {
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 1 },
    shadowOpacity: 0.05,
    shadowRadius: 2,
    elevation: 1,
  },
  md: {
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 4 },
    shadowOpacity: 0.08,
    shadowRadius: 8,
    elevation: 4,
  },
  lg: {
    shadowColor: '#000',
    shadowOffset: { width: 0, height: 8 },
    shadowOpacity: 0.12,
    shadowRadius: 16,
    elevation: 8,
  },
};
