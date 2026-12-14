import React, { useState } from 'react';
import { View, Text, StyleSheet, TouchableOpacity, ActivityIndicator } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography } from '../../theme';
import { Button } from '../common/Button';
import { authApi } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { demoRoles, isDemoLoginEnabled, type DemoRole } from '../../utils/demoLogin';

type IconName = keyof typeof Ionicons.glyphMap;

/**
 * "Đăng nhập thử": a button that opens a grid of roles; picking one signs in as that role's demo
 * account. Shared by the Login and Register screens. Renders nothing unless
 * EXPO_PUBLIC_DEMO_LOGIN=true (the backend must also run with APP_DEMO_ENABLED=true).
 */
export const DemoLoginPanel: React.FC = () => {
  const { signIn } = useAuth();
  const [open, setOpen] = useState(false);
  const [pending, setPending] = useState<DemoRole | null>(null);
  const [error, setError] = useState('');

  if (!isDemoLoginEnabled()) return null;

  const handlePick = async (role: DemoRole) => {
    setError('');
    setPending(role);
    try {
      const response = await authApi.demoLogin(role);
      if (response.success && response.data) {
        await signIn(response.data);
      } else {
        setError(response.message || 'Không thể đăng nhập thử.');
      }
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể đăng nhập thử.');
    } finally {
      setPending(null);
    }
  };

  return (
    <View style={styles.container}>
      <View style={styles.divider}>
        <View style={styles.line} />
        <Text style={styles.dividerText}>hoặc</Text>
        <View style={styles.line} />
      </View>
      <Button
        title="Đăng nhập thử"
        variant="outline"
        onPress={() => setOpen((v) => !v)}
        icon={
          <Ionicons
            name={open ? 'chevron-up' : 'flash-outline'}
            size={18}
            color={colors.primary}
          />
        }
      />
      {open ? (
        <View style={styles.panel}>
          <Text style={styles.hint}>Chọn vai trò để vào nhanh bằng tài khoản demo</Text>
          <View style={styles.grid}>
            {demoRoles.map((item) => {
              const busy = pending === item.role;
              return (
                <TouchableOpacity
                  key={item.role}
                  style={[styles.tile, pending && !busy ? styles.tileDimmed : null]}
                  onPress={() => handlePick(item.role)}
                  disabled={pending !== null}
                  activeOpacity={0.7}
                  accessibilityRole="button"
                  accessibilityLabel={`Đăng nhập thử với vai trò ${item.label}`}
                >
                  <View style={[styles.iconWrap, { backgroundColor: `${item.color}1A` }]}>
                    {busy ? (
                      <ActivityIndicator size="small" color={item.color} />
                    ) : (
                      <Ionicons name={item.icon as IconName} size={18} color={item.color} />
                    )}
                  </View>
                  <Text style={styles.tileLabel} numberOfLines={2}>
                    {item.label}
                  </Text>
                </TouchableOpacity>
              );
            })}
          </View>
          {error ? <Text style={styles.error}>{error}</Text> : null}
        </View>
      ) : null}
    </View>
  );
};

const styles = StyleSheet.create({
  container: { marginTop: spacing.lg },
  divider: { flexDirection: 'row', alignItems: 'center', marginBottom: spacing.md },
  line: { flex: 1, height: 1, backgroundColor: colors.border },
  dividerText: { ...typography.caption, color: colors.textLight, marginHorizontal: spacing.sm },
  panel: {
    marginTop: spacing.md,
    padding: spacing.md,
    borderRadius: borderRadius.lg,
    backgroundColor: colors.surfaceAlt,
    borderWidth: 1,
    borderColor: colors.borderLight,
  },
  hint: { ...typography.bodySmall, color: colors.textSecondary, marginBottom: spacing.sm },
  grid: { flexDirection: 'row', flexWrap: 'wrap', justifyContent: 'space-between' },
  tile: {
    width: '48.5%',
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.sm,
    marginTop: spacing.sm,
    borderRadius: borderRadius.md,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.border,
  },
  tileDimmed: { opacity: 0.5 },
  iconWrap: {
    width: 32,
    height: 32,
    borderRadius: borderRadius.full,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: spacing.sm,
  },
  tileLabel: { ...typography.bodySmall, color: colors.text, fontWeight: '500', flex: 1 },
  error: { ...typography.bodySmall, color: colors.error, marginTop: spacing.md },
});
