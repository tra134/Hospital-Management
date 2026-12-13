import React, { useCallback, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { doctorApi } from '../../../services/staffApi';
import { SESSION_LABELS, errorText, formatDay, unwrap } from '../../../utils/staff';
import type { RootNavigation } from '../../../types';
import type { DoctorTodaySchedule } from '../../../types/staff';
import { staffStyles as s } from '../styles';

type Counts = Record<string, { waiting: string; processing: string }>;

export const DoctorTodayScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [schedules, setSchedules] = useState<DoctorTodaySchedule[]>([]);
  const [counts, setCounts] = useState<Counts>({});
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setLoading(true);
        try {
          const list = await unwrap(doctorApi.todaySchedules());
          const pairs = await Promise.all(
            list.map(async (item) => [item.doctorScheduleId, await unwrap(doctorApi.countRecords(item.doctorScheduleId))] as const)
          );
          if (!active) return;
          setSchedules(list);
          setCounts(Object.fromEntries(pairs));
          setError('');
        } catch (e) {
          if (active) setError(errorText(e));
        } finally {
          if (active) setLoading(false);
        }
      })();
      return () => {
        active = false;
      };
    }, []),
  );

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Lịch khám hôm nay</Text>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          {!loading && !error && schedules.length === 0 ? (
            <Text style={s.text}>Hôm nay bạn không có ca khám</Text>
          ) : null}
          {schedules.map((item) => {
            const title = `${SESSION_LABELS[item.scheduleSession]} - ${item.roomName ?? ''}`;
            const count = counts[item.doctorScheduleId];
            return (
              <TouchableOpacity
                key={item.doctorScheduleId}
                activeOpacity={0.75}
                onPress={() => navigation.navigate('DoctorPatients', { doctorScheduleId: item.doctorScheduleId, title })}
              >
                <Card style={s.card}>
                  <Text style={s.title}>{title}</Text>
                  <Text style={s.secondary}>
                    {formatDay(item.date)} · {item.serviceName ?? ''}
                  </Text>
                  {count ? (
                    <Text style={s.strong}>
                      Chờ khám: {count.waiting} · Đang khám: {count.processing}
                    </Text>
                  ) : null}
                </Card>
              </TouchableOpacity>
            );
          })}
        </View>
      </ScrollView>
    </View>
  );
};
