import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Input } from '../../../components/common/Input';
import { pharmacistApi } from '../../../services/staffApi';
import { errorText, formatMoney, unwrap } from '../../../utils/staff';
import type { Medicine, MedicineUnit } from '../../../types/staff';
import { staffStyles as s } from '../styles';

const UNIT_LABELS: Record<MedicineUnit, string> = {
  TUBE: 'Tuýp',
  BOTTLE: 'Chai',
  BOX: 'Hộp',
  BAG: 'Túi',
  PIECE: 'Viên',
  CAPSULE: 'Viên nang',
};

export const PharmacistMedicinesScreen: React.FC = () => {
  const [query, setQuery] = useState('');
  const [medicines, setMedicines] = useState<Medicine[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const search = useCallback(async (text: string) => {
    setLoading(true);
    try {
      setMedicines(await unwrap(pharmacistApi.medicines(text.trim())));
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      search('');
    }, [search]),
  );

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Tra cứu thuốc</Text>
          <Input
            placeholder="Tên thuốc"
            leftIcon="search-outline"
            value={query}
            onChangeText={setQuery}
            onSubmitEditing={() => search(query)}
            returnKeyType="search"
          />
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          {!loading && !error && medicines.length === 0 ? <Text style={s.text}>Không tìm thấy thuốc</Text> : null}
          <Card style={s.card}>
            {medicines.map((m) => (
              <View key={m.medicineId} style={[s.listRow, s.spread]}>
                <View style={s.flex}>
                  <Text style={s.text}>{m.medicineName}</Text>
                  <Text style={s.secondary}>
                    {m.unit ? UNIT_LABELS[m.unit] : '-'} · {formatMoney(m.price)}
                  </Text>
                </View>
                <Text style={m.quantity > 0 ? s.strong : s.error}>Tồn: {m.quantity}</Text>
              </View>
            ))}
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};
