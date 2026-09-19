import { colors, spacing, borderRadius, typography, shadows } from '../../frontend/src/theme';

describe('Theme', () => {
  describe('colors', () => {
    it('should have primary color defined', () => {
      expect(colors.primary).toBeDefined();
      expect(colors.primary).toBe('#0077B6');
    });

    it('should have all required color categories', () => {
      expect(colors.primary).toBeDefined();
      expect(colors.primaryLight).toBeDefined();
      expect(colors.primaryDark).toBeDefined();
      expect(colors.secondary).toBeDefined();
      expect(colors.background).toBeDefined();
      expect(colors.surface).toBeDefined();
      expect(colors.text).toBeDefined();
      expect(colors.textSecondary).toBeDefined();
      expect(colors.success).toBeDefined();
      expect(colors.warning).toBeDefined();
      expect(colors.error).toBeDefined();
      expect(colors.white).toBeDefined();
      expect(colors.black).toBeDefined();
    });

    it('should have gradient presets', () => {
      expect(colors.gradient).toBeDefined();
      expect(colors.gradient.primary).toBeDefined();
      expect(colors.gradient.light).toBeDefined();
      expect(colors.gradient.hero).toBeDefined();
      expect(colors.gradient.heroSubtle).toBeDefined();
      expect(colors.gradient.heroLeft).toBeDefined();
    });
  });

  describe('spacing', () => {
    it('should have all spacing values', () => {
      expect(spacing.xs).toBe(4);
      expect(spacing.sm).toBe(8);
      expect(spacing.md).toBe(16);
      expect(spacing.lg).toBe(24);
      expect(spacing.xl).toBe(32);
      expect(spacing.xxl).toBe(48);
    });

    it('should have ascending spacing values', () => {
      expect(spacing.xs).toBeLessThan(spacing.sm);
      expect(spacing.sm).toBeLessThan(spacing.md);
      expect(spacing.md).toBeLessThan(spacing.lg);
      expect(spacing.lg).toBeLessThan(spacing.xl);
      expect(spacing.xl).toBeLessThan(spacing.xxl);
    });
  });

  describe('borderRadius', () => {
    it('should have all border radius values', () => {
      expect(borderRadius.sm).toBeDefined();
      expect(borderRadius.md).toBeDefined();
      expect(borderRadius.lg).toBeDefined();
      expect(borderRadius.xl).toBeDefined();
      expect(borderRadius.full).toBeDefined();
    });

    it('should have ascending border radius values', () => {
      expect(borderRadius.sm).toBeLessThan(borderRadius.md);
      expect(borderRadius.md).toBeLessThan(borderRadius.lg);
      expect(borderRadius.lg).toBeLessThan(borderRadius.xl);
    });
  });

  describe('typography', () => {
    it('should have all typography levels', () => {
      expect(typography.h1).toBeDefined();
      expect(typography.h2).toBeDefined();
      expect(typography.h3).toBeDefined();
      expect(typography.body).toBeDefined();
      expect(typography.bodySmall).toBeDefined();
      expect(typography.caption).toBeDefined();
      expect(typography.button).toBeDefined();
    });

    it('should have font sizes for all levels', () => {
      expect(typography.h1.fontSize).toBeDefined();
      expect(typography.h2.fontSize).toBeDefined();
      expect(typography.h3.fontSize).toBeDefined();
      expect(typography.body.fontSize).toBeDefined();
    });

    it('should have font weights for all levels', () => {
      expect(typography.h1.fontWeight).toBeDefined();
      expect(typography.h2.fontWeight).toBeDefined();
      expect(typography.body.fontWeight).toBeDefined();
    });
  });

  describe('shadows', () => {
    it('should have all shadow levels', () => {
      expect(shadows.sm).toBeDefined();
      expect(shadows.md).toBeDefined();
      expect(shadows.lg).toBeDefined();
    });

    it('should have shadow properties', () => {
      expect(shadows.sm.shadowColor).toBeDefined();
      expect(shadows.sm.shadowOffset).toBeDefined();
      expect(shadows.sm.shadowOpacity).toBeDefined();
      expect(shadows.sm.shadowRadius).toBeDefined();
    });
  });
});
