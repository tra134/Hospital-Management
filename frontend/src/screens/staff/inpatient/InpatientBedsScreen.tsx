import React, { useEffect, useState } from 'react';
import { ScrollView, Text, View } from 'react-native';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { bedApi } from '../../../services/staffApi';
import { errorText, formatDay, unwrap } from '../../../utils/staff';
import type { AdmissionDetails, TreatmentRoom } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

const ROOM_TYPES = [
  { value: 'TREATMENT_ROOM_STANDARD', label: 'Phòng thường' },
  { value: 'TREATMENT_ROOM_VIP', label: 'Phòng VIP' },
];

/** Looks up an admission by its code and puts the patient into a treatment room. */
export const InpatientBedsScreen: React.FC = () => {
  const [code, setCode] = useState('');
  const [admission, setAdmission] = useState<AdmissionDetails | null>(null);
  const [roomType, setRoomType] = useState(ROOM_TYPES[0].value);
  const [rooms, setRooms] = useState<TreatmentRoom[]>([]);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busy, setBusy] = useState('');

  const loadRooms = async () => {
    try {
      setRooms(await unwrap(bedApi.treatmentRooms(roomType)));
    } catch (e) {
      setError(errorText(e));
    }
  };

  useEffect(() => {
    loadRooms();
  }, [roomType]);

  const lookup = async () => {
    if (!code.trim()) return setError('Vui lòng nhập mã nhập viện');
    setBusy('lookup');
    setError('');
    setNotice('');
    try {
      setAdmission(await unwrap(bedApi.admission(code.trim())));
    } catch (e) {
      setAdmission(null);
      setError(errorText(e));
    } finally {
      setBusy('');
    }
  };

  const assign = async (room: TreatmentRoom) => {
    if (!admission) return;
    setBusy(String(room.roomId));
    setError('');
    try {
      await unwrap(bedApi.assign(room.roomId, admission.hospitalAdmissionCode));
      setNotice(`Đã xếp ${admission.patientName ?? 'bệnh nhân'} vào ${room.roomName}`);
      setAdmission(null);
      setCode('');
      await loadRooms();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy('');
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Xếp giường</Text>
          <Card style={s.card}>
            <Input label="Mã nhập viện" value={code} onChangeText={setCode} autoCapitalize="characters" />
            <Button title="Tra cứu" onPress={lookup} loading={busy === 'lookup'} />
            {admission ? (
              <View style={s.mt}>
                <Text style={s.title}>{admission.patientName}</Text>
                <Text style={s.secondary}>
                  Mã BN: {admission.patientCode ?? '-'} · BS. {admission.doctorName ?? '-'} · Nhập viện{' '}
                  {formatDay(admission.admissionDate)}
                </Text>
                <Text style={s.secondary}>Chẩn đoán: {admission.diagnosis ?? '-'}</Text>
                {!admission.paid ? <Text style={s.error}>Bệnh nhân không ở trạng thái chờ xếp giường</Text> : null}
              </View>
            ) : null}
            {error ? <Text style={s.error}>{error}</Text> : null}
            {notice ? <Text style={s.success}>{notice}</Text> : null}
          </Card>
          <View style={s.row}>
            {ROOM_TYPES.map((type) => (
              <Chip key={type.value} label={type.label} active={type.value === roomType} onPress={() => setRoomType(type.value)} />
            ))}
          </View>
          <View style={s.gap} />
          {rooms.map((room) => {
            const full = room.beingUsed >= room.capacity;
            return (
              <Card key={room.roomId} style={s.card}>
                <View style={s.spread}>
                  <View style={s.flex}>
                    <Text style={s.title}>{room.roomName}</Text>
                    <Text style={s.secondary}>
                      Giường: {room.beingUsed}/{room.capacity}
                      {room.roomDescription ? ` · ${room.roomDescription}` : ''}
                    </Text>
                  </View>
                  <Button
                    title={full ? 'Hết giường' : 'Xếp vào phòng'}
                    size="sm"
                    disabled={!admission || !admission.paid || full}
                    onPress={() => assign(room)}
                    loading={busy === String(room.roomId)}
                  />
                </View>
              </Card>
            );
          })}
        </View>
      </ScrollView>
    </View>
  );
};
