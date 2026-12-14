import React, { useCallback, useEffect, useState } from 'react';
import { ActivityIndicator, ScrollView, Text, View } from 'react-native';
import { useFocusEffect } from '@react-navigation/native';
import { colors } from '../../../theme';
import { Card } from '../../../components/common/Card';
import { Button } from '../../../components/common/Button';
import { Input } from '../../../components/common/Input';
import { useAuth } from '../../../context/AuthContext';
import { bedApi, inpatientApi, transferApi } from '../../../services/staffApi';
import { errorText, unwrap } from '../../../utils/staff';
import type { DepartmentTransfer } from '../../../types/staff';
import { Chip } from '../Chip';
import { staffStyles as s } from '../styles';
import { TransferItem } from './TransferHistory';

const LIMIT = 10;

interface Option { id: string | number; label: string }

/** Head doctors and head nurses answer the transfers sent to their department and follow the ones they sent. */
export const DepartmentTransfersScreen: React.FC = () => {
  const { user } = useAuth();
  const isHeadNurse = user?.role === 'HeadNurse';
  const [tab, setTab] = useState<'incoming' | 'outgoing'>('incoming');
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [items, setItems] = useState<DepartmentTransfer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [refresh, setRefresh] = useState(0);

  // Answer panel of one transfer.
  const [openId, setOpenId] = useState('');
  const [mode, setMode] = useState<'accept' | 'reject'>('accept');
  const [rooms, setRooms] = useState<Option[]>([]);
  const [doctors, setDoctors] = useState<Option[]>([]);
  const [roomId, setRoomId] = useState<number | null>(null);
  const [doctorId, setDoctorId] = useState<string | null>(null);
  const [rejectReason, setRejectReason] = useState('');
  const [busy, setBusy] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      const data = await unwrap(
        tab === 'incoming' ? transferApi.incoming('REQUESTED', page, LIMIT) : transferApi.outgoing(undefined, page, LIMIT),
      );
      setItems(data.items);
      setTotalPages(Math.max(data.totalPages, 1));
      setError('');
    } catch (e) {
      setError(errorText(e));
    } finally {
      setLoading(false);
    }
  }, [tab, page]);

  useFocusEffect(useCallback(() => setRefresh((n) => n + 1), []));
  useEffect(() => {
    load();
  }, [load, refresh]);

  const switchTab = (next: 'incoming' | 'outgoing') => {
    setTab(next);
    setPage(1);
    setOpenId('');
    setNotice('');
  };

  const openAnswer = async (id: string, next: 'accept' | 'reject') => {
    setOpenId(id);
    setMode(next);
    setError('');
    setNotice('');
    if (next !== 'accept' || rooms.length > 0) return;
    try {
      if (isHeadNurse) {
        const [r, d] = await Promise.all([unwrap(bedApi.treatmentRooms()), unwrap(inpatientApi.doctors())]);
        setRooms(r.map((x) => ({ id: x.roomId, label: `${x.roomName} (${x.beingUsed}/${x.capacity})` })));
        setDoctors(d.map((x) => ({ id: x.doctorId, label: x.doctorName ?? '-' })));
      } else {
        const [r, d] = await Promise.all([unwrap(transferApi.headDoctorRooms()), unwrap(transferApi.headDoctorMembers())]);
        setRooms(r.map((x) => ({ id: x.roomId, label: `${x.roomName} (${x.beingUsed}/${x.capacity})` })));
        setDoctors(d.map((x) => ({ id: x.staffId, label: x.fullName ?? '-' })));
      }
    } catch (e) {
      setError(errorText(e));
    }
  };

  const answer = async (id: string) => {
    if (mode === 'accept') {
      if (roomId === null) return setError('Vui lòng chọn phòng điều trị');
      if (isHeadNurse && !doctorId) return setError('Điều dưỡng trưởng cần chọn bác sĩ phụ trách');
    } else if (!rejectReason.trim()) {
      return setError('Vui lòng nhập lý do từ chối');
    }
    setError('');
    setBusy(true);
    try {
      if (mode === 'accept') {
        await unwrap(transferApi.accept(id, { roomId: roomId as number, doctorId: doctorId ?? undefined }));
        setNotice('Đã chấp nhận yêu cầu chuyển khoa');
      } else {
        await unwrap(transferApi.reject(id, rejectReason.trim()));
        setNotice('Đã từ chối yêu cầu chuyển khoa');
      }
      setOpenId('');
      setRoomId(null);
      setDoctorId(null);
      setRejectReason('');
      setRooms([]);
      load();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  return (
    <View style={s.container}>
      <ScrollView contentContainerStyle={s.scroll} keyboardShouldPersistTaps="handled">
        <View style={s.content}>
          <Text style={s.heading}>Yêu cầu chuyển khoa</Text>
          <View style={s.row}>
            <Chip label="Đến" active={tab === 'incoming'} onPress={() => switchTab('incoming')} />
            <Chip label="Đi" active={tab === 'outgoing'} onPress={() => switchTab('outgoing')} />
          </View>
          <View style={s.gap} />
          {error ? <Text style={s.error}>{error}</Text> : null}
          {notice ? <Text style={s.success}>{notice}</Text> : null}
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {!loading && items.length === 0 ? (
            <Text style={s.secondary}>{tab === 'incoming' ? 'Không có yêu cầu nào đang chờ.' : 'Chưa gửi yêu cầu nào.'}</Text>
          ) : null}
          {items.map((t) => (
            <Card key={t.departmentTransferId} style={s.card}>
              <TransferItem transfer={t} />
              {tab === 'incoming' ? (
                openId === t.departmentTransferId ? (
                  mode === 'accept' ? (
                    <View>
                      <Text style={s.strong}>Phòng điều trị</Text>
                      <View style={s.row}>
                        {rooms.map((r) => (
                          <Chip key={r.id} label={r.label} active={r.id === roomId} onPress={() => setRoomId(r.id as number)} />
                        ))}
                      </View>
                      <Text style={[s.strong, s.mt]}>
                        Bác sĩ phụ trách{isHeadNurse ? '' : ' (không bắt buộc, bỏ trống nếu trưởng khoa nhận)'}
                      </Text>
                      <View style={s.row}>
                        {doctors.map((d) => (
                          <Chip
                            key={d.id}
                            label={d.label}
                            active={d.id === doctorId}
                            onPress={() => setDoctorId(d.id === doctorId ? null : (d.id as string))}
                          />
                        ))}
                      </View>
                      <View style={s.gap} />
                      <View style={s.row}>
                        <Button title="Xác nhận chấp nhận" onPress={() => answer(t.departmentTransferId)} loading={busy} />
                        <Button title="Đóng" variant="outline" onPress={() => setOpenId('')} />
                      </View>
                    </View>
                  ) : (
                    <View>
                      <Input label="Lý do từ chối" value={rejectReason} onChangeText={setRejectReason} multiline maxLength={1000} />
                      <View style={s.row}>
                        <Button title="Xác nhận từ chối" variant="secondary" onPress={() => answer(t.departmentTransferId)} loading={busy} />
                        <Button title="Đóng" variant="outline" onPress={() => setOpenId('')} />
                      </View>
                    </View>
                  )
                ) : (
                  <View style={s.row}>
                    <Button title="Chấp nhận" onPress={() => openAnswer(t.departmentTransferId, 'accept')} />
                    <Button title="Từ chối" variant="outline" onPress={() => openAnswer(t.departmentTransferId, 'reject')} />
                  </View>
                )
              ) : null}
            </Card>
          ))}
          {totalPages > 1 ? (
            <View style={s.spread}>
              <Button title="Trang trước" variant="outline" disabled={page <= 1} onPress={() => setPage(page - 1)} />
              <Text style={s.secondary}>
                {page}/{totalPages}
              </Text>
              <Button title="Trang sau" variant="outline" disabled={page >= totalPages} onPress={() => setPage(page + 1)} />
            </View>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
