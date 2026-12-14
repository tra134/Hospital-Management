import React, { useEffect, useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { bookingApi } from '../../../services/api';
import { nurseApi, queueApi } from '../../../services/staffApi';
import { SESSION_LABELS, errorText, unwrap } from '../../../utils/staff';
import type { Department } from '../../../types';
import type { NurseDoctorSchedule, QueueInfo } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

/** Call the next queue number of a doctor schedule. */
export const NurseQueueScreen: React.FC = () => {
  const [departments, setDepartments] = useState<Department[]>([]);
  const [departmentId, setDepartmentId] = useState<number | null>(null);
  const [schedules, setSchedules] = useState<NurseDoctorSchedule[]>([]);
  const [scheduleId, setScheduleId] = useState('');
  const [queue, setQueue] = useState<QueueInfo | null>(null);
  const [calling, setCalling] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    unwrap(bookingApi.departments()).then(setDepartments, (e) => setError(errorText(e)));
  }, []);

  const pickDepartment = async (id: number) => {
    setDepartmentId(id);
    setScheduleId('');
    setQueue(null);
    try {
      setSchedules(await unwrap(nurseApi.doctorSchedules(id)));
      setError('');
    } catch (e) {
      setSchedules([]);
      setError(errorText(e));
    }
  };

  const pickSchedule = async (id: string) => {
    setScheduleId(id);
    try {
      setQueue(await unwrap(queueApi.get(id)));
      setError('');
    } catch (e) {
      setError(errorText(e));
    }
  };

  const callNext = async () => {
    setCalling(true);
    try {
      setQueue(await unwrap(queueApi.next(scheduleId)));
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setCalling(false);
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll}>
        <View style={s.content}>
          <Text style={s.heading}>Gọi số</Text>
          <Text style={s.secondary}>Khoa</Text>
          <View style={s.row}>
            {departments.map((d) => (
              <Chip key={d.departmentId} label={d.departmentName} active={d.departmentId === departmentId} onPress={() => pickDepartment(d.departmentId)} />
            ))}
          </View>
          <View style={s.gap} />
          {schedules.length > 0 ? <Text style={s.secondary}>Ca khám</Text> : null}
          <View style={s.row}>
            {schedules.map((item) => (
              <Chip
                key={item.doctorScheduleId}
                label={`${SESSION_LABELS[item.scheduleSession]} · ${item.roomName ?? ''} · BS. ${item.doctorName ?? ''}`}
                active={item.doctorScheduleId === scheduleId}
                onPress={() => pickSchedule(item.doctorScheduleId)}
              />
            ))}
          </View>
          <View style={s.gap} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          {queue ? (
            <Card style={s.card}>
              <Text style={s.title}>
                {queue.roomName ?? ''} {queue.departmentName ? `· ${queue.departmentName}` : ''}
              </Text>
              <Text style={s.text}>Đang gọi số: {queue.currentQueueNumber}</Text>
              <Text style={s.secondary}>
                Tổng số: {queue.maxQueueNumber} · Còn lại: {queue.leftQueueNumber}
              </Text>
              <View style={s.gap} />
              <Button title="Gọi số tiếp theo" onPress={callNext} loading={calling} disabled={queue.leftQueueNumber <= 0} />
              {queue.queueBookingItems.map((item) => (
                <Text key={item.queueNumber} style={[s.secondary, s.listRow]}>
                  {item.queueNumber}. {item.fullName}
                </Text>
              ))}
            </Card>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
