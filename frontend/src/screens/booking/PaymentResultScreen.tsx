import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, ActivityIndicator } from 'react-native';
import { RouteProp, useNavigation, useRoute } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ApiError, transactionApi } from '../../services/api';
import type { RootNavigation, RootStackParamList, TransactionInfo } from '../../types';

const STATUS_LABELS: Record<TransactionInfo['status'], string> = {
  PENDING: 'Đang xử lý',
  SUCCESS: 'Thành công',
  FAILED: 'Thất bại',
};

const STATUS_COLORS: Record<TransactionInfo['status'], string> = {
  PENDING: colors.warning,
  SUCCESS: colors.success,
  FAILED: colors.error,
};

const formatDateTime = (value: string) => {
  const date = new Date(value);
  return isNaN(date.getTime()) ? value : date.toLocaleString('vi-VN');
};

export const PaymentResultScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const route = useRoute<RouteProp<RootStackParamList, 'PaymentResult'>>();
  const transactionId = route.params?.transactionId;
  const [transaction, setTransaction] = useState<TransactionInfo | null>(null);
  const [loading, setLoading] = useState(!!transactionId);
  const [error, setError] = useState('');

  const load = useCallback(async (isActive: () => boolean) => {
    if (!transactionId) return;
    setLoading(true);
    try {
      const response = await transactionApi.get(transactionId);
      if (!isActive()) return;
      if (response.success && response.data) {
        setTransaction(response.data);
        setError('');
      } else {
        setError(response.message);
      }
    } catch (e) {
      if (isActive()) setError(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
    } finally {
      if (isActive()) setLoading(false);
    }
  }, [transactionId]);

  useEffect(() => {
    let active = true;
    load(() => active);
    return () => {
      active = false;
    };
  }, [load]);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Card style={styles.card}>
            {!transactionId ? (
              <>
                <Text style={[styles.title, { color: colors.success }]}>Thanh toán thành công</Text>
                <Text style={styles.text}>Lịch hẹn của bạn đã được đặt.</Text>
              </>
            ) : (
              <>
                <Text style={styles.title}>Kết quả thanh toán</Text>
                {loading ? <ActivityIndicator color={colors.primary} /> : null}
                {error ? <Text style={styles.error}>{error}</Text> : null}
                {transaction ? (
                  <>
                    <Text style={[styles.status, { color: STATUS_COLORS[transaction.status] }]}>
                      {STATUS_LABELS[transaction.status] ?? transaction.status}
                    </Text>
                    <Text style={styles.text}>
                      Số tiền: {transaction.amount.toLocaleString('vi-VN')} đ
                    </Text>
                    <Text style={styles.text}>Phương thức: {transaction.paymentMethod}</Text>
                    <Text style={styles.secondary}>
                      Thời gian: {formatDateTime(transaction.createdAt)}
                    </Text>
                  </>
                ) : null}
                <Button
                  title="Kiểm tra lại"
                  variant="outline"
                  onPress={() => load(() => true)}
                  loading={loading}
                  disabled={loading}
                  style={styles.button}
                />
              </>
            )}
          </Card>

          <Button
            title="Xem lịch hẹn"
            onPress={() => navigation.navigate('BookingList')}
            style={styles.button}
          />
          <Button
            title="Về trang chủ"
            variant="ghost"
            onPress={() => navigation.navigate('Dashboard')}
            style={styles.button}
          />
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
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  status: { ...typography.h2, marginBottom: spacing.sm },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
  button: { marginTop: spacing.sm },
});
