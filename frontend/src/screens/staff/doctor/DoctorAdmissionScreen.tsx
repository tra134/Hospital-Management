import React, { useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { RouteProp, useNavigation, useRoute } from '@react-navigation/native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { doctorApi } from '../../../services/staffApi';
import { errorText, todayIso, unwrap, validateAdmission } from '../../../utils/staff';
import type { RootNavigation, RootStackParamList } from '../../../types';
import type { AdmissionInfo } from '../../../types/staff';
import { staffStyles as s } from '../styles';

/** Admission slip: sends the patient to inpatient treatment. */
export const DoctorAdmissionScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { medicalExaminationId } = useRoute<RouteProp<RootStackParamList, 'DoctorAdmission'>>().params;
  const [admissionDate, setAdmissionDate] = useState(todayIso());
  const [diagnosis, setDiagnosis] = useState('');
  const [symptom, setSymptom] = useState('');
  const [underlying, setUnderlying] = useState('');
  const [allergy, setAllergy] = useState('');
  const [icd10, setIcd10] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [created, setCreated] = useState<AdmissionInfo | null>(null);

  const submit = async () => {
    const message = validateAdmission({ admissionDate, diagnosis, symptom }, todayIso());
    setError(message);
    if (message) return;
    setSaving(true);
    try {
      setCreated(
        await unwrap(
          doctorApi.admit(medicalExaminationId, {
            admissionDate,
            diagnosis: diagnosis.trim(),
            symptom: symptom.trim(),
            underlyingDisease: underlying.trim() || undefined,
            historyOfAllergy: allergy.trim() || undefined,
            icd10Code: icd10.trim() || undefined,
          }),
        ),
      );
    } catch (e) {
      setError(errorText(e));
    } finally {
      setSaving(false);
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Phiếu nhập viện</Text>
          {created ? (
            <Card style={s.card}>
              <Text style={s.title}>Đã lập phiếu nhập viện</Text>
              <Text style={s.text}>Mã nhập viện: {created.hospitalAdmissionCode}</Text>
              <Text style={s.secondary}>Bệnh nhân thanh toán tạm ứng, sau đó điều dưỡng nội trú xếp giường.</Text>
              <View style={s.gap} />
              <Button title="Quay lại" onPress={() => navigation.goBack()} />
            </Card>
          ) : (
            <Card style={s.card}>
              <Input label="Ngày nhập viện (yyyy-mm-dd)" value={admissionDate} onChangeText={setAdmissionDate} maxLength={10} />
              <Input label="Chẩn đoán" value={diagnosis} onChangeText={setDiagnosis} multiline maxLength={2000} />
              <Input label="Triệu chứng" value={symptom} onChangeText={setSymptom} multiline maxLength={2000} />
              <Input label="Bệnh nền (không bắt buộc)" value={underlying} onChangeText={setUnderlying} multiline maxLength={2000} />
              <Input label="Tiền sử dị ứng (không bắt buộc)" value={allergy} onChangeText={setAllergy} multiline maxLength={2000} />
              <Input label="Mã ICD-10 (không bắt buộc)" value={icd10} onChangeText={setIcd10} autoCapitalize="characters" maxLength={10} />
              {error ? <Text style={s.error}>{error}</Text> : null}
              <Button title="Lập phiếu nhập viện" onPress={submit} loading={saving} />
            </Card>
          )}
        </View>
      </ScrollView>
    </View>
  );
};
