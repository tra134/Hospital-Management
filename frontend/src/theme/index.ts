// Soft UI / flat 2.0 design tokens: monochrome lavender, charcoal text, pill shapes,
// separation by whitespace and tonal surfaces instead of borders or shadows.
export const colors = {
  primary: '#6B58B5',
  primaryLight: '#C9BFEA',
  primaryDark: '#463A82',
  secondary: '#8F7FCF',
  accent: '#B2A6E0',
  background: '#F7F5FC',
  surface: '#FFFFFF',
  surfaceAlt: '#F1EEFA',
  text: '#2E2E3A',
  textSecondary: '#5F5C74',
  textLight: '#67637C',
  // Kept for compatibility: used as soft tonal fills, never as hard outlines.
  border: '#E6E1F5',
  borderLight: '#EFEBF9',
  success: '#4F7F6A',
  warning: '#9A6A1F',
  error: '#A3424F',
  errorSoft: '#F7E8EA',
  white: '#FFFFFF',
  black: '#2E2E3A',
  overlay: 'rgba(46, 46, 58, 0.4)',
  lavender: {
    50: '#F7F5FC',
    100: '#F1EEFA',
    200: '#E6E1F5',
    300: '#D2C9EE',
    400: '#B2A6E0',
    500: '#8F7FCF',
    600: '#6B58B5',
    700: '#574799',
    800: '#463A82',
    900: '#2F2759',
  },
  gradient: {
    primary: ['#6B58B5', '#8F7FCF'] as const,
    light: ['#F1EEFA', '#F7F5FC'] as const,
    hero: ['#EDE9F8', '#F1EEFA', '#F7F5FC'] as const,
    heroSubtle: ['#F1EEFA', '#F7F5FC', '#F7F5FC'] as const,
    heroLeft: ['#EDE9F8', '#E6E1F5'] as const,
    card: ['#FFFFFF', '#FFFFFF'] as const,
    medical: ['#E6E1F5', '#EDE9F8', '#F1EEFA'] as const,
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
