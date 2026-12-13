import React, { useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { SelectSheet } from '../../components/common/SelectSheet';
import { adminApi } from '../../services/api';
import {
  ADMIN_PAGE_SIZE,
  StatusFilter,
  deletedValues,
  formatIsoDate,
  staffRoleOptions,
  statusOptions,
} from '../../utils/admin';
import { confirmAction } from '../../utils/confirm';
import type { BackendRole } from '../../types';
import { DeletedBadge, Pagination, SearchBar, adminStyles as styles, useAdminList } from './adminShared';

const ALL = 'ALL';

const nurseTypeLabels: Record<string, string> = {
  CLINICAL_NURSE: 'Điều dưỡng phòng khám',
  INPATIENT_NURSE: 'Điều dưỡng nội trú',
};

/** Staff list: GET /admin/staffs/filtered, DELETE /admin/staffs/{id}, PUT .../restore. */
export const AdminStaffsScreen: React.FC = () => {
  const [search, setSearch] = useState('');
  const [role, setRole] = useState<BackendRole | typeof ALL>(ALL);
  const [status, setStatus] = useState<StatusFilter>('all');

  const list = useAdminList(`${search}|${role}|${status}`, (page) =>
    adminApi.staffs(
      { search, page, limit: ADMIN_PAGE_SIZE, deleted: deletedValues(status) },
      role === ALL ? undefined : [role]
    )
  );

  const toggle = (staffId: string, deleted: boolean, name: string) =>
    confirmAction(
      deleted ? 'Khôi phục nhân viên' : 'Xoá nhân viên',
      deleted
        ? `Khôi phục nhân viên ${name}?`
        : `Xoá nhân viên ${name}? Nhân viên sẽ bị gỡ khỏi khoa và lịch khám bị huỷ.`,
      () => list.run(() => (deleted ? adminApi.restoreStaff(staffId) : adminApi.deleteStaff(staffId)))
    );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Quản lý nhân viên</Text>
          <SearchBar placeholder="Tìm theo tên nhân viên" onSearch={setSearch} />
          <View style={styles.filters}>
            <SelectSheet
              label="Vai trò"
              options={[{ id: ALL, label: 'Tất cả vai trò' }, ...staffRoleOptions]}
              value={role}
              onSelect={(o) => setRole(o.id as BackendRole | typeof ALL)}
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

          {list.error ? <Text style={styles.error}>{list.error}</Text> : null}
          {list.loading ? (
            <ActivityIndicator color={colors.primary} style={styles.loading} />
          ) : list.items.length === 0 ? (
            <Text style={styles.secondary}>Không có nhân viên phù hợp</Text>
          ) : (
            list.items.map((s) => (
              <Card key={s.staffId} style={styles.card}>
                <View style={styles.rowBetween}>
                  <Text style={styles.title}>
                    {s.degree ? `${s.degree}. ` : ''}
                    {s.fullName}
                  </Text>
                  <DeletedBadge deleted={s.deleted} />
                </View>
                <Text style={styles.text}>
                  {s.role}
                  {s.headOfDepartment ? ' (trưởng khoa)' : ''}
                  {s.nurseType ? ` · ${nurseTypeLabels[s.nurseType] ?? s.nurseType}` : ''}
                  {s.departmentName ? ` · ${s.departmentName}` : ''}
                </Text>
                <Text style={styles.secondary}>
                  {[s.phoneNumber, s.email, s.dateOfBirth ? `Ngày sinh ${formatIsoDate(s.dateOfBirth)}` : null]
                    .filter(Boolean)
                    .join(' · ')}
                </Text>
                <View style={styles.actions}>
                  <Button
                    title={s.deleted ? 'Khôi phục' : 'Xoá'}
                    size="sm"
                    variant={s.deleted ? 'primary' : 'outline'}
                    disabled={list.busy}
                    onPress={() => toggle(s.staffId, s.deleted, s.fullName)}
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
