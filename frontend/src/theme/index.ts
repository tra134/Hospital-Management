// Soft UI / flat 2.0 design tokens: monochrome soft blue, charcoal text, pill shapes,
// separation by whitespace and tonal surfaces instead of borders or shadows.
export const colors = {
  primary: '#2F6FAE',
  primaryLight: '#C2D8EE',
  primaryDark: '#1D4874',
  secondary: '#5E97CC',
  accent: '#93BBE0',
  background: '#F4F8FC',
  surface: '#FFFFFF',
  surfaceAlt: '#EAF2FA',
  text: '#2B2F38',
  textSecondary: '#535C6B',
  textLight: '#5C6575',
  // Kept for compatibility: used as soft tonal fills, never as hard outlines.
  border: '#DCE9F6',
  borderLight: '#EAF2FA',
  success: '#4F7F6A',
  warning: '#9A6A1F',
  error: '#A3424F',
  errorSoft: '#F7E8EA',
  white: '#FFFFFF',
  black: '#2B2F38',
  overlay: 'rgba(43, 47, 56, 0.4)',
  // Monochrome soft blue scale; 600 is primary.
  tint: {
    50: '#F4F8FC',
    100: '#EAF2FA',
    200: '#DCE9F6',
    300: '#C2D8EE',
    400: '#93BBE0',
    500: '#5E97CC',
    600: '#2F6FAE',
    700: '#255A8F',
    800: '#1D4874',
    900: '#14324F',
  },
  gradient: {
    primary: ['#2F6FAE', '#5E97CC'] as const,
    light: ['#EAF2FA', '#F4F8FC'] as const,
    hero: ['#E3EEF9', '#EAF2FA', '#F4F8FC'] as const,
    heroSubtle: ['#EAF2FA', '#F4F8FC', '#F4F8FC'] as const,
    heroLeft: ['#E3EEF9', '#DCE9F6'] as const,
    card: ['#FFFFFF', '#FFFFFF'] as const,
    medical: ['#DCE9F6', '#E3EEF9', '#EAF2FA'] as const,
    warmWhite: ['#FFFFFF', '#FFFFFF'] as const,
  },
};

export const spacing = {
  xs: 6,
  sm: 12,
  md: 20,
  lg: 28,
  xl: 40,
  xxl: 64,
};

export const borderRadius = {
  sm: 12,
  md: 20,
  lg: 24,
  xl: 32,
  full: 999,
};

// System sans-serif; bold large headings, light body copy.
export const typography = {
  h1: { fontSize: 34, fontWeight: '800' as const, lineHeight: 42 },
  h2: { fontSize: 26, fontWeight: '700' as const, lineHeight: 34 },
  h3: { fontSize: 20, fontWeight: '700' as const, lineHeight: 28 },
  body: { fontSize: 16, fontWeight: '300' as const, lineHeight: 24 },
  bodySmall: { fontSize: 14, fontWeight: '300' as const, lineHeight: 20 },
  caption: { fontSize: 12, fontWeight: '400' as const, lineHeight: 16 },
  button: { fontSize: 16, fontWeight: '600' as const, lineHeight: 24 },
};
