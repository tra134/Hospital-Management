import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { labApi } from '../../../services/staffApi';
import { TEST_STATE_LABELS, errorText, unwrap } from '../../../utils/staff';
import type { RootNavigation } from '../../../types';
import type { LabQueueItem, LabRoom, MedicalTestState } from '../../../types/staff';
import { staffStyles as s } from '../styles';
import { Chip } from '../Chip';

const STATES: MedicalTestState[] = ['WAITING', 'PROCESSING', 'DONE'];

export const LabQueueScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [rooms, setRooms] = useState<LabRoom[]>([]);
  const [roomId, setRoomId] = useState<number | null>(null);
  const [state, setState] = useState<MedicalTestState>('WAITING');
  const [search, setSearch] = useState('');
  const [items, setItems] = useState<LabQueueItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [busyId, setBusyId] = useState('');
  const [error, setError] = useState('');
  const [refresh, setRefresh] = useState(0);

  const loadQueue = useCallback(async () => {
    if (roomId === null) return;
    setLoading(true);
    try {
      setItems((await unwrap(labApi.queue(roomId, state, search.trim()))).items);
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, [roomId, state, search]);

  useFocusEffect(
    useCallback(() => {
      (async () => {
        try {
          const list = await unwrap(labApi.rooms());
          setRooms(list);
          setRoomId((current) => current ?? list[0]?.roomId ?? null);
          if (list.length === 0) setLoading(false);
        } catch (e) {
          setError(errorText(e));
          setLoading(false);
        }
      })();
      setRefresh((n) => n + 1);
    }, []),
  );

  useEffect(() => {
    loadQueue();
  }, [loadQueue, refresh]);

  const accept = async (item: LabQueueItem) => {
    setBusyId(item.medicalTestId);
    try {
      await unwrap(labApi.accept(item.medicalTestId));
      navigation.navigate('LabComplete', { medicalTestId: item.medicalTestId });
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusyId('');
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Hàng chờ xét nghiệm</Text>
          <View style={s.row}>
            {rooms.map((room) => (
              <Chip
                key={room.roomId}
                label={`${room.roomName} (${room.current}/${room.total})`}
                active={room.roomId === roomId}
                onPress={() => setRoomId(room.roomId)}
              />
            ))}
          </View>
          <View style={s.gap} />
          <View style={s.row}>
            {STATES.map((value) => (
              <Chip key={value} label={TEST_STATE_LABELS[value]} active={value === state} onPress={() => setState(value)} />
            ))}
          </View>
          <Input placeholder="Tìm theo tên hoặc mã bệnh nhân" value={search} onChangeText={setSearch} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {!loading && !error && items.length === 0 ? <Text style={s.text}>Không có xét nghiệm nào</Text> : null}
          {items.map((item) => (
            <Card key={item.medicalTestId} style={s.card}>
              <Text style={s.title}>
                #{item.queueNumber} · {item.patientName}
              </Text>
              <Text style={s.secondary}>
                {item.serviceName} · Mã BN: {item.patientCode ?? '-'}
              </Text>
              {item.note ? <Text style={s.secondary}>Ghi chú: {item.note}</Text> : null}
              <Text style={item.paid ? s.success : s.error}>{item.paid ? 'Đã thanh toán' : 'Chưa thanh toán'}</Text>
              {item.state === 'WAITING' ? (
                <Button title="Nhận mẫu" onPress={() => accept(item)} loading={busyId === item.medicalTestId} />
              ) : null}
              {item.state === 'PROCESSING' ? (
                <Button
                  title="Nhập kết quả"
                  variant="outline"
                  onPress={() => navigation.navigate('LabComplete', { medicalTestId: item.medicalTestId })}
                />
              ) : null}
            </Card>
          ))}
        </View>
      </ScrollView>
    </View>
  );
};
