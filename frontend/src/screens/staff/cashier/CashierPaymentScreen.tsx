import React, { useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { cashierApi } from '../../../services/staffApi';
import { errorText, formatDay, formatMoney, paymentCodeKind, unwrap } from '../../../utils/staff';
import type { BillDetails } from '../../../types/staff';
import { staffStyles as s } from '../styles';

export const CashierPaymentScreen: React.FC = () => {
  const [code, setCode] = useState('');
  const [bill, setBill] = useState<BillDetails | null>(null);
  const [paid, setPaid] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const paymentCode = code.trim().toUpperCase();

  const lookUp = async () => {
    setBill(null);
    setPaid(false);
    if (!paymentCodeKind(paymentCode)) return setError('Mã thanh toán bắt đầu bằng MT, HA, DI hoặc RX');
    setError('');
    setBusy(true);
    try {
      setBill(await unwrap(cashierApi.bill(paymentCode)));
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  const pay = async () => {
    if (!bill) return;
    setBusy(true);
    setError('');
    try {
      const response = await unwrap(cashierApi.payCash(bill.code));
      if (response.success) setPaid(true);
      else setError('Thanh toán không thành công');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Thu ngân</Text>
          <Card style={s.card}>
            <Input
              label="Mã thanh toán"
              placeholder="MT..., HA..., DI... hoặc RX..."
              value={code}
              onChangeText={setCode}
              autoCapitalize="characters"
              maxLength={50}
              onSubmitEditing={lookUp}
            />
            {error && !bill ? <Text style={s.error}>{error}</Text> : null}
            <Button title="Tra cứu" onPress={lookUp} loading={busy && !bill} />
          </Card>

          {bill ? (
            <Card style={s.card}>
              <Text style={s.title}>{paymentCodeKind(bill.code)}</Text>
              <Text style={s.text}>Bệnh nhân: {bill.patientName}</Text>
              <Text style={s.secondary}>
                Ngày sinh: {formatDay(bill.patientDateOfBirth)} · SĐT: {bill.phoneNumber ?? '-'}
              </Text>
              <Text style={s.secondary}>Ngày lập: {formatDay(bill.issuedDate)}</Text>
              {bill.note ? <Text style={s.secondary}>Ghi chú: {bill.note}</Text> : null}
              <Text style={[s.title, { marginTop: 8 }]}>Số tiền: {formatMoney(bill.amount)}</Text>
              {error ? <Text style={s.error}>{error}</Text> : null}
              {paid ? (
                <Text style={s.success}>Đã thu tiền mặt cho mã {bill.code}</Text>
              ) : (
                <Button title="Thu tiền mặt" onPress={pay} loading={busy} />
              )}
            </Card>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
