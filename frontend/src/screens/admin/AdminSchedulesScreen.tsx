import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { colors } from '../../theme';
import { Card } from '../../components/common/Card';
import { SelectSheet, SelectOption } from '../../components/common/SelectSheet';
import { adminApi } from '../../services/api';
import { formatIsoDate, sessionLabels, toIsoDateLocal } from '../../utils/admin';
import type { AdminDoctorSchedule } from '../../types';
import { adminStyles as styles, errorText } from './adminShared';

/**
 * Read-only view of doctor schedules per room and date:
 * GET /admin/rooms, GET /admin/doctor-schedules/room/{roomId}/date-has-schedule,
 * GET /admin/doctor-schedules/room?roomId=&date=.
 * Schedules are created by head doctors, so there is no create form here.
 */
export const AdminSchedulesScreen: React.FC = () => {
  const [rooms, setRooms] = useState<SelectOption[]>([]);
  const [roomId, setRoomId] = useState<number | null>(null);
  const [dates, setDates] = useState<SelectOption[]>([]);
  const [date, setDate] = useState<string | null>(null);
  const [schedules, setSchedules] = useState<AdminDoctorSchedule[]>([]);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    adminApi
      .allRooms()
      .then((items) =>
        setRooms(
          items
            .filter((r) => !r.deleted && r.roomType === 'EXAMINATION_ROOM')
            .map((r) => ({ id: r.roomId, label: r.departmentName ? `${r.roomName} · ${r.departmentName}` : r.roomName }))
        )
      )
      .catch((e) => setError(errorText(e, 'Không thể tải danh sách phòng')));
  }, []);

  useEffect(() => {
    if (roomId === null) return;
    let active = true;
    setDates([]);
    setDate(null);
    setSchedules([]);
    setError('');
    adminApi
      .roomScheduleDates(roomId)
      .then((items) => {
        if (!active) return;
        const sorted = [...new Set(items)].sort();
        setDates(sorted.map((d) => ({ id: d, label: formatIsoDate(d) })));
        // Start at the first date from today, or the last one if all are past.
        const today = toIsoDateLocal(new Date());
        setDate(sorted.find((d) => d >= today) ?? sorted[sorted.length - 1] ?? null);
      })
      .catch((e) => active && setError(errorText(e, 'Không thể tải ngày có lịch')));
    return () => {
      active = false;
    };
  }, [roomId]);

  useEffect(() => {
    if (roomId === null || date === null) return;
    let active = true;
    setLoading(true);
    setError('');
    adminApi
      .roomSchedules(roomId, date)
      .then((items) => active && setSchedules(items))
      .catch((e) => active && setError(errorText(e, 'Không thể tải lịch khám')))
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [roomId, date]);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Lịch khám theo phòng</Text>
          <View style={styles.filters}>
            <SelectSheet
              label="Phòng khám"
              title="Chọn phòng khám"
              searchPlaceholder="Tìm phòng hoặc khoa"
              options={rooms}
              value={roomId}
              onSelect={(o) => setRoomId(Number(o.id))}
              containerStyle={styles.filter}
            />
            <SelectSheet
              label="Ngày"
              placeholder={roomId === null ? 'Chọn phòng trước' : dates.length ? 'Chọn ngày' : 'Phòng chưa có lịch'}
              options={dates}
              value={date}
              disabled={dates.length === 0}
              onSelect={(o) => setDate(String(o.id))}
              containerStyle={styles.filter}
            />
          </View>

          {error ? <Text style={styles.error}>{error}</Text> : null}
          {loading ? <ActivityIndicator color={colors.primary} style={styles.loading} /> : null}
          {!loading && date !== null && schedules.length === 0 && !error ? (
            <Text style={styles.secondary}>Không có lịch khám trong ngày này</Text>
          ) : null}
          {!loading
            ? schedules.map((s) => (
                <Card key={s.doctorScheduleId} style={styles.card}>
                  <Text style={styles.title}>
                    {sessionLabels[s.scheduleSession] ?? s.scheduleSession} · {formatIsoDate(s.date)}
                  </Text>
                  <Text style={styles.text}>
                    Bác sĩ: {s.doctorDegree ? `${s.doctorDegree}. ` : ''}
                    {s.doctorName ?? 'Chưa rõ'}
                  </Text>
                  <Text style={styles.secondary}>
                    {[s.departmentName, s.serviceName, s.scheduleType === 'INPATIENT_EXAMINATION' ? 'Khám nội trú' : null]
                      .filter(Boolean)
                      .join(' · ')}
                  </Text>
                  <Text style={styles.text}>
                    Đã đặt: {s.numberOfBookings} / {s.slot}
                  </Text>
                </Card>
              ))
            : null}
        </View>
      </ScrollView>
    </View>
  );
};
