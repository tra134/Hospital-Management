import React, { useEffect, useState } from 'react';
import { ActivityIndicator, Platform, ScrollView, Text, View } from 'react-native';
import { RouteProp, useNavigation, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { labApi } from '../../../services/staffApi';
import { errorText, formatDay, unwrap } from '../../../utils/staff';
import type { RootNavigation, RootStackParamList } from '../../../types';
import type { LabTestRecord } from '../../../types/staff';
import { staffStyles as s } from '../styles';

const GENDER_LABELS: Record<string, string> = { MALE: 'Nam', FEMALE: 'Nữ', OTHER: 'Khác' };

export const LabCompleteScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { medicalTestId } = useRoute<RouteProp<RootStackParamList, 'LabComplete'>>().params;
  const [record, setRecord] = useState<LabTestRecord | null>(null);
  const [result, setResult] = useState('');
  const [file, setFile] = useState<File | null>(null);
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    (async () => {
      try {
        setRecord(await unwrap(labApi.record(medicalTestId)));
      } catch (e) {
        setError(errorText(e));
      } finally {
        setLoading(false);
      }
    })();
  }, [medicalTestId]);

  const submit = async () => {
    if (!result.trim()) {
      setError('Vui lòng nhập kết quả xét nghiệm');
      return;
    }
    setSaving(true);
    try {
      await unwrap(labApi.complete(medicalTestId, result.trim(), file ? { name: file.name, file } : undefined));
      navigation.goBack();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <View style={[s.container, s.scroll]}>
        <ActivityIndicator color={colors.primary} />
      </View>
    );
  }

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          {record ? (
            <Card style={s.card}>
              <Text style={s.title}>
                #{record.queueNumber} · {record.patientName}
              </Text>
              <Text style={s.secondary}>
                {GENDER_LABELS[record.patientGender ?? ''] ?? ''} · {formatDay(record.patientDateOfBirth)} · Mã BN:{' '}
                {record.patientCode ?? '-'}
              </Text>
              <Text style={s.text}>Xét nghiệm: {record.serviceName ?? ''}</Text>
              {record.note ? <Text style={s.secondary}>Ghi chú: {record.note}</Text> : null}
            </Card>
          ) : null}
          {record && record.state !== 'PROCESSING' ? (
            <Text style={s.error}>Chỉ hoàn tất được xét nghiệm đang xử lý do chính bạn đã nhận mẫu.</Text>
          ) : null}
          <Card style={s.card}>
            <Input label="Kết quả" value={result} onChangeText={setResult} multiline maxLength={4000} />
            {Platform.OS === 'web' ? (
              <View style={s.mb}>
                <Text style={s.secondary}>Tệp kết quả (không bắt buộc)</Text>
                {React.createElement('input', {
                  type: 'file',
                  onChange: (event: { target: { files?: FileList | null } }) => setFile(event.target.files?.[0] ?? null),
                })}
              </View>
            ) : (
              <Text style={s.secondary}>Tải tệp kết quả hiện chỉ hỗ trợ trên trình duyệt web.</Text>
            )}
            {error ? <Text style={s.error}>{error}</Text> : null}
            <Button title="Hoàn tất xét nghiệm" onPress={submit} loading={saving} />
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};
