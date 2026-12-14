import React, { useCallback, useEffect, useState } from 'react';
import { Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { errorText, formatMoney, unwrap } from '../../../utils/staff';
import type { DoctorTest, TestService } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

/** Medical tests of one day: order, delete and read the results. */
export const TestsTab: React.FC<{ hospitalizationId: string; date: string; locked: boolean }> = ({
  hospitalizationId,
  date,
  locked,
}) => {
  const [tests, setTests] = useState<DoctorTest[]>([]);
  const [services, setServices] = useState<TestService[]>([]);
  const [serviceId, setServiceId] = useState<number | null>(null);
  const [note, setNote] = useState('');
  const [error, setError] = useState('');
  const [adding, setAdding] = useState(false);

  const load = useCallback(async () => {
    try {
      setTests((await unwrap(inpatientApi.tests(hospitalizationId, date))) ?? []);
      setError('');
    } catch (e) {
      setTests([]);
      setError(errorText(e));
    }
  }, [hospitalizationId, date]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    unwrap(inpatientApi.testServices()).then(setServices, () => setServices([]));
  }, []);

  const order = async () => {
    if (serviceId === null) return setError('Vui lòng chọn loại xét nghiệm');
    setAdding(true);
    try {
      await unwrap(inpatientApi.createTest(hospitalizationId, serviceId, note.trim() || undefined));
      setServiceId(null);
      setNote('');
      await load();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setAdding(false);
    }
  };

  const remove = async (test: DoctorTest) => {
    try {
      await unwrap(inpatientApi.deleteTest(hospitalizationId, test.medicalTestId));
      await load();
    } catch (e) {
      setError(errorText(e));
    }
  };

  return (
    <>
      <Card style={s.card}>
        {tests.length === 0 ? <Text style={s.text}>Chưa có xét nghiệm trong ngày</Text> : null}
        {tests.map((test) => (
          <View key={test.medicalTestId} style={[s.listRow, s.spread]}>
            <View style={s.flex}>
              <Text style={s.text}>{test.serviceName}</Text>
              <Text style={s.secondary}>
                {test.roomName ?? ''} {test.price != null ? `· ${formatMoney(test.price)}` : ''}
              </Text>
              {test.note ? <Text style={s.secondary}>Ghi chú: {test.note}</Text> : null}
              <Text style={s.secondary}>Kết quả: {test.testResult ?? 'Chưa có'}</Text>
            </View>
            {!locked ? <Button title="Xóa" size="sm" variant="ghost" onPress={() => remove(test)} /> : null}
          </View>
        ))}
      </Card>
      {!locked ? (
        <Card style={s.card}>
          <Text style={s.title}>Chỉ định xét nghiệm</Text>
          <View style={[s.row, s.mb]}>
            {services.map((service) => (
              <Chip
                key={service.serviceId}
                label={service.serviceName}
                active={service.serviceId === serviceId}
                onPress={() => setServiceId(service.serviceId)}
              />
            ))}
          </View>
          <Input label="Ghi chú (không bắt buộc)" value={note} onChangeText={setNote} maxLength={500} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          <Button title="Chỉ định" onPress={order} loading={adding} />
        </Card>
      ) : error ? (
        <Text style={s.error}>{error}</Text>
      ) : null}
    </>
  );
};
