import React, { useCallback, useState } from 'react';
import { StyleSheet, Text, TouchableOpacity, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { borderRadius, colors, spacing, typography } from '../../theme';
import type { RootNavigation } from '../../types';
import { notificationApi } from '../../services/staffApi';
import { unreadBadge } from '../../utils/staff';

export const UNREAD_POLL_MS = 30000;

/** Bell with the unread staff notification count; polls while the screen is focused. */
export const StaffBell: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [unread, setUnread] = useState(0);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      const poll = async () => {
        try {
          const res = await notificationApi.unreadCount();
          if (active && res.success) setUnread(res.data.unread);
        } catch {
          // The next tick tries again.
        }
      };
      poll();
      const timer = setInterval(poll, UNREAD_POLL_MS);
      return () => {
        active = false;
        clearInterval(timer);
      };
    }, []),
  );

  return (
    <TouchableOpacity
      style={styles.bell}
      accessibilityRole="button"
      accessibilityLabel={`Thông báo, ${unread} chưa đọc`}
      onPress={() => navigation.navigate('StaffNotifications')}
    >
      <Ionicons name="notifications-outline" size={24} color={colors.primary} />
      {unread > 0 ? (
        <View style={styles.badge}>
          <Text style={styles.badgeText}>{unreadBadge(unread)}</Text>
        </View>
      ) : null}
    </TouchableOpacity>
  );
};

const styles = StyleSheet.create({
  bell: {
    position: 'absolute',
    top: spacing.md,
    right: spacing.md,
    width: 48,
    height: 48,
    borderRadius: borderRadius.full,
    backgroundColor: colors.surface,
    alignItems: 'center',
    justifyContent: 'center',
  },
  badge: {
    position: 'absolute',
    top: 0,
    right: 0,
    minWidth: 20,
    paddingHorizontal: spacing.xs,
    borderRadius: borderRadius.full,
    backgroundColor: colors.error,
    alignItems: 'center',
  },
  badgeText: { ...typography.caption, color: colors.white },
});
