import React, { useCallback, useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { errorText, isIsoDate, unwrap, validateAddMedicine } from '../../../utils/staff';
import type { DischargeMedicine, Medicine } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';
import { MedicinePicker } from './MedicinePicker';

const TIMES = [
  { key: 'morning', label: 'Sáng' },
  { key: 'noon', label: 'Trưa' },
  { key: 'afternoon', label: 'Chiều' },
  { key: 'evening', label: 'Tối' },
] as const;
const NONE = { morning: false, noon: false, afternoon: false, evening: false };

/** Discharge summary, discharge medicines and the discharge confirmation. */
export const DischargeTab: React.FC<{ hospitalizationId: string; locked: boolean; onConfirmed: () => void }> = ({
  hospitalizationId,
  locked,
  onConfirmed,
}) => {
  const [summary, setSummary] = useState('');
  const [treatments, setTreatments] = useState('');
  const [note, setNote] = useState('');
  const [reExam, setReExam] = useState('');
  const [items, setItems] = useState<DischargeMedicine[]>([]);
  const [medicine, setMedicine] = useState<Medicine | null>(null);
  const [quantity, setQuantity] = useState('');
  const [days, setDays] = useState('');
  const [perTime, setPerTime] = useState('1');
  const [times, setTimes] = useState(NONE);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState('');

  const loadItems = useCallback(async () => {
    try {
      setItems((await unwrap(inpatientApi.dischargeMedicines(hospitalizationId))) ?? []);
    } catch (e) {
      setError(errorText(e));
    }
  }, [hospitalizationId]);

  useEffect(() => {
    (async () => {
      try {
        const d = await unwrap(inpatientApi.discharge(hospitalizationId));
        setSummary(d?.dischargeSummary ?? '');
        setTreatments(d?.treatments ?? '');
        setNote(d?.note ?? '');
        setReExam(d?.reExaminationDate ?? '');
      } catch {
        // No discharge record yet: the form starts empty.
      }
    })();
    loadItems();
  }, [hospitalizationId, loadItems]);

  const run = async (name: string, action: () => Promise<void>) => {
    setBusy(name);
    setError('');
    setNotice('');
    try {
      await action();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy('');
    }
  };

  const save = () =>
    run('save', async () => {
      if (!summary.trim()) throw new Error('Vui lòng nhập tóm tắt ra viện');
      if (reExam && !isIsoDate(reExam)) throw new Error('Ngày tái khám có dạng yyyy-mm-dd');
      await unwrap(
        inpatientApi.saveDischarge(hospitalizationId, {
          dischargeSummary: summary.trim(),
          treatments: treatments.trim() || undefined,
          note: note.trim() || undefined,
          reExaminationDate: reExam || undefined,
        }),
      );
      setNotice('Đã lưu thông tin ra viện');
    });

  const confirm = () =>
    run('confirm', async () => {
      await unwrap(inpatientApi.confirmDischarge(hospitalizationId));
      setNotice('Đã xác nhận ra viện');
      onConfirmed();
    });

  const add = () =>
    run('add', async () => {
      if (!medicine) throw new Error('Vui lòng chọn thuốc');
      const form = {
        medicineId: medicine.medicineId,
        quantity: Number(quantity),
        days: Number(days),
        quantityPerTime: Number(perTime.replace(',', '.')),
        timesPerDay: Object.values(times).filter(Boolean).length,
        ...times,
      };
      const message = validateAddMedicine(form);
      if (message) throw new Error(message);
      await unwrap(inpatientApi.addDischargeMedicine(hospitalizationId, form));
      setMedicine(null);
      setQuantity('');
      setDays('');
      setTimes(NONE);
      await loadItems();
    });

  const remove = (item: DischargeMedicine) =>
    run('remove', async () => {
      await unwrap(inpatientApi.removeDischargeMedicine(hospitalizationId, item.prescriptionItemId));
      await loadItems();
    });

  return (
    <>
      <Card style={s.card}>
        <Text style={s.title}>Thông tin ra viện</Text>
        <Input label="Tóm tắt ra viện" value={summary} onChangeText={setSummary} multiline editable={!locked} />
        <Input label="Hướng điều trị tiếp" value={treatments} onChangeText={setTreatments} multiline editable={!locked} />
        <Input label="Ghi chú" value={note} onChangeText={setNote} multiline editable={!locked} />
        <Input label="Ngày tái khám (yyyy-mm-dd, không bắt buộc)" value={reExam} onChangeText={setReExam} maxLength={10} editable={!locked} />
        {error ? <Text style={s.error}>{error}</Text> : null}
        {notice ? <Text style={s.success}>{notice}</Text> : null}
        {!locked ? (
          <View style={s.row}>
            <Button title="Lưu" onPress={save} loading={busy === 'save'} />
            <Button title="Xác nhận ra viện" variant="secondary" onPress={confirm} loading={busy === 'confirm'} />
          </View>
        ) : null}
      </Card>
      <Card style={s.card}>
        <Text style={s.title}>Thuốc ra viện</Text>
        {items.length === 0 ? <Text style={s.text}>Chưa có thuốc ra viện</Text> : null}
        {items.map((item) => (
          <View key={item.prescriptionItemId} style={[s.listRow, s.spread]}>
            <View style={s.flex}>
              <Text style={s.text}>
                {item.medicineName} × {item.quantity}
              </Text>
              {item.dosageInstruction ? <Text style={s.secondary}>{item.dosageInstruction}</Text> : null}
            </View>
            {!locked ? <Button title="Xóa" size="sm" variant="ghost" onPress={() => remove(item)} /> : null}
          </View>
        ))}
        {!locked ? (
          <>
            <MedicinePicker selected={medicine} onSelect={setMedicine} />
            <View style={s.row}>
              <Input label="Số lượng" value={quantity} onChangeText={setQuantity} keyboardType="number-pad" containerStyle={s.flex} />
              <Input label="Số ngày" value={days} onChangeText={setDays} keyboardType="number-pad" containerStyle={s.flex} />
              <Input label="Liều mỗi lần" value={perTime} onChangeText={setPerTime} keyboardType="decimal-pad" containerStyle={s.flex} />
            </View>
            <View style={[s.row, s.mb]}>
              {TIMES.map((t) => (
                <Chip key={t.key} label={t.label} active={times[t.key]} onPress={() => setTimes({ ...times, [t.key]: !times[t.key] })} />
              ))}
            </View>
            <Button title="Thêm thuốc ra viện" variant="outline" onPress={add} loading={busy === 'add'} />
          </>
        ) : null}
      </Card>
    </>
  );
};
