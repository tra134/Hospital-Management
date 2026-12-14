import React, { useEffect, useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { headScheduleApi } from '../../../services/staffApi';
import { DAY_LABELS, SESSION_LABELS, errorText, unwrap } from '../../../utils/staff';
import type { HeadNurseSchedule, StaffRoom } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

/** Read-only view of the weekly nurse schedule of an examination room of the department. */
export const HeadNurseScheduleScreen: React.FC = () => {
  const [rooms, setRooms] = useState<StaffRoom[]>([]);
  const [roomId, setRoomId] = useState<number | null>(null);
  const [schedules, setSchedules] = useState<HeadNurseSchedule[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    unwrap(headScheduleApi.nurseRooms()).then(
      (list) => {
        setRooms(list ?? []);
        setRoomId(list?.[0]?.roomId ?? null);
      },
      (e) => setError(errorText(e)),
    );
  }, []);

  useEffect(() => {
    if (roomId === null) return;
    let active = true;
    unwrap(headScheduleApi.nurseRoomWeek(roomId)).then(
      (list) => {
        if (!active) return;
        setSchedules(list ?? []);
        setError('');
      },
      (e) => {
        if (!active) return;
        setSchedules([]);
        setError(errorText(e));
      },
    );
    return () => {
      active = false;
    };
  }, [roomId]);

  const days = [1, 2, 3, 4, 5, 6, 7].filter((d) => schedules.some((x) => x.dayOfWeek === d));
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Lịch trực điều dưỡng</Text>
          <View style={s.row}>
            {rooms.map((room) => (
              <Chip key={room.roomId} label={room.roomName} active={room.roomId === roomId} onPress={() => setRoomId(room.roomId)} />
            ))}
          </View>
          <View style={s.gap} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          {!error && roomId !== null && days.length === 0 ? <Text style={s.text}>Phòng chưa có lịch trực</Text> : null}
          {days.map((d) => (
            <Card key={d} style={s.card}>
              <Text style={s.title}>{DAY_LABELS[d]}</Text>
              {schedules
                .filter((x) => x.dayOfWeek === d)
                .map((x) => (
                  <Text key={x.nurseScheduleId} style={s.text}>
                    {SESSION_LABELS[x.scheduleSession]}: {x.nurseName ?? '-'}
                  </Text>
                ))}
            </Card>
          ))}
        </View>
      </ScrollView>
    </View>
  );
};
