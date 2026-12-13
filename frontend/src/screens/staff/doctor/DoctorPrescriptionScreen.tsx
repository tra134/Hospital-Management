import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { RouteProp, useFocusEffect, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { doctorApi } from '../../../services/staffApi';
import { errorText, formatMoney, unwrap, validateAddMedicine } from '../../../utils/staff';
import type { PrescriptionItem, RootStackParamList } from '../../../types';
import type { AddMedicineForm, Medicine } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

const TIMES = [
  { key: 'morning', label: 'Sáng' },
  { key: 'noon', label: 'Trưa' },
  { key: 'afternoon', label: 'Chiều' },
  { key: 'evening', label: 'Tối' },
] as const;
type TimeKey = (typeof TIMES)[number]['key'];

const EMPTY_TIMES: Record<TimeKey, boolean> = { morning: false, noon: false, afternoon: false, evening: false };

export const DoctorPrescriptionScreen: React.FC = () => {
  const { medicalExaminationId, patientName } =
    useRoute<RouteProp<RootStackParamList, 'DoctorPrescription'>>().params;
  const [items, setItems] = useState<PrescriptionItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [query, setQuery] = useState('');
  const [options, setOptions] = useState<Medicine[]>([]);
  const [medicine, setMedicine] = useState<Medicine | null>(null);
  const [quantity, setQuantity] = useState('');
  const [days, setDays] = useState('');
  const [perTime, setPerTime] = useState('1');
  const [times, setTimes] = useState(EMPTY_TIMES);
  const [note, setNote] = useState('');
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        try {
          const list = await unwrap(doctorApi.prescription(medicalExaminationId));
          if (active) setItems(list ?? []);
        } catch (e) {
          if (active) setError(errorText(e));
        } finally {
          if (active) setLoading(false);
        }
      })();
      return () => {
        active = false;
      };
    }, [medicalExaminationId]),
  );

  const search = async (text: string) => {
    setQuery(text);
    setMedicine(null);
    try {
      setOptions(text.trim() ? await unwrap(doctorApi.medicines(text.trim(), 8)) : []);
    } catch {
      setOptions([]);
    }
  };

  const add = async () => {
    if (!medicine) {
      setError('Vui lòng chọn thuốc');
      return;
    }
    const form: AddMedicineForm = {
      medicineId: medicine.medicineId,
      quantity: Number(quantity),
      days: Number(days),
      quantityPerTime: Number(perTime.replace(',', '.')),
      timesPerDay: Object.values(times).filter(Boolean).length,
      ...times,
      note: note.trim() || undefined,
    };
    const message = validateAddMedicine(form);
    setError(message);
    if (message) return;
    setAdding(true);
    try {
      setItems(await unwrap(doctorApi.addMedicine(medicalExaminationId, form)));
      setMedicine(null);
      setQuery('');
      setQuantity('');
      setDays('');
      setPerTime('1');
      setTimes(EMPTY_TIMES);
      setNote('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setAdding(false);
    }
  };

  const remove = async (item: PrescriptionItem) => {
    try {
      setItems(await unwrap(doctorApi.removeMedicine(medicalExaminationId, item.prescriptionItemId)));
    } catch (e) {
      setError(errorText(e));
    }
  };

  const total = items.reduce((sum, item) => sum + item.total, 0);
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Đơn thuốc · {patientName}</Text>
          <Card style={s.card}>
            {loading ? <ActivityIndicator color={colors.primary} /> : null}
            {!loading && items.length === 0 ? <Text style={s.text}>Chưa có thuốc trong đơn</Text> : null}
            {items.map((item) => (
              <View key={item.prescriptionItemId} style={[s.listRow, s.spread]}>
                <View style={s.flex}>
                  <Text style={s.text}>
                    {item.medicineName} × {item.quantity}
                  </Text>
                  {item.dosageInstruction ? <Text style={s.secondary}>{item.dosageInstruction}</Text> : null}
                  <Text style={s.secondary}>{formatMoney(item.total)}</Text>
                </View>
                <Button title="Xóa" size="sm" variant="ghost" onPress={() => remove(item)} />
              </View>
            ))}
            {items.length > 0 ? <Text style={s.strong}>Tổng: {formatMoney(total)}</Text> : null}
          </Card>

          <Card style={s.card}>
            <Text style={s.title}>Thêm thuốc</Text>
            <Input
              label="Tên thuốc"
              leftIcon="search-outline"
              value={medicine ? medicine.medicineName : query}
              onChangeText={search}
            />
            {!medicine
              ? options.map((option) => (
                  <TouchableOpacity
                    key={option.medicineId}
                    style={s.listRow}
                    onPress={() => {
                      setMedicine(option);
                      setOptions([]);
                    }}
                  >
                    <Text style={s.text}>{option.medicineName}</Text>
                    <Text style={s.secondary}>
                      {formatMoney(option.price)} · Tồn: {option.quantity}
                    </Text>
                  </TouchableOpacity>
                ))
              : null}
            <View style={s.row}>
              <Input label="Số lượng" value={quantity} onChangeText={setQuantity} keyboardType="number-pad" containerStyle={s.flex} />
              <Input label="Số ngày" value={days} onChangeText={setDays} keyboardType="number-pad" containerStyle={s.flex} />
              <Input label="Liều mỗi lần" value={perTime} onChangeText={setPerTime} keyboardType="decimal-pad" containerStyle={s.flex} />
            </View>
            <Text style={s.secondary}>Buổi uống</Text>
            <View style={[s.row, { marginVertical: 8 }]}>
              {TIMES.map((t) => (
                <Chip
                  key={t.key}
                  label={t.label}
                  active={times[t.key]}
                  onPress={() => setTimes({ ...times, [t.key]: !times[t.key] })}
                />
              ))}
            </View>
            <Input label="Ghi chú (không bắt buộc)" value={note} onChangeText={setNote} maxLength={500} />
            {error ? <Text style={s.error}>{error}</Text> : null}
            <Button title="Thêm vào đơn" onPress={add} loading={adding} />
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};
