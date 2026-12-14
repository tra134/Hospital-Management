import React, { useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { RouteProp, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { doctorApi } from '../../../services/staffApi';
import { errorText, formatDay, unwrap } from '../../../utils/staff';
import type { RootStackParamList } from '../../../types';
import type { HistoryRecord } from '../../../types/staff';
import { staffStyles as s } from '../styles';

/** A previous examination of the same patient, read only. */
export const DoctorHistoryScreen: React.FC = () => {
  const { medicalExaminationId, historyId } = useRoute<RouteProp<RootStackParamList, 'DoctorHistory'>>().params;
  const [record, setRecord] = useState<HistoryRecord | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    (async () => {
      try {
        setRecord(await unwrap(doctorApi.history(medicalExaminationId, historyId)));
      } catch (e) {
        setError(errorText(e));
      } finally {
        setLoading(false);
      }
    })();
  }, [medicalExaminationId, historyId]);

  if (loading) {
    return (
      <View style={[s.container, s.scroll]}>
        <ActivityIndicator color={colors.primary} />
      </View>
    );
  }

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Lịch sử khám</Text>
          {error ? <Text style={s.error}>{error}</Text> : null}
          {record ? (
            <>
              <Card style={s.card}>
                <Text style={s.title}>
                  {formatDay(record.date)} · BS. {record.doctorName ?? '-'}
                </Text>
                <Text style={s.text}>Triệu chứng: {record.symptom ?? '-'}</Text>
                <Text style={s.text}>Chẩn đoán: {record.diagnosis ?? '-'}</Text>
                {record.reExaminationDate ? (
                  <Text style={s.secondary}>Ngày tái khám: {formatDay(record.reExaminationDate)}</Text>
                ) : null}
              </Card>
              <Card style={s.card}>
                <Text style={s.title}>Xét nghiệm</Text>
                {record.medicalTests.length === 0 ? <Text style={s.secondary}>Không có</Text> : null}
                {record.medicalTests.map((test) => (
                  <View key={test.medicalTestId} style={s.listRow}>
                    <Text style={s.text}>{test.serviceName}</Text>
                    <Text style={s.secondary}>Kết quả: {test.testResult ?? 'Chưa có'}</Text>
                  </View>
                ))}
              </Card>
              <Card style={s.card}>
                <Text style={s.title}>Đơn thuốc</Text>
                {!record.prescriptionItems || record.prescriptionItems.length === 0 ? (
                  <Text style={s.secondary}>Không có</Text>
                ) : null}
                {(record.prescriptionItems ?? []).map((item) => (
                  <View key={item.prescriptionItemId} style={s.listRow}>
                    <Text style={s.text}>
                      {item.medicineName} × {item.quantity}
                    </Text>
                    {item.dosageInstruction ? <Text style={s.secondary}>{item.dosageInstruction}</Text> : null}
                  </View>
                ))}
              </Card>
            </>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
