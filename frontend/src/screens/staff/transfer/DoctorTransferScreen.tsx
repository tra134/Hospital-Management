import React, { useEffect, useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { RouteProp, useRoute } from '@react-navigation/native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { bookingApi } from '../../../services/api';
import { transferApi } from '../../../services/staffApi';
import { errorText, unwrap as unwrapStaff } from '../../../utils/staff';
import type { Department, RootStackParamList } from '../../../types';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';
import { TransferHistory } from './TransferHistory';

/** A doctor asks to move an inpatient to another department. */
export const DoctorTransferScreen: React.FC = () => {
  const { hospitalAdmissionId, patientName } = useRoute<RouteProp<RootStackParamList, 'DoctorTransfer'>>().params;
  const [departments, setDepartments] = useState<Department[]>([]);
  const [toDepartmentId, setToDepartmentId] = useState<number | null>(null);
  const [reason, setReason] = useState('');
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [refresh, setRefresh] = useState(0);

  useEffect(() => {
    (async () => {
      try {
        const list = await unwrapStaff(bookingApi.departments());
        setDepartments(list.filter((d) => !d.deleted));
      } catch (e) {
        setError(errorText(e));
      }
    })();
  }, []);

  const submit = async () => {
    setNotice('');
    if (toDepartmentId === null) return setError('Vui lòng chọn khoa đích');
    if (!reason.trim()) return setError('Vui lòng nhập lý do chuyển khoa');
    setError('');
    setSaving(true);
    try {
      await unwrapStaff(transferApi.request(hospitalAdmissionId, toDepartmentId, reason.trim()));
      setNotice('Đã gửi yêu cầu chuyển khoa. Khoa đích sẽ trả lời sau.');
      setReason('');
      setRefresh((n) => n + 1);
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
          <Text style={s.heading}>Chuyển khoa: {patientName}</Text>
          <Card style={s.card}>
            <Text style={s.title}>Khoa đích</Text>
            <View style={s.row}>
              {departments.map((d) => (
                <Chip
                  key={d.departmentId}
                  label={d.departmentName}
                  active={d.departmentId === toDepartmentId}
                  onPress={() => setToDepartmentId(d.departmentId)}
                />
              ))}
            </View>
            <View style={s.gap} />
            <Input label="Lý do chuyển khoa" value={reason} onChangeText={setReason} multiline maxLength={1000} />
            {error ? <Text style={s.error}>{error}</Text> : null}
            {notice ? <Text style={s.success}>{notice}</Text> : null}
            <Button title="Gửi yêu cầu chuyển khoa" onPress={submit} loading={saving} />
          </Card>
          <Text style={s.title}>Lịch sử chuyển khoa</Text>
          <TransferHistory hospitalAdmissionId={hospitalAdmissionId} refreshKey={refresh} />
        </View>
      </ScrollView>
    </View>
  );
};
