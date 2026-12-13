import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { RouteProp, useFocusEffect, useNavigation, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { doctorApi } from '../../../services/staffApi';
import { errorText, unwrap } from '../../../utils/staff';
import type { RootNavigation, RootStackParamList } from '../../../types';
import type { ExamRecordItem } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

type Tab = 'WAITING' | 'PROCESSING';

export const DoctorPatientsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { doctorScheduleId, title } = useRoute<RouteProp<RootStackParamList, 'DoctorPatients'>>().params;
  const [tab, setTab] = useState<Tab>('WAITING');
  const [name, setName] = useState('');
  const [records, setRecords] = useState<ExamRecordItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState<string | null>(null);
  const [error, setError] = useState('');

  const load = useCallback(async (state: Tab, patientName: string) => {
    setLoading(true);
    try {
      const page = await unwrap(doctorApi.records(doctorScheduleId, state, patientName.trim()));
      setRecords(page.items ?? []);
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, [doctorScheduleId]);

  useFocusEffect(
    useCallback(() => {
      // Reload on focus or tab change only; the search box reloads on submit.
      load(tab, name);
    }, [load, tab]),
  );

  const accept = async (record: ExamRecordItem) => {
    setBusyId(record.medicalExaminationRecordId);
    try {
      await unwrap(doctorApi.accept(record.medicalExaminationRecordId, doctorScheduleId));
      navigation.navigate('DoctorExam', { medicalExaminationId: record.medicalExaminationRecordId });
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>{title}</Text>
          <View style={s.row}>
            <Chip label="Chờ khám" active={tab === 'WAITING'} onPress={() => setTab('WAITING')} />
            <Chip label="Đang khám" active={tab === 'PROCESSING'} onPress={() => setTab('PROCESSING')} />
          </View>
          <View style={s.gap} />
          <Input
            placeholder="Tìm theo tên bệnh nhân"
            leftIcon="search-outline"
            value={name}
            onChangeText={setName}
            onSubmitEditing={() => load(tab, name)}
            returnKeyType="search"
          />
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          {!loading && records.length === 0 ? <Text style={s.text}>Không có bệnh nhân</Text> : null}
          {records.map((record) => (
            <Card key={record.medicalExaminationRecordId} style={s.card}>
              <View style={s.spread}>
                <View style={s.flex}>
                  <Text style={s.title}>{record.patientName}</Text>
                  <Text style={s.secondary}>Mã bệnh nhân: {record.patientCode ?? '-'}</Text>
                  {record.symptom ? <Text style={s.secondary}>Triệu chứng: {record.symptom}</Text> : null}
                </View>
                {record.state === 'WAITING' ? (
                  <Button
                    title="Nhận khám"
                    size="sm"
                    loading={busyId === record.medicalExaminationRecordId}
                    onPress={() => accept(record)}
                  />
                ) : (
                  <Button
                    title="Khám"
                    size="sm"
                    variant="outline"
                    onPress={() =>
                      navigation.navigate('DoctorExam', { medicalExaminationId: record.medicalExaminationRecordId })
                    }
                  />
                )}
              </View>
            </Card>
          ))}
        </View>
      </ScrollView>
    </View>
  );
};
