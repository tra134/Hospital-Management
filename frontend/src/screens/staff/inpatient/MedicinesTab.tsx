import React, { useCallback, useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { errorText, unwrap } from '../../../utils/staff';
import type { Medicine, TreatmentMedicine } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';
import { MedicinePicker } from './MedicinePicker';

const TIMES = [
  { key: 'morning', label: 'Sáng' },
  { key: 'afternoon', label: 'Chiều' },
  { key: 'evening', label: 'Tối' },
  { key: 'night', label: 'Đêm' },
] as const;
const NONE = { morning: false, afternoon: false, evening: false, night: false };

const timesText = (m: TreatmentMedicine) => TIMES.filter((t) => m[t.key]).map((t) => t.label).join(', ');

/** Treatment medicines given on one day. */
export const MedicinesTab: React.FC<{ hospitalizationId: string; date: string; locked: boolean }> = ({
  hospitalizationId,
  date,
  locked,
}) => {
  const [items, setItems] = useState<TreatmentMedicine[]>([]);
  const [medicine, setMedicine] = useState<Medicine | null>(null);
  const [perTime, setPerTime] = useState('1');
  const [times, setTimes] = useState(NONE);
  const [note, setNote] = useState('');
  const [error, setError] = useState('');
  const [adding, setAdding] = useState(false);

  const load = useCallback(async () => {
    try {
      setItems((await unwrap(inpatientApi.medicines(hospitalizationId, date))) ?? []);
      setError('');
    } catch (e) {
      setItems([]);
      setError(errorText(e));
    }
  }, [hospitalizationId, date]);

  useEffect(() => {
    load();
  }, [load]);

  const add = async () => {
    const dose = Number(perTime.replace(',', '.'));
    if (!medicine) return setError('Vui lòng chọn thuốc');
    if (!(dose > 0) || dose >= 1000) return setError('Liều mỗi lần phải lớn hơn 0');
    if (!Object.values(times).some(Boolean)) return setError('Chọn ít nhất một buổi dùng');
    setAdding(true);
    try {
      await unwrap(
        inpatientApi.addMedicine(hospitalizationId, {
          medicineId: medicine.medicineId,
          quantityPerTime: dose,
          ...times,
          note: note.trim() || undefined,
          date,
        }),
      );
      setMedicine(null);
      setTimes(NONE);
      setNote('');
      await load();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setAdding(false);
    }
  };

  const remove = async (item: TreatmentMedicine, fromTomorrow: boolean) => {
    try {
      await unwrap(inpatientApi.removeMedicine(hospitalizationId, item.treatmentMedicineId, fromTomorrow));
      await load();
    } catch (e) {
      setError(errorText(e));
    }
  };

  return (
    <>
      <Card style={s.card}>
        {items.length === 0 ? <Text style={s.text}>Chưa có thuốc điều trị trong ngày</Text> : null}
        {items.map((item) => (
          <View key={item.treatmentMedicineId} style={[s.listRow, s.spread]}>
            <View style={s.flex}>
              <Text style={s.text}>
                {item.medicineName} × {item.quantity}
              </Text>
              <Text style={s.secondary}>
                {item.quantityPerTime} mỗi lần · {timesText(item)}
              </Text>
              {item.note ? <Text style={s.secondary}>{item.note}</Text> : null}
            </View>
            {!locked ? (
              <View style={s.row}>
                <Button title="Xóa" size="sm" variant="ghost" onPress={() => remove(item, false)} />
                <Button title="Xóa từ ngày mai" size="sm" variant="ghost" onPress={() => remove(item, true)} />
              </View>
            ) : null}
          </View>
        ))}
      </Card>
      {!locked ? (
        <Card style={s.card}>
          <Text style={s.title}>Thêm thuốc điều trị</Text>
          <MedicinePicker selected={medicine} onSelect={setMedicine} />
          <Input label="Liều mỗi lần" value={perTime} onChangeText={setPerTime} keyboardType="decimal-pad" />
          <View style={[s.row, s.mb]}>
            {TIMES.map((t) => (
              <Chip key={t.key} label={t.label} active={times[t.key]} onPress={() => setTimes({ ...times, [t.key]: !times[t.key] })} />
            ))}
          </View>
          <Input label="Ghi chú (không bắt buộc)" value={note} onChangeText={setNote} maxLength={500} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          <Button title="Thêm thuốc" onPress={add} loading={adding} />
        </Card>
      ) : error ? (
        <Text style={s.error}>{error}</Text>
      ) : null}
    </>
  );
};
