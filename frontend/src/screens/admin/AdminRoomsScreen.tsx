import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { SelectSheet, SelectOption } from '../../components/common/SelectSheet';
import { adminApi, bookingApi, unwrap } from '../../services/api';
import {
  ADMIN_PAGE_SIZE,
  StatusFilter,
  deletedValues,
  isLaboratoryRoom,
  isTreatmentRoom,
  optionsOf,
  roomTypeLabels,
  statusOptions,
} from '../../utils/admin';
import { confirmAction } from '../../utils/confirm';
import { parseNumber, validateNumber, validateRequired } from '../../utils/validation';
import type { AdminRoom, RoomType } from '../../types';
import { DeletedBadge, Pagination, SearchBar, adminStyles as styles, useAdminList } from './adminShared';

const ALL = 'ALL';
const roomTypeOptions = optionsOf(roomTypeLabels);

interface Editing {
  roomId?: number;
  roomName: string;
  description: string;
  roomType: RoomType;
  departmentId: number | null;
  medicalServiceId: number | null;
  capacity: string;
}

const emptyErrors = { roomName: '', departmentId: '', medicalServiceId: '', capacity: '' };

/** Rooms: GET /admin/rooms/filtered, POST /admin/rooms, PUT /admin/rooms/{id}, DELETE, PUT .../restore. */
export const AdminRoomsScreen: React.FC = () => {
  const [search, setSearch] = useState('');
  const [roomType, setRoomType] = useState<RoomType | typeof ALL>(ALL);
  const [status, setStatus] = useState<StatusFilter>('all');
  const [departments, setDepartments] = useState<SelectOption[]>([]);
  const [tests, setTests] = useState<SelectOption[]>([]);
  const [editing, setEditing] = useState<Editing | null>(null);
  const [errors, setErrors] = useState(emptyErrors);

  const list = useAdminList(`${search}|${roomType}|${status}`, (page) =>
    adminApi.rooms(
      { search, page, limit: ADMIN_PAGE_SIZE, deleted: deletedValues(status) },
      roomType === ALL ? undefined : [roomType]
    )
  );

  useEffect(() => {
    bookingApi
      .departments()
      .then((r) => setDepartments(unwrap(r).map((d) => ({ id: d.departmentId, label: d.departmentName }))))
      .catch(() => {});
    adminApi
      .activeTests()
      .then((items) => setTests(items.map((s) => ({ id: s.serviceId, label: s.serviceName }))))
      .catch(() => {});
  }, []);

  // The list only carries names, so ids are looked up by name for editing.
  const idOf = (options: SelectOption[], label: string | null) =>
    (options.find((o) => o.label === label)?.id as number | undefined) ?? null;

  const startEdit = (r?: AdminRoom) => {
    setErrors(emptyErrors);
    setEditing(
      r
        ? {
            roomId: r.roomId,
            roomName: r.roomName,
            description: r.description ?? '',
            roomType: r.roomType,
            departmentId: idOf(departments, r.departmentName),
            medicalServiceId: idOf(tests, r.medicalServiceName),
            capacity: r.capacity > 0 ? String(r.capacity) : '',
          }
        : {
            roomName: '',
            description: '',
            roomType: 'EXAMINATION_ROOM',
            departmentId: null,
            medicalServiceId: null,
            capacity: '',
          }
    );
  };

  const save = async () => {
    if (!editing) return;
    const lab = isLaboratoryRoom(editing.roomType);
    const treatment = isTreatmentRoom(editing.roomType);
    const next = {
      roomName: validateRequired(editing.roomName, 'Vui lòng nhập tên phòng'),
      // The request always requires a department, even for laboratory rooms.
      departmentId: editing.departmentId === null ? 'Vui lòng chọn khoa' : '',
      medicalServiceId: lab && editing.medicalServiceId === null ? 'Vui lòng chọn dịch vụ xét nghiệm' : '',
      capacity: treatment ? validateNumber(editing.capacity, { min: 1, integer: true }, 'Sức chứa') : '',
    };
    setErrors(next);
    if (Object.values(next).some(Boolean)) return;
    const form = {
      roomName: editing.roomName.trim(),
      description: editing.description.trim(),
      roomType: editing.roomType,
      departmentId: editing.departmentId as number,
      medicalServiceId: lab ? (editing.medicalServiceId as number) : undefined,
      // capacity is @NotNull @Positive in the request, but the backend only keeps it for treatment rooms.
      capacity: treatment ? (parseNumber(editing.capacity) as number) : 1,
    };
    const ok = await list.run(() =>
      editing.roomId === undefined ? adminApi.createRoom(form) : adminApi.updateRoom(editing.roomId, form)
    );
    if (ok) setEditing(null);
  };

  const toggle = (r: AdminRoom) =>
    confirmAction(
      r.deleted ? 'Khôi phục phòng' : 'Xoá phòng',
      r.deleted ? `Khôi phục ${r.roomName}?` : `Xoá ${r.roomName}?`,
      () => list.run(() => (r.deleted ? adminApi.restoreRoom(r.roomId) : adminApi.deleteRoom(r.roomId)))
    );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Quản lý phòng</Text>
          <SearchBar placeholder="Tìm theo tên phòng" onSearch={setSearch} />
          <View style={styles.filters}>
            <SelectSheet
              label="Loại phòng"
              options={[{ id: ALL, label: 'Tất cả loại phòng' }, ...roomTypeOptions]}
              value={roomType}
              onSelect={(o) => setRoomType(o.id as RoomType | typeof ALL)}
              containerStyle={styles.filter}
            />
            <SelectSheet
              label="Trạng thái"
              options={statusOptions}
              value={status}
              onSelect={(o) => setStatus(o.id as StatusFilter)}
              containerStyle={styles.filter}
            />
          </View>

          {editing ? (
            <Card style={styles.card}>
              <Text style={styles.formTitle}>{editing.roomId === undefined ? 'Thêm phòng' : 'Sửa phòng'}</Text>
              <Input
                label="Tên phòng"
                value={editing.roomName}
                onChangeText={(roomName) => setEditing({ ...editing, roomName })}
                error={errors.roomName}
              />
              <Input
                label="Mô tả"
                value={editing.description}
                onChangeText={(description) => setEditing({ ...editing, description })}
              />
              <SelectSheet
                label="Loại phòng"
                options={roomTypeOptions}
                value={editing.roomType}
                onSelect={(o) => setEditing({ ...editing, roomType: o.id as RoomType })}
              />
              <SelectSheet
                label="Khoa"
                searchPlaceholder="Tìm khoa"
                options={departments}
                value={editing.departmentId}
                onSelect={(o) => setEditing({ ...editing, departmentId: Number(o.id) })}
                error={errors.departmentId}
              />
              {isLaboratoryRoom(editing.roomType) ? (
                <SelectSheet
                  label="Dịch vụ xét nghiệm"
                  searchPlaceholder="Tìm dịch vụ"
                  options={tests}
                  value={editing.medicalServiceId}
                  onSelect={(o) => setEditing({ ...editing, medicalServiceId: Number(o.id) })}
                  error={errors.medicalServiceId}
                />
              ) : null}
              {isTreatmentRoom(editing.roomType) ? (
                <Input
                  label="Sức chứa (giường)"
                  value={editing.capacity}
                  onChangeText={(capacity) => setEditing({ ...editing, capacity })}
                  keyboardType="number-pad"
                  error={errors.capacity}
                />
              ) : null}
              <View style={styles.formActions}>
                <Button title="Lưu" onPress={save} loading={list.busy} />
                <Button title="Huỷ" variant="outline" onPress={() => setEditing(null)} />
              </View>
            </Card>
          ) : (
            <View style={styles.addRow}>
              <Button title="Thêm phòng" onPress={() => startEdit()} />
            </View>
          )}

          {list.error ? <Text style={styles.error}>{list.error}</Text> : null}
          {list.loading ? (
            <ActivityIndicator color={colors.primary} style={styles.loading} />
          ) : list.items.length === 0 ? (
            <Text style={styles.secondary}>Không có phòng phù hợp</Text>
          ) : (
            list.items.map((r) => (
              <Card key={r.roomId} style={styles.card}>
                <View style={styles.rowBetween}>
                  <Text style={styles.title}>{r.roomName}</Text>
                  <DeletedBadge deleted={r.deleted} />
                </View>
                <Text style={styles.text}>
                  {roomTypeLabels[r.roomType] ?? r.roomType}
                  {r.departmentName ? ` · ${r.departmentName}` : ''}
                  {r.medicalServiceName ? ` · ${r.medicalServiceName}` : ''}
                </Text>
                {isTreatmentRoom(r.roomType) ? (
                  <Text style={styles.secondary}>
                    Đang dùng {r.beingUsed} / {r.capacity} giường
                  </Text>
                ) : null}
                {r.description ? <Text style={styles.secondary}>{r.description}</Text> : null}
                <View style={styles.actions}>
                  {!r.deleted ? (
                    <Button title="Sửa" size="sm" variant="outline" disabled={list.busy} onPress={() => startEdit(r)} />
                  ) : null}
                  <Button
                    title={r.deleted ? 'Khôi phục' : 'Xoá'}
                    size="sm"
                    variant={r.deleted ? 'primary' : 'outline'}
                    disabled={list.busy}
                    onPress={() => toggle(r)}
                  />
                </View>
              </Card>
            ))
          )}
          <Pagination page={list.page} total={list.total} limit={ADMIN_PAGE_SIZE} onChange={list.setPage} />
        </View>
      </ScrollView>
    </View>
  );
};
