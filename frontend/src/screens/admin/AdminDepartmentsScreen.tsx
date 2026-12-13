import React, { useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { adminApi } from '../../services/api';
import { ADMIN_PAGE_SIZE } from '../../utils/admin';
import { confirmAction } from '../../utils/confirm';
import { validateRequired } from '../../utils/validation';
import type { AdminDepartment, RootNavigation } from '../../types';
import { DeletedBadge, Pagination, SearchBar, adminStyles as styles, useAdminList } from './adminShared';

interface Editing {
  departmentId?: number;
  departmentName: string;
  description: string;
}

/**
 * Departments: GET /admin/departments/filtered, POST /admin/departments,
 * PUT /admin/departments/{id}, DELETE /admin/departments/{id}, PUT .../restore.
 */
export const AdminDepartmentsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<Editing | null>(null);
  const [errors, setErrors] = useState({ departmentName: '', description: '' });

  const list = useAdminList(search, (page) =>
    adminApi.departments({ search, page, limit: ADMIN_PAGE_SIZE })
  );

  const startEdit = (d?: AdminDepartment) => {
    setErrors({ departmentName: '', description: '' });
    setEditing(
      d
        ? { departmentId: d.departmentId, departmentName: d.departmentName, description: d.description ?? '' }
        : { departmentName: '', description: '' }
    );
  };

  const save = async () => {
    if (!editing) return;
    const next = {
      departmentName: validateRequired(editing.departmentName, 'Vui lòng nhập tên khoa'),
      description: validateRequired(editing.description, 'Vui lòng nhập mô tả'),
    };
    setErrors(next);
    if (next.departmentName || next.description) return;
    const body = { departmentName: editing.departmentName.trim(), description: editing.description.trim() };
    const ok = await list.run(() =>
      editing.departmentId === undefined
        ? adminApi.createDepartment(body.departmentName, body.description)
        : adminApi.updateDepartment(editing.departmentId, body)
    );
    if (ok) setEditing(null);
  };

  const toggle = (d: AdminDepartment) =>
    confirmAction(
      d.deleted ? 'Khôi phục khoa' : 'Xoá khoa',
      d.deleted
        ? `Khôi phục ${d.departmentName}?`
        : `Xoá ${d.departmentName}? Bác sĩ, điều dưỡng và phòng sẽ bị gỡ khỏi khoa.`,
      () =>
        list.run(() =>
          d.deleted ? adminApi.restoreDepartment(d.departmentId) : adminApi.deleteDepartment(d.departmentId)
        )
    );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Quản lý khoa</Text>
          <SearchBar placeholder="Tìm theo tên khoa" onSearch={setSearch} />

          {editing ? (
            <Card style={styles.card}>
              <Text style={styles.formTitle}>
                {editing.departmentId === undefined ? 'Thêm khoa' : 'Sửa khoa'}
              </Text>
              <Input
                label="Tên khoa"
                value={editing.departmentName}
                onChangeText={(departmentName) => setEditing({ ...editing, departmentName })}
                error={errors.departmentName}
              />
              <Input
                label="Mô tả"
                value={editing.description}
                onChangeText={(description) => setEditing({ ...editing, description })}
                error={errors.description}
                multiline
              />
              <View style={styles.formActions}>
                <Button title="Lưu" onPress={save} loading={list.busy} />
                <Button title="Huỷ" variant="outline" onPress={() => setEditing(null)} />
              </View>
            </Card>
          ) : (
            <View style={styles.addRow}>
              <Button title="Thêm khoa" onPress={() => startEdit()} />
            </View>
          )}

          {list.error ? <Text style={styles.error}>{list.error}</Text> : null}
          {list.loading ? (
            <ActivityIndicator color={colors.primary} style={styles.loading} />
          ) : list.items.length === 0 ? (
            <Text style={styles.secondary}>Không có khoa phù hợp</Text>
          ) : (
            list.items.map((d) => (
              <Card key={d.departmentId} style={styles.card}>
                <View style={styles.rowBetween}>
                  <Text style={styles.title}>{d.departmentName}</Text>
                  <DeletedBadge deleted={d.deleted} />
                </View>
                {d.description ? <Text style={styles.secondary}>{d.description}</Text> : null}
                <Text style={styles.text}>Trưởng khoa: {d.headDoctorName ?? 'Chưa có'}</Text>
                <Text style={styles.text}>Điều dưỡng trưởng: {d.headNurseName ?? 'Chưa có'}</Text>
                <Text style={styles.text}>Số bác sĩ: {d.totalDoctors}</Text>
                <View style={styles.actions}>
                  {!d.deleted ? (
                    <>
                      <Button
                        title="Bác sĩ & điều dưỡng"
                        size="sm"
                        onPress={() =>
                          navigation.navigate('AdminDepartmentDetail', { departmentId: d.departmentId })
                        }
                      />
                      <Button title="Sửa" size="sm" variant="outline" disabled={list.busy} onPress={() => startEdit(d)} />
                    </>
                  ) : null}
                  <Button
                    title={d.deleted ? 'Khôi phục' : 'Xoá'}
                    size="sm"
                    variant={d.deleted ? 'primary' : 'outline'}
                    disabled={list.busy}
                    onPress={() => toggle(d)}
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
