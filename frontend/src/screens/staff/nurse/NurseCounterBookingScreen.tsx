import React, { useEffect, useState } from 'react';
import { ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { SelectSheet } from '../../../components/common/SelectSheet';
import { bookingApi } from '../../../services/api';
import { nurseApi } from '../../../services/staffApi';
import { SESSION_LABELS, errorText, formatDay, formatMoney, unwrap } from '../../../utils/staff';
import type { Department } from '../../../types';
import type { CounterBookingResult, NurseDoctorSchedule, StaffPatientProfile } from '../../../types/staff';
import { staffStyles as s } from '../styles';

export const NurseCounterBookingScreen: React.FC = () => {
  const [name, setName] = useState('');
  const [identity, setIdentity] = useState('');
  const [profiles, setProfiles] = useState<StaffPatientProfile[]>([]);
  const [profile, setProfile] = useState<StaffPatientProfile | null>(null);
  const [departments, setDepartments] = useState<Department[]>([]);
  const [departmentId, setDepartmentId] = useState<number | null>(null);
  const [schedules, setSchedules] = useState<NurseDoctorSchedule[]>([]);
  const [schedule, setSchedule] = useState<NurseDoctorSchedule | null>(null);
  const [result, setResult] = useState<CounterBookingResult | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    unwrap(bookingApi.departments())
      .then((list) => setDepartments(list.filter((d) => !d.deleted)))
      .catch((e) => setError(errorText(e)));
  }, []);

  const searchProfiles = async () => {
    if (!name.trim()) return setError('Vui lòng nhập tên bệnh nhân');
    setError('');
    setProfile(null);
    try {
      setProfiles(await unwrap(nurseApi.searchProfiles(name.trim(), identity.trim())));
    } catch (e) {
      setError(errorText(e));
    }
  };

  const chooseDepartment = async (id: number) => {
    setDepartmentId(id);
    setSchedule(null);
    try {
      setSchedules(await unwrap(nurseApi.doctorSchedules(id)));
    } catch (e) {
      setSchedules([]);
      setError(errorText(e));
    }
  };

  const book = async () => {
    if (!profile || !schedule) return;
    setBusy(true);
    setError('');
    try {
      setResult(await unwrap(nurseApi.createBooking(profile.patientProfileId, schedule.doctorScheduleId)));
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  const reset = () => {
    setResult(null);
    setProfile(null);
    setSchedule(null);
    setProfiles([]);
  };

  if (result) {
    return (
      <View style={s.container}>
        <ScrollView contentContainerStyle={s.scroll}>
          <View style={s.content}>
            <Card style={s.card}>
              <Text style={s.title}>Đặt lịch thành công</Text>
              <Text style={s.text}>Bệnh nhân: {result.patientName}</Text>
              <Text style={s.text}>Mã đặt lịch: {result.bookingCode}</Text>
              <Text style={s.text}>Số thứ tự: {result.queueNumber}</Text>
              <Text style={s.text}>
                {result.departmentName} · BS. {result.doctorName} · Phòng {result.roomName}
              </Text>
              <Text style={s.text}>
                {formatDay(result.date)} {result.scheduleSession ? SESSION_LABELS[result.scheduleSession] : ''}
              </Text>
              <Text style={s.strong}>Đã thu tiền mặt: {formatMoney(result.price)}</Text>
              <View style={s.gap} />
              <Button title="Đặt lịch khác" onPress={reset} />
            </Card>
          </View>
        </ScrollView>
      </View>
    );
  }

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Đặt lịch tại quầy</Text>
          <Card style={s.card}>
            <Text style={s.title}>1. Bệnh nhân</Text>
            <Input label="Họ tên" value={name} onChangeText={setName} />
            <Input label="CCCD/CMND (không bắt buộc)" value={identity} onChangeText={setIdentity} keyboardType="number-pad" />
            <Button title="Tìm hồ sơ" variant="outline" onPress={searchProfiles} />
            {profiles.map((p) => (
              <TouchableOpacity
                key={p.patientProfileId}
                style={s.listRow}
                disabled={!p.patientId}
                onPress={() => setProfile(p)}
              >
                <Text style={[s.text, profile?.patientProfileId === p.patientProfileId && s.strong]}>
                  {p.fullName} · {formatDay(p.dateOfBirth)}
                </Text>
                <Text style={s.secondary}>
                  {p.patientId ? `Mã BN: ${p.patientCode}` : 'Chưa có mã bệnh nhân, cần đặt lịch trực tuyến trước'}
                </Text>
              </TouchableOpacity>
            ))}
          </Card>

          <Card style={s.card}>
            <Text style={s.title}>2. Ca khám hôm nay</Text>
            <SelectSheet
              label="Chuyên khoa"
              options={departments.map((d) => ({ id: d.departmentId, label: d.departmentName }))}
              value={departmentId}
              onSelect={(option) => chooseDepartment(Number(option.id))}
            />
            {departmentId !== null && schedules.length === 0 ? (
              <Text style={s.secondary}>Không có ca khám hôm nay</Text>
            ) : null}
            {schedules.map((item) => {
              const selected = schedule?.doctorScheduleId === item.doctorScheduleId;
              return (
                <TouchableOpacity
                  key={item.doctorScheduleId}
                  style={s.listRow}
                  onPress={() => setSchedule(item)}
                >
                  <Text style={[s.text, selected && s.strong]}>
                    {SESSION_LABELS[item.scheduleSession]} · BS. {item.doctorName} · Phòng {item.roomName}
                  </Text>
                  <Text style={s.secondary}>
                    {item.serviceName} · {formatMoney(item.price)} · Đã đặt: {item.numberOfBookings}
                  </Text>
                </TouchableOpacity>
              );
            })}
          </Card>

          {error ? <Text style={s.error}>{error}</Text> : null}
          <Button
            title={schedule ? `Đặt lịch và thu ${formatMoney(schedule.price)}` : 'Đặt lịch'}
            onPress={book}
            loading={busy}
            disabled={!profile || !schedule}
          />
        </View>
      </ScrollView>
    </View>
  );
};
