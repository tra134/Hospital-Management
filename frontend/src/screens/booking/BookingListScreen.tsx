import React, { useCallback, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, ActivityIndicator } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ApiError, bookingApi } from '../../services/api';
import type { AccountBooking, BookingItem, RootNavigation } from '../../types';

const formatDate = (value: string) => {
  const [year, month, day] = value.split('-');
  return year && month && day ? `${day}/${month}/${year}` : value;
};

const statusLabel = (booking: BookingItem) => {
  if (booking.cancelled) return 'Đã hủy';
  return booking.status ? 'Đã khám' : 'Chờ khám';
};

const statusColor = (booking: BookingItem) => {
  if (booking.cancelled) return colors.error;
  return booking.status ? colors.success : colors.warning;
};

export const BookingListScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [accounts, setAccounts] = useState<AccountBooking[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setLoading(true);
        try {
          const response = await bookingApi.list();
          if (!active) return;
          if (response.success) {
            setAccounts(response.data ?? []);
            setError('');
          } else {
            setError(response.message);
          }
        } catch (e) {
          if (active) setError(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
        } finally {
          if (active) setLoading(false);
        }
      })();
      return () => {
        active = false;
      };
    }, []),
  );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Button
            title="Đặt lịch khám"
            onPress={() => navigation.navigate('DepartmentList')}
            style={styles.button}
          />
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {!loading && !error && accounts.length === 0 ? (
            <Text style={styles.text}>Chưa có lịch hẹn nào</Text>
          ) : null}
          {accounts.map((account) => (
            <Card key={account.patientProfileId} style={styles.card}>
              <Text style={styles.title}>{account.fullName}</Text>
              {account.bookings.length === 0 ? (
                <Text style={styles.text}>Chưa có lịch hẹn nào</Text>
              ) : (
                account.bookings.map((booking) => (
                  <View key={booking.bookingID} style={styles.row}>
                    <Text style={styles.date}>{formatDate(booking.date)}</Text>
                    <Text style={styles.text}>{booking.departmentName}</Text>
                    <Text style={styles.secondary}>BS. {booking.doctorName}</Text>
                    <Text style={styles.secondary}>Số thứ tự: {booking.queueNumber}</Text>
                    <Text style={[styles.status, { color: statusColor(booking) }]}>
                      {statusLabel(booking)}
                    </Text>
                  </View>
                ))
              )}
            </Card>
          ))}
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  card: { marginBottom: spacing.md },
  button: { marginBottom: spacing.md },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  row: {
    paddingVertical: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.border,
  },
  date: { ...typography.button, color: colors.primary },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  status: { ...typography.bodySmall, fontWeight: '600' },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
