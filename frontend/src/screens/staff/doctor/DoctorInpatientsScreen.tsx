import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { doctorAdmissionApi } from '../../../services/staffApi';
import { errorText, unwrap } from '../../../utils/staff';
import type { DoctorHospitalAdmission } from '../../../types/staff';
import { staffStyles as s } from '../styles';

const LIMIT = 10;

/** Inpatients being treated by the doctor (the whole department for a head doctor), to ask a transfer. */
export const DoctorInpatientsScreen: React.FC = () => {
  const navigation = useNavigation<any>();
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [items, setItems] = useState<DoctorHospitalAdmission[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await unwrap(doctorAdmissionApi.list(page, LIMIT));
      setItems(data.items);
      setTotalPages(Math.max(data.totalPages, 1));
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, [page]);

  useFocusEffect(useCallback(() => setRefresh((n) => n + 1), []));
  useEffect(() => {
    load();
  }, [load, refresh]);

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Bệnh nhân nội trú</Text>
          {error ? <Text style={s.error}>{error}</Text> : null}
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {!loading && items.length === 0 ? <Text style={s.secondary}>Chưa có bệnh nhân nội trú đang điều trị.</Text> : null}
          {items.map((a) => (
            <Card key={a.hospitalAdmissionId} style={s.card}>
              <Text style={s.title}>{a.patientName ?? '-'}</Text>
              <Text style={s.secondary}>
                {a.hospitalAdmissionCode} - {a.departmentName ?? '-'} - {a.roomName ?? 'Chưa xếp phòng'}
              </Text>
              {a.doctorName ? <Text style={s.secondary}>Bác sĩ phụ trách: {a.doctorName}</Text> : null}
              {a.diagnosis ? <Text style={s.secondary}>Chẩn đoán: {a.diagnosis}</Text> : null}
              <View style={s.gap} />
              <Button
                title="Chuyển khoa"
                onPress={() =>
                  navigation.navigate('DoctorTransfer', {
                    hospitalAdmissionId: a.hospitalAdmissionId,
                    patientName: a.patientName ?? a.hospitalAdmissionCode,
                  })
                }
              />
            </Card>
          ))}
          {totalPages > 1 ? (
            <View style={s.spread}>
              <Button title="Trang trước" variant="outline" disabled={page <= 1} onPress={() => setPage(page - 1)} />
              <Text style={s.secondary}>
                {page}/{totalPages}
              </Text>
              <Button title="Trang sau" variant="outline" disabled={page >= totalPages} onPress={() => setPage(page + 1)} />
            </View>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
