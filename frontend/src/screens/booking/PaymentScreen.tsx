import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
  Linking,
  Platform,
} from 'react-native';
import { RouteProp, useFocusEffect, useNavigation, useRoute } from '@react-navigation/native';
import { colors, spacing, typography, borderRadius } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { Input } from '../../components/common/Input';
import {
  ApiError,
  bookingApi,
  walletApi,
  transactionIdFromVnPayUrl,
} from '../../services/api';
import { BookingSummaryCard } from './DoctorScheduleScreen';
import type { PaymentMethod, RootNavigation, RootStackParamList, WalletInfo } from '../../types';

const formatMoney = (value: number) => `${value.toLocaleString('vi-VN')} đ`;

const METHODS: { value: PaymentMethod; label: string }[] = [
  { value: 'VNPAY', label: 'VNPAY' },
  { value: 'MOMO', label: 'MoMo' },
  { value: 'WALLET', label: 'Ví bệnh viện' },
];

export const PaymentScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const route = useRoute<RouteProp<RootStackParamList, 'Payment'>>();
  const { patientProfileId, timeSlotIds, total, summary } = route.params;
  const [method, setMethod] = useState<PaymentMethod>('VNPAY');
  const [wallet, setWallet] = useState<WalletInfo | null>(null);
  const [walletLoading, setWalletLoading] = useState(true);
  const [walletError, setWalletError] = useState('');
  const [pin, setPin] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setWalletLoading(true);
        try {
          const response = await walletApi.info();
          if (!active) return;
          if (response.success) {
            setWallet(response.data ?? null);
            setWalletError('');
          } else {
            setWalletError(response.message);
          }
        } catch (e) {
          if (active) setWalletError(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
        } finally {
          if (active) setWalletLoading(false);
        }
      })();
      return () => {
        active = false;
      };
    }, []),
  );

  const walletAvailable = !!wallet && wallet.walletCreatedAt !== null;

  const handlePay = async () => {
    if (submitting) return;
    if (method === 'WALLET' && !pin) {
      setError('Vui lòng nhập mã PIN');
      return;
    }
    setSubmitting(true);
    setError('');
    try {
      const response = await bookingApi.create(
        patientProfileId,
        timeSlotIds,
        method,
        method === 'WALLET' ? pin : undefined,
        // The web gets MoMo's QR payment page; phones get the app deep link.
        Platform.OS !== 'web',
      );
      if (!response.success || !response.data) {
        setError(response.message);
        return;
      }
      const data = response.data;
      if (data.paymentMethod === 'VNPAY') {
        await Linking.openURL(data.paymentUrl);
        const transactionId = transactionIdFromVnPayUrl(data.paymentUrl);
        if (transactionId) navigation.navigate('PaymentResult', { transactionId });
      } else if (data.paymentMethod === 'MOMO') {
        await Linking.openURL('paymentUrl' in data ? data.paymentUrl : data.deepLink);
      } else if (data.success) {
        navigation.navigate('PaymentResult', { transactionId: undefined });
      } else {
        setError(response.message);
      }
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          {summary ? <BookingSummaryCard summary={summary} style={styles.card} /> : null}

          <Card style={styles.card}>
            <Text style={styles.secondary}>Tổng tiền</Text>
            <Text style={styles.total}>{formatMoney(total)}</Text>
          </Card>

          <Card style={styles.card}>
            <Text style={styles.title}>Phương thức thanh toán</Text>
            {METHODS.map((item) => {
              const disabled = item.value === 'WALLET' && !walletAvailable;
              const selected = method === item.value;
              return (
                <TouchableOpacity
                  key={item.value}
                  style={[styles.option, selected && styles.optionSelected, disabled && styles.optionDisabled]}
                  activeOpacity={0.7}
                  disabled={disabled}
                  onPress={() => {
                    setMethod(item.value);
                    setError('');
                  }}
                >
                  <Text style={[styles.text, selected && styles.optionTextSelected]}>{item.label}</Text>
                  {item.value === 'WALLET' ? (
                    walletLoading ? (
                      <ActivityIndicator color={colors.primary} />
                    ) : walletError ? (
                      <Text style={styles.error}>{walletError}</Text>
                    ) : walletAvailable ? (
                      <Text style={styles.secondary}>Số dư: {formatMoney(wallet.balance)}</Text>
                    ) : (
                      <Text style={styles.secondary}>Bạn chưa mở ví</Text>
                    )
                  ) : null}
                </TouchableOpacity>
              );
            })}

            {method === 'WALLET' ? (
              <Input
                label="Mã PIN"
                placeholder="Nhập mã PIN ví"
                value={pin}
                onChangeText={setPin}
                isPassword
                keyboardType="number-pad"
                containerStyle={styles.pin}
              />
            ) : null}
          </Card>

          {error ? <Text style={styles.error}>{error}</Text> : null}
          <Button
            title="Thanh toán"
            onPress={handlePay}
            loading={submitting}
            disabled={submitting || (method === 'WALLET' && !walletAvailable)}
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
  total: { ...typography.h2, color: colors.primary },
  option: {
    padding: spacing.md,
    marginBottom: spacing.sm,
    borderWidth: 1.5,
    borderColor: colors.border,
    borderRadius: borderRadius.md,
  },
  optionSelected: { borderColor: colors.primary, backgroundColor: colors.surfaceAlt },
  optionDisabled: { opacity: 0.5 },
  optionTextSelected: { color: colors.primary, fontWeight: '600' },
  pin: { marginTop: spacing.sm, marginBottom: 0 },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
