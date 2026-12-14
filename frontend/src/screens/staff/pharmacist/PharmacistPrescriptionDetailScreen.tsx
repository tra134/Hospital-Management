import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { RouteProp, useFocusEffect, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { pharmacistApi } from '../../../services/staffApi';
import { errorText, formatDay, formatMoney, unwrap } from '../../../utils/staff';
import type { RootStackParamList } from '../../../types';
import type { PharmacistPrescription } from '../../../types/staff';
import { staffStyles as s } from '../styles';

export const PharmacistPrescriptionDetailScreen: React.FC = () => {
  const { prescriptionId } = useRoute<RouteProp<RootStackParamList, 'PharmacistPrescriptionDetail'>>().params;
  const [prescription, setPrescription] = useState<PharmacistPrescription | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        try {
          const data = await unwrap(pharmacistApi.prescription(prescriptionId));
          if (active) setPrescription(data);
        } catch (e) {
          if (active) setError(errorText(e));
        } finally {
          if (active) setLoading(false);
        }
      })();
      return () => {
        active = false;
      };
    }, [prescriptionId]),
  );

  const dispense = async () => {
    setBusy(true);
    setError('');
    try {
      setPrescription(await unwrap(pharmacistApi.dispense(prescriptionId)));
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  const p = prescription;
  const short = p?.items.some((item) => item.stock !== null && item.stock < item.quantity) ?? false;
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {p ? (
            <>
              <Card style={s.card}>
                <Text style={s.title}>Đơn #RX{p.prescriptionCode}</Text>
                <Text style={s.text}>
                  Bệnh nhân: {p.patientName ?? '-'} · {formatDay(p.patientDateOfBirth)}
                </Text>
                <Text style={s.secondary}>
                  {p.departmentName ?? ''} · BS. {p.doctorName ?? '-'} · {formatDay(p.createdAt)}
                </Text>
                {p.diagnosis ? <Text style={s.secondary}>Chẩn đoán: {p.diagnosis}</Text> : null}
              </Card>
              <Card style={s.card}>
                {p.items.map((item) => {
                  const lacking = item.stock !== null && item.stock < item.quantity && !p.dispensed;
                  return (
                    <View key={item.prescriptionItemId} style={s.listRow}>
                      <View style={s.spread}>
                        <Text style={s.text}>
                          {item.medicineName} × {item.quantity}
                        </Text>
                        <Text style={s.secondary}>{formatMoney(item.totalCost)}</Text>
                      </View>
                      {item.dosageInstruction ? <Text style={s.secondary}>{item.dosageInstruction}</Text> : null}
                      <Text style={lacking ? s.error : s.secondary}>
                        Tồn kho: {item.stock ?? '-'}
                        {lacking ? ' (không đủ)' : ''}
                      </Text>
                    </View>
                  );
                })}
                <Text style={s.strong}>Tổng: {formatMoney(p.totalCost)}</Text>
              </Card>
              {error ? <Text style={s.error}>{error}</Text> : null}
              {p.dispensed ? (
                <Text style={s.success}>Đã cấp thuốc{p.pharmacistName ? ` bởi ${p.pharmacistName}` : ''}</Text>
              ) : (
                <Button title="Xác nhận đã cấp thuốc" onPress={dispense} loading={busy} disabled={short} />
              )}
            </>
          ) : error ? (
            <Text style={s.error}>{error}</Text>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
