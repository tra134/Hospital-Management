import React, { useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { nurseApi } from '../../../services/staffApi';
import { errorText, formatDay, unwrap } from '../../../utils/staff';
import type { ExamRecordItem, NurseBookingCheck } from '../../../types/staff';
import { staffStyles as s } from '../styles';

/** Matches the bookingCode pattern of PatientMedicalExamRequest. */
const BOOKING_CODE = /^[A-Za-z0-9_-]{1,50}$/;

export const NurseCheckInScreen: React.FC = () => {
  const [bookingCode, setBookingCode] = useState('');
  const [roomId, setRoomId] = useState('');
  const [identityNumber, setIdentityNumber] = useState('');
  const [booking, setBooking] = useState<NurseBookingCheck | null>(null);
  const [result, setResult] = useState<ExamRecordItem | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const room = Number(roomId);
  const code = bookingCode.trim();

  const check = async () => {
    setResult(null);
    setBooking(null);
    if (!BOOKING_CODE.test(code)) return setError('Mã đặt lịch không hợp lệ');
    if (!Number.isInteger(room) || room <= 0) return setError('Mã phòng phải là số lớn hơn 0');
    setError('');
    setBusy(true);
    try {
      setBooking(await unwrap(nurseApi.checkBooking(code, room)));
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  const registered = !!booking?.patientProfile.patientId;

  const checkIn = async () => {
    const id = identityNumber.trim();
    if (!registered && id && !/^(\d{9}|\d{12})$/.test(id)) return setError('CCCD/CMND gồm 9 hoặc 12 chữ số');
    setError('');
    setBusy(true);
    try {
      setResult(
        await unwrap(
          registered ? nurseApi.checkInPatient(code, room) : nurseApi.checkInNewPatient(code, room, id || undefined),
        ),
      );
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  const profile = booking?.patientProfile;
  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Tiếp nhận bệnh nhân</Text>
          <Card style={s.card}>
            <Input label="Mã đặt lịch" value={bookingCode} onChangeText={setBookingCode} autoCapitalize="characters" />
            <Input label="Mã phòng khám" value={roomId} onChangeText={setRoomId} keyboardType="number-pad" />
            {error && !booking ? <Text style={s.error}>{error}</Text> : null}
            <Button title="Kiểm tra" onPress={check} loading={busy && !booking} />
          </Card>

          {profile ? (
            <Card style={s.card}>
              <Text style={s.title}>{profile.fullName}</Text>
              <Text style={s.secondary}>
                Ngày sinh: {formatDay(profile.dateOfBirth)} · SĐT: {profile.phoneNumber ?? '-'}
              </Text>
              <Text style={s.secondary}>Số thứ tự: {booking?.queueNumber}</Text>
              <Text style={s.secondary}>
                {registered ? `Mã bệnh nhân: ${profile.patientCode}` : 'Lần khám đầu: hệ thống sẽ cấp mã bệnh nhân'}
              </Text>
              {!registered ? (
                <Input
                  label="CCCD/CMND (không bắt buộc)"
                  value={identityNumber}
                  onChangeText={setIdentityNumber}
                  keyboardType="number-pad"
                  maxLength={12}
                />
              ) : null}
              {error ? <Text style={s.error}>{error}</Text> : null}
              {result ? (
                <Text style={s.success}>
                  Đã tạo hồ sơ khám cho {result.patientName} (mã BN {result.patientCode ?? '-'})
                </Text>
              ) : (
                <Button title="Xác nhận tiếp nhận" onPress={checkIn} loading={busy} />
              )}
            </Card>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
