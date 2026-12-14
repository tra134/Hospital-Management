import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { RouteProp, useFocusEffect, useNavigation, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { doctorApi } from '../../../services/staffApi';
import { errorText, formatDay, isIsoDate, unwrap } from '../../../utils/staff';
import type { RootNavigation, RootStackParamList } from '../../../types';
import type { DoctorExamRecord, Icd10Item } from '../../../types/staff';
import { staffStyles as s } from '../styles';

const GENDER_LABELS: Record<string, string> = { MALE: 'Nam', FEMALE: 'Nữ', OTHER: 'Khác' };

export const DoctorExamScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { medicalExaminationId } = useRoute<RouteProp<RootStackParamList, 'DoctorExam'>>().params;
  const [record, setRecord] = useState<DoctorExamRecord | null>(null);
  const [symptom, setSymptom] = useState('');
  const [diagnosis, setDiagnosis] = useState('');
  const [icd10Code, setIcd10Code] = useState('');
  const [icd10Options, setIcd10Options] = useState<Icd10Item[]>([]);
  const [reExamDate, setReExamDate] = useState('');
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [completing, setCompleting] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');

  const show = (data: DoctorExamRecord) => {
    setRecord(data);
    setSymptom(data.symptom ?? '');
    setDiagnosis(data.diagnosis ?? '');
    setIcd10Code(data.icd10Code ?? '');
    setReExamDate(data.dateOfReExamination ?? '');
  };

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        try {
          const data = await unwrap(doctorApi.record(medicalExaminationId));
          if (active) show(data);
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

  const searchIcd10 = async (text: string) => {
    setIcd10Code(text);
    if (text.trim().length < 2) {
      setIcd10Options([]);
      return;
    }
    try {
      setIcd10Options(await unwrap(doctorApi.icd10(text.trim(), 5)));
    } catch {
      setIcd10Options([]);
    }
  };

  const validate = () => {
    if (!symptom.trim()) return 'Vui lòng nhập triệu chứng';
    if (!diagnosis.trim()) return 'Vui lòng nhập chẩn đoán';
    if (reExamDate && !isIsoDate(reExamDate)) return 'Ngày tái khám có dạng yyyy-mm-dd';
    return '';
  };

  const save = async (): Promise<boolean> => {
    const message = validate();
    setError(message);
    setNotice('');
    if (message) return false;
    setSaving(true);
    try {
      show(
        await unwrap(
          doctorApi.updateRecord(medicalExaminationId, {
            symptom: symptom.trim(),
            diagnosis: diagnosis.trim(),
            dateOfReExamination: reExamDate || undefined,
            icd10Code: icd10Code.trim() || undefined,
          }),
        ),
      );
      setNotice('Đã lưu hồ sơ khám');
      return true;
    } catch (e) {
      setError(errorText(e));
      return false;
    } finally {
      setSaving(false);
    }
  };

  const complete = async () => {
    if (!(await save())) return;
    setCompleting(true);
    try {
      await unwrap(doctorApi.complete(medicalExaminationId));
      navigation.goBack();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setCompleting(false);
    }
  };

  if (loading) {
    return (
      <View style={[s.container, s.scroll]}>
        <ActivityIndicator color={colors.primary} />
      </View>
    );
  }

  const patient = record?.patient;
  // A finished visit is locked on the backend; the screen only shows it.
  const done = record?.state === 'DONE';
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          {patient ? (
            <Card style={s.card}>
              <Text style={s.title}>{patient.fullName}</Text>
              <Text style={s.secondary}>
                {GENDER_LABELS[patient.gender ?? ''] ?? ''} · {formatDay(patient.dateOfBirth)} · Mã BN:{' '}
                {patient.patientCode ?? '-'}
              </Text>
              {patient.phoneNumber ? <Text style={s.secondary}>SĐT: {patient.phoneNumber}</Text> : null}
              {record && record.history.length > 0 ? (
                <>
                  <Text style={[s.strong, { marginTop: 8 }]}>Lần khám trước cùng khoa</Text>
                  {record.history.map((h) => (
                    <TouchableOpacity
                      key={h.medicalRecordId}
                      onPress={() => navigation.navigate('DoctorHistory', { medicalExaminationId, historyId: h.medicalRecordId })}
                    >
                      <Text style={s.secondary}>
                        {formatDay(h.date)} · {h.departmentName ?? ''} (xem)
                      </Text>
                    </TouchableOpacity>
                  ))}
                </>
              ) : null}
            </Card>
          ) : null}

          {record ? (
            <Card style={s.card}>
              {done ? <Text style={s.strong}>Đã hoàn tất</Text> : null}
              <Input label="Triệu chứng" editable={!done} value={symptom} onChangeText={setSymptom} multiline maxLength={2000} />
              <Input label="Chẩn đoán" editable={!done} value={diagnosis} onChangeText={setDiagnosis} multiline maxLength={2000} />
              <Input
                label="Mã ICD-10 (không bắt buộc)"
                editable={!done}
                placeholder="Nhập mã hoặc tên bệnh để tìm"
                value={icd10Code}
                onChangeText={searchIcd10}
                autoCapitalize="characters"
                maxLength={10}
              />
              {icd10Options.map((option) => (
                <TouchableOpacity
                  key={option.code}
                  style={s.listRow}
                  onPress={() => {
                    setIcd10Code(option.code);
                    setIcd10Options([]);
                  }}
                >
                  <Text style={s.text}>
                    {option.code} - {option.name}
                  </Text>
                </TouchableOpacity>
              ))}
              {record.icd10Name && !icd10Options.length ? (
                <Text style={s.secondary}>
                  {record.icd10Code}: {record.icd10Name}
                </Text>
              ) : null}
              <Input
                label="Ngày tái khám (yyyy-mm-dd, không bắt buộc)"
                editable={!done}
                placeholder="2026-12-31"
                value={reExamDate}
                onChangeText={setReExamDate}
                maxLength={10}
              />
              {error ? <Text style={s.error}>{error}</Text> : null}
              {notice ? <Text style={s.success}>{notice}</Text> : null}
              <View style={s.row}>
                <Button title="Lưu" onPress={save} loading={saving} disabled={done} />
                <Button
                  title="Kê đơn thuốc"
                  variant="outline"
                  disabled={done}
                  onPress={() =>
                    navigation.navigate('DoctorPrescription', {
                      medicalExaminationId,
                      patientName: patient?.fullName ?? '',
                    })
                  }
                />
                <Button
                  title="Xét nghiệm"
                  variant="outline"
                  disabled={done}
                  onPress={() => navigation.navigate('DoctorTests', { medicalExaminationId })}
                />
                <Button
                  title="Nhập viện"
                  variant="outline"
                  disabled={done}
                  onPress={() => navigation.navigate('DoctorAdmission', { medicalExaminationId })}
                />
                <Button title="Hoàn tất khám" variant="secondary" onPress={complete} loading={completing} disabled={done} />
              </View>
            </Card>
          ) : error ? (
            <Text style={s.error}>{error}</Text>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
