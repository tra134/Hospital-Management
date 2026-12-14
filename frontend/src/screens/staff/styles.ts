import { StyleSheet } from 'react-native';
import { borderRadius, colors, spacing, typography } from '../../theme';

// Layout shared by the staff screens, matching the patient screens.
export const staffStyles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  card: { marginBottom: spacing.md },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  heading: { ...typography.h2, color: colors.primaryDark, marginBottom: spacing.md },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  strong: { ...typography.button, color: colors.primary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
  success: { ...typography.bodySmall, color: colors.success, marginBottom: spacing.sm },
  row: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm, flexWrap: 'wrap' },
  listRow: { paddingVertical: spacing.sm },
  spread: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: spacing.sm },
  flex: { flex: 1 },
  chip: {
    paddingVertical: spacing.xs,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.full,
    backgroundColor: colors.surfaceAlt,
  },
  chipActive: { backgroundColor: colors.primary },
  chipText: { ...typography.bodySmall, color: colors.text },
  chipTextActive: { color: colors.white },
  item: { backgroundColor: colors.surfaceAlt, borderRadius: borderRadius.md, padding: spacing.md, marginBottom: spacing.sm },
  itemUnread: { backgroundColor: colors.tint[200] },
  gap: { height: spacing.md },
  mt: { marginTop: spacing.md },
  mb: { marginBottom: spacing.sm },
});
