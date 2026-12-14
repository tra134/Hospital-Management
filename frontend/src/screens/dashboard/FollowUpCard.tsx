import React, { useCallback, useState } from 'react';
import { StyleSheet, Text, View } from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useFocusEffect } from '@react-navigation/native';
import { borderRadius, colors, spacing, typography } from '../../theme';
import { followUpApi } from '../../services/api';
import { formatDay } from '../../utils/staff';
import type { FollowUpReminder } from '../../types';

/** Upcoming re-examination dates of the patient (GET /patients/follow-ups). Hidden when there are none. */
export const FollowUpCard: React.FC = () => {
  const [items, setItems] = useState<FollowUpReminder[]>([]);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      followUpApi
        .list()
        .then((res) => {
          if (active && res.success) setItems(res.data.filter((f) => f.state !== 'CANCELLED'));
        })
        .catch(() => {});
      return () => {
        active = false;
      };
    }, []),
  );

  if (items.length === 0) return null;
  return (
    <View style={styles.card}>
      <View style={styles.header}>
        <Ionicons name="calendar-outline" size={22} color={colors.primary} />
        <Text style={styles.title}>Lịch tái khám</Text>
      </View>
      {items.map((f) => (
        <View key={f.followUpReminderId} style={styles.row}>
          <Text style={styles.date}>{formatDay(f.followUpDate)}</Text>
          <View style={styles.flex}>
            <Text style={styles.text}>{f.patientName ?? ''}</Text>
            <Text style={styles.secondary}>
              {[f.departmentName, f.doctorName ? `BS ${f.doctorName}` : null].filter(Boolean).join(' · ')}
            </Text>
          </View>
        </View>
      ))}
    </View>
  );
};

const styles = StyleSheet.create({
  card: {
    backgroundColor: colors.surface,
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    marginTop: spacing.xl,
    gap: spacing.sm,
  },
  header: { flexDirection: 'row', alignItems: 'center', gap: spacing.xs },
  title: { ...typography.h3, color: colors.text },
  row: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: colors.surfaceAlt,
    borderRadius: borderRadius.md,
    padding: spacing.sm,
  },
  flex: { flex: 1 },
  date: { ...typography.button, color: colors.primary },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
});
