import React, { useEffect, useState } from 'react';
import { Text } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { errorText, unwrap, validateDailyDetail } from '../../../utils/staff';
import type { DailyDetail } from '../../../types/staff';
import { staffStyles as s } from '../styles';

/** Daily monitoring: vital signs and progress for one day. */
export const DailyTab: React.FC<{ hospitalizationId: string; date: string; locked: boolean }> = ({
  hospitalizationId,
  date,
  locked,
}) => {
  const [symptom, setSymptom] = useState('');
  const [progress, setProgress] = useState('');
  const [diagnosis, setDiagnosis] = useState('');
  const [temperature, setTemperature] = useState('');
  const [bloodPressure, setBloodPressure] = useState('');
  const [heartRate, setHeartRate] = useState('');
  const [doctorName, setDoctorName] = useState('');
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [saving, setSaving] = useState(false);

  const show = (d: DailyDetail | null) => {
    setSymptom(d?.symptom ?? '');
    setProgress(d?.diseaseProgression ?? '');
    setDiagnosis(d?.diagnosis ?? '');
    setTemperature(d?.temperature ?? '');
    setBloodPressure(d?.bloodPressure ?? '');
    setHeartRate(d?.heartRate ?? '');
    setDoctorName(d?.doctorName ?? '');
  };

  useEffect(() => {
    let active = true;
    setNotice('');
    (async () => {
      try {
        const d = await unwrap(inpatientApi.daily(hospitalizationId, date));
        if (active) {
          show(d);
          setError('');
        }
      } catch (e) {
        if (active) {
          show(null);
          setError(errorText(e));
        }
      }
    })();
    return () => {
      active = false;
    };
  }, [hospitalizationId, date]);

  const save = async () => {
    const message = validateDailyDetail({ date, temperature, bloodPressure, heartRate });
    setError(message);
    setNotice('');
    if (message) return;
    setSaving(true);
    try {
      show(
        await unwrap(
          inpatientApi.saveDaily(hospitalizationId, {
            date,
            symptom,
            diseaseProgression: progress,
            diagnosis,
            temperature,
            bloodPressure,
            heartRate,
          }),
        ),
      );
      setNotice('Đã lưu theo dõi trong ngày');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setSaving(false);
    }
  };

  return (
    <Card style={s.card}>
      {doctorName ? <Text style={s.secondary}>Bác sĩ điều trị: {doctorName}</Text> : null}
      <Input label="Nhiệt độ (°C)" placeholder="36.5" value={temperature} onChangeText={setTemperature} keyboardType="decimal-pad" editable={!locked} />
      <Input label="Huyết áp" placeholder="120/80" value={bloodPressure} onChangeText={setBloodPressure} editable={!locked} />
      <Input label="Nhịp tim" placeholder="80" value={heartRate} onChangeText={setHeartRate} keyboardType="number-pad" editable={!locked} />
      <Input label="Triệu chứng" value={symptom} onChangeText={setSymptom} multiline maxLength={2000} editable={!locked} />
      <Input label="Diễn tiến bệnh" value={progress} onChangeText={setProgress} multiline maxLength={2000} editable={!locked} />
      <Input label="Chẩn đoán" value={diagnosis} onChangeText={setDiagnosis} multiline maxLength={2000} editable={!locked} />
      {error ? <Text style={s.error}>{error}</Text> : null}
      {notice ? <Text style={s.success}>{notice}</Text> : null}
      {!locked ? <Button title="Lưu theo dõi" onPress={save} loading={saving} /> : null}
    </Card>
  );
};
