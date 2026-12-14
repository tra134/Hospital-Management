import React, { useEffect, useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Input } from '../../../components/common/Input';
import { headScheduleApi } from '../../../services/staffApi';
import { SESSION_LABELS, errorText, isIsoDate, todayIso, unwrap } from '../../../utils/staff';
import type { HeadDoctorDaySchedule, ScheduleSession, StaffRoom } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

const SLOTS: { key: keyof HeadDoctorDaySchedule; session: ScheduleSession }[] = [
  { key: 'morning', session: 'MORNING' },
  { key: 'afternoon', session: 'AFTERNOON' },
  { key: 'evening', session: 'EVENING' },
  { key: 'night', session: 'NIGHT' },
];

/** Read-only view of the doctor schedule of an examination room of the department. */
export const HeadDoctorScheduleScreen: React.FC = () => {
  const [rooms, setRooms] = useState<StaffRoom[]>([]);
  const [roomId, setRoomId] = useState<number | null>(null);
  const [date, setDate] = useState(todayIso());
  const [day, setDay] = useState<HeadDoctorDaySchedule | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    unwrap(headScheduleApi.doctorRooms()).then(
      (list) => {
        setRooms(list ?? []);
        setRoomId(list?.[0]?.roomId ?? null);
      },
      (e) => setError(errorText(e)),
    );
  }, []);

  useEffect(() => {
    if (roomId === null || !isIsoDate(date)) return;
    let active = true;
    unwrap(headScheduleApi.doctorDay(roomId, date)).then(
      (data) => {
        if (!active) return;
        setDay(data);
        setError('');
      },
      (e) => {
        if (!active) return;
        setDay(null);
        setError(errorText(e));
      },
    );
    return () => {
      active = false;
    };
  }, [roomId, date]);

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Lịch trực bác sĩ</Text>
          <View style={s.row}>
            {rooms.map((room) => (
              <Chip key={room.roomId} label={room.roomName} active={room.roomId === roomId} onPress={() => setRoomId(room.roomId)} />
            ))}
          </View>
          <Input label="Ngày (yyyy-mm-dd)" value={date} onChangeText={setDate} maxLength={10} containerStyle={s.mt} />
          {!isIsoDate(date) ? <Text style={s.error}>Ngày có dạng yyyy-mm-dd</Text> : null}
          {error ? <Text style={s.error}>{error}</Text> : null}
          {day
            ? SLOTS.map(({ key, session }) => {
                const slot = day[key];
                return (
                  <Card key={key} style={s.card}>
                    <Text style={s.title}>{SESSION_LABELS[session]}</Text>
                    {slot && slot.doctorScheduleId ? (
                      <Text style={s.text}>
                        BS. {slot.doctor?.fullName ?? '-'} · {slot.numberOfBookings} lượt đặt
                      </Text>
                    ) : (
                      <Text style={s.secondary}>Chưa có lịch</Text>
                    )}
                  </Card>
                );
              })
            : null}
        </View>
      </ScrollView>
    </View>
  );
};
