import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { RouteProp, useFocusEffect, useRoute } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { errorText, formatDay, isIsoDate, todayIso, unwrap } from '../../../utils/staff';
import type { RootStackParamList } from '../../../types';
import type { AdmissionInfo } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';
import { DailyTab } from './DailyTab';
import { DischargeTab } from './DischargeTab';
import { MedicinesTab } from './MedicinesTab';
import { TestsTab } from './TestsTab';

const TABS = [
  { key: 'daily', label: 'Theo dõi' },
  { key: 'medicines', label: 'Thuốc điều trị' },
  { key: 'tests', label: 'Xét nghiệm' },
  { key: 'discharge', label: 'Ra viện' },
] as const;
type TabKey = (typeof TABS)[number]['key'];

export const InpatientPatientScreen: React.FC = () => {
  const { hospitalizationId, patientName } = useRoute<RouteProp<RootStackParamList, 'InpatientPatient'>>().params;
  const [info, setInfo] = useState<AdmissionInfo | null>(null);
  const [tab, setTab] = useState<TabKey>('daily');
  const [date, setDate] = useState(todayIso());
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadInfo = useCallback(async () => {
    try {
      setInfo(await unwrap(inpatientApi.info(hospitalizationId)));
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, [hospitalizationId]);

  useFocusEffect(
    useCallback(() => {
      loadInfo();
    }, [loadInfo]),
  );

  if (loading) {
    return (
      <View style={[s.container, s.scroll]}>
        <ActivityIndicator color={colors.primary} />
      </View>
    );
  }

  // Once the discharge bill is paid the backend refuses every change (error 10012).
  const locked = !!info?.dischargePaid;
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>{info?.patientName ?? patientName}</Text>
          {error ? <Text style={s.error}>{error}</Text> : null}
          {info ? (
            <Card style={s.card}>
              <Text style={s.secondary}>
                Mã BN: {info.patientCode ?? '-'} · Mã nhập viện: {info.hospitalAdmissionCode}
              </Text>
              <Text style={s.secondary}>
                {info.departmentName ?? ''} · Phòng {info.roomName ?? '-'} · Nhập viện {formatDay(info.admissionDate)}
              </Text>
              {info.underlyingDisease ? <Text style={s.secondary}>Bệnh nền: {info.underlyingDisease}</Text> : null}
              {info.allergy ? <Text style={s.secondary}>Dị ứng: {info.allergy}</Text> : null}
              {locked ? (
                <Text style={s.error}>Đợt nhập viện đã được thanh toán ra viện nên không thể thay đổi nữa.</Text>
              ) : null}
            </Card>
          ) : null}
          <View style={s.row}>
            {TABS.map((t) => (
              <Chip key={t.key} label={t.label} active={t.key === tab} onPress={() => setTab(t.key)} />
            ))}
          </View>
          {tab !== 'discharge' ? (
            <Input label="Ngày (yyyy-mm-dd)" value={date} onChangeText={setDate} maxLength={10} containerStyle={s.mt} />
          ) : null}
          <View style={s.gap} />
          {tab !== 'discharge' && !isIsoDate(date) ? <Text style={s.error}>Ngày có dạng yyyy-mm-dd</Text> : null}
          {tab === 'daily' && isIsoDate(date) ? (
            <DailyTab hospitalizationId={hospitalizationId} date={date} locked={locked} />
          ) : null}
          {tab === 'medicines' && isIsoDate(date) ? (
            <MedicinesTab hospitalizationId={hospitalizationId} date={date} locked={locked} />
          ) : null}
          {tab === 'tests' && isIsoDate(date) ? (
            <TestsTab hospitalizationId={hospitalizationId} date={date} locked={locked} />
          ) : null}
          {tab === 'discharge' ? (
            <DischargeTab hospitalizationId={hospitalizationId} locked={locked} onConfirmed={loadInfo} />
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
