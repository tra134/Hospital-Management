import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, TouchableOpacity, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { inpatientApi } from '../../../services/staffApi';
import { errorText, formatDay, unwrap } from '../../../utils/staff';
import type { RootNavigation } from '../../../types';
import type { InpatientPatient, StaffRoom } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';

export const InpatientRoomsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [rooms, setRooms] = useState<StaffRoom[]>([]);
  const [roomId, setRoomId] = useState<number | null>(null);
  const [search, setSearch] = useState('');
  const [patients, setPatients] = useState<InpatientPatient[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      (async () => {
        try {
          const list = await unwrap(inpatientApi.rooms());
          setRooms(list);
          setRoomId((current) => current ?? list[0]?.roomId ?? null);
          if (list.length === 0) setLoading(false);
        } catch (e) {
          setError(errorText(e));
          setLoading(false);
        }
      })();
    }, []),
  );

  useEffect(() => {
    if (roomId === null) return;
    let active = true;
    setLoading(true);
    unwrap(inpatientApi.patients(roomId, search.trim())).then(
      (list) => {
        if (!active) return;
        setPatients(list ?? []);
        setError('');
        setLoading(false);
      },
      (e) => {
        if (!active) return;
        setError(errorText(e));
        setLoading(false);
      },
    );
    return () => {
      active = false;
    };
  }, [roomId, search]);

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <View style={s.spread}>
            <Text style={s.heading}>Phòng điều trị</Text>
            <Button title="Xếp giường" size="sm" variant="outline" onPress={() => navigation.navigate('InpatientBeds')} />
          </View>
          <View style={s.row}>
            {rooms.map((room) => (
              <Chip
                key={room.roomId}
                label={`${room.roomName} (${room.beingUsed}/${room.capacity})`}
                active={room.roomId === roomId}
                onPress={() => setRoomId(room.roomId)}
              />
            ))}
          </View>
          {!loading && rooms.length === 0 && !error ? (
            <Text style={s.text}>Bạn chưa được phân công phòng điều trị nào</Text>
          ) : null}
          <Input placeholder="Tìm theo tên bệnh nhân" value={search} onChangeText={setSearch} containerStyle={s.mt} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {patients.map((patient) => (
            <TouchableOpacity
              key={patient.hospitalAdmissionId}
              activeOpacity={0.75}
              onPress={() =>
                navigation.navigate('InpatientPatient', {
                  hospitalizationId: patient.hospitalAdmissionId,
                  patientName: patient.patientName ?? '',
                })
              }
            >
              <Card style={s.card}>
                <Text style={s.title}>{patient.patientName}</Text>
                <Text style={s.secondary}>
                  Mã BN: {patient.patientCode ?? '-'} · Nhập viện {formatDay(patient.admissionDate)}
                </Text>
              </Card>
            </TouchableOpacity>
          ))}
        </View>
      </ScrollView>
    </View>
  );
};
