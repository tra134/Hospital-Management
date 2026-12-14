import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { pharmacistApi } from '../../../services/staffApi';
import { errorText, formatDay, formatMoney, unwrap } from '../../../utils/staff';
import type { Paginated, RootNavigation } from '../../../types';
import type { PharmacistPrescription } from '../../../types/staff';
import { staffStyles as s } from '../styles';

const LIMIT = 10;

export const PharmacistPrescriptionsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [page, setPage] = useState(1);
  const [data, setData] = useState<Paginated<PharmacistPrescription> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setLoading(true);
        try {
          const result = await unwrap(pharmacistApi.pending(page, LIMIT));
          if (!active) return;
          setData(result);
          setError('');
        } catch (e) {
          if (active) setError(errorText(e));
        } finally {
          if (active) setLoading(false);
        }
      })();
      return () => {
        active = false;
      };
    }, [page]),
  );

  const items = data?.items ?? [];
  const totalPages = data?.totalPages ?? 1;
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Đơn thuốc chờ cấp ({data?.totalItems ?? 0})</Text>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          {!loading && !error && items.length === 0 ? <Text style={s.text}>Không có đơn chờ cấp</Text> : null}
          {items.map((p) => (
            <TouchableOpacity
              key={p.prescriptionId}
              activeOpacity={0.75}
              onPress={() => navigation.navigate('PharmacistPrescriptionDetail', { prescriptionId: p.prescriptionId })}
            >
              <Card style={s.card}>
                <View style={s.spread}>
                  <Text style={s.title}>{p.patientName ?? '-'}</Text>
                  <Text style={s.strong}>#RX{p.prescriptionCode}</Text>
                </View>
                <Text style={s.secondary}>
                  {formatDay(p.createdAt)} · {p.departmentName ?? ''} · BS. {p.doctorName ?? '-'}
                </Text>
                <Text style={s.secondary}>
                  {p.items.length} loại thuốc · {formatMoney(p.totalCost)}
                </Text>
              </Card>
            </TouchableOpacity>
          ))}
          {totalPages > 1 ? (
            <View style={s.spread}>
              <Button title="Trước" size="sm" variant="outline" disabled={page <= 1} onPress={() => setPage(page - 1)} />
              <Text style={s.secondary}>
                Trang {page}/{totalPages}
              </Text>
              <Button title="Sau" size="sm" variant="outline" disabled={page >= totalPages} onPress={() => setPage(page + 1)} />
            </View>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
