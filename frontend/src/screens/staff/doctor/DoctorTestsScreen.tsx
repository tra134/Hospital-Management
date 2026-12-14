import React, { useCallback, useState } from 'react';
import { ActivityIndicator, Linking, ScrollView, Text, View } from 'react-native';
import { RouteProp, useFocusEffect, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { doctorApi } from '../../../services/staffApi';
import { errorText, formatMoney, unwrap } from '../../../utils/staff';
import type { RootStackParamList } from '../../../types';
import type { DoctorTest, TestService } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

/** Order and delete medical tests of an examination, and read the results. */
export const DoctorTestsScreen: React.FC = () => {
  const { medicalExaminationId } = useRoute<RouteProp<RootStackParamList, 'DoctorTests'>>().params;
  const [tests, setTests] = useState<DoctorTest[]>([]);
  const [services, setServices] = useState<TestService[]>([]);
  const [serviceId, setServiceId] = useState<number | null>(null);
  const [note, setNote] = useState('');
  const [loading, setLoading] = useState(true);
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        try {
          const [list, all] = await Promise.all([
            unwrap(doctorApi.tests(medicalExaminationId)),
            unwrap(doctorApi.testServices()),
          ]);
          if (active) {
            setTests(list ?? []);
            setServices(all ?? []);
          }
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

  const order = async () => {
    if (serviceId === null) return setError('Vui lòng chọn loại xét nghiệm');
    setAdding(true);
    try {
      setTests((await unwrap(doctorApi.createTest(medicalExaminationId, serviceId, note.trim() || undefined))) ?? []);
      setServiceId(null);
      setNote('');
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setAdding(false);
    }
  };

  const remove = async (test: DoctorTest) => {
    try {
      setTests((await unwrap(doctorApi.deleteTest(medicalExaminationId, test.medicalTestId))) ?? []);
      setError('');
    } catch (e) {
      setError(errorText(e));
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Xét nghiệm</Text>
          <Card style={s.card}>
            {loading ? <ActivityIndicator color={colors.primary} /> : null}
            {!loading && tests.length === 0 ? <Text style={s.text}>Chưa chỉ định xét nghiệm nào</Text> : null}
            {tests.map((test) => (
              <View key={test.medicalTestId} style={[s.listRow, s.spread]}>
                <View style={s.flex}>
                  <Text style={s.text}>{test.serviceName}</Text>
                  <Text style={s.secondary}>
                    {test.roomName ?? ''} {test.price != null ? `· ${formatMoney(test.price)}` : ''} · Số {test.queueNumber}
                  </Text>
                  {test.note ? <Text style={s.secondary}>Ghi chú: {test.note}</Text> : null}
                  <Text style={s.secondary}>Kết quả: {test.testResult ?? 'Chưa có'}</Text>
                  {test.resultUrl ? (
                    <Text style={s.strong} onPress={() => Linking.openURL(test.resultUrl as string)}>
                      Xem tệp kết quả
                    </Text>
                  ) : null}
                </View>
                <Button title="Xóa" size="sm" variant="ghost" onPress={() => remove(test)} />
              </View>
            ))}
          </Card>
          <Card style={s.card}>
            <Text style={s.title}>Chỉ định xét nghiệm</Text>
            <View style={[s.row, s.mb]}>
              {services.map((service) => (
                <Chip
                  key={service.serviceId}
                  label={`${service.serviceName} · ${formatMoney(service.price)}`}
                  active={service.serviceId === serviceId}
                  onPress={() => setServiceId(service.serviceId)}
                />
              ))}
            </View>
            <Input label="Ghi chú (không bắt buộc)" value={note} onChangeText={setNote} maxLength={500} />
            {error ? <Text style={s.error}>{error}</Text> : null}
            <Button title="Chỉ định" onPress={order} loading={adding} />
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};
