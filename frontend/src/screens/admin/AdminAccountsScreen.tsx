import React, { useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { SelectSheet } from '../../components/common/SelectSheet';
import { adminApi } from '../../services/api';
import { ADMIN_PAGE_SIZE, StatusFilter, deletedValues, roleOptions, statusOptions } from '../../utils/admin';
import { confirmAction } from '../../utils/confirm';
import type { BackendRole } from '../../types';
import { DeletedBadge, Pagination, SearchBar, adminStyles as styles, useAdminList } from './adminShared';

const ALL = 'ALL';

/** Accounts of every role: GET /admin/accounts/filtered, DELETE /admin/accounts/{id}, PUT .../restore. */
export const AdminAccountsScreen: React.FC = () => {
  const [search, setSearch] = useState('');
  const [role, setRole] = useState<BackendRole | typeof ALL>(ALL);
  const [status, setStatus] = useState<StatusFilter>('all');

  const list = useAdminList(`${search}|${role}|${status}`, (page) =>
    adminApi.accounts(
      { search, page, limit: ADMIN_PAGE_SIZE, deleted: deletedValues(status) },
      role === ALL ? undefined : [role]
    )
  );

  const toggle = (userId: string, deleted: boolean, name: string) =>
    confirmAction(
      deleted ? 'Khôi phục tài khoản' : 'Xoá tài khoản',
      deleted ? `Khôi phục tài khoản ${name}?` : `Xoá tài khoản ${name}? Hồ sơ liên quan cũng bị ẩn.`,
      () => list.run(() => (deleted ? adminApi.restoreAccount(userId) : adminApi.deleteAccount(userId)))
    );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Quản lý tài khoản</Text>
          <SearchBar placeholder="Tìm theo tên, số điện thoại, email" onSearch={setSearch} />
          <View style={styles.filters}>
            <SelectSheet
              label="Vai trò"
              options={[{ id: ALL, label: 'Tất cả vai trò' }, ...roleOptions]}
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
            <Text style={styles.secondary}>Không có tài khoản phù hợp</Text>
          ) : (
            list.items.map((a) => (
              <Card key={a.userId} style={styles.card}>
                <View style={styles.rowBetween}>
                  <Text style={styles.title}>{a.fullName}</Text>
                  <DeletedBadge deleted={a.deleted} />
                </View>
                <Text style={styles.text}>
                  {a.role}
                  {a.headOfDepartment ? ' (trưởng khoa)' : ''}
                  {a.departmentName ? ` · ${a.departmentName}` : ''}
                </Text>
                <Text style={styles.secondary}>
                  {[a.phoneNumber, a.email].filter(Boolean).join(' · ')}
                </Text>
                <View style={styles.actions}>
                  <Button
                    title={a.deleted ? 'Khôi phục' : 'Xoá'}
                    size="sm"
                    variant={a.deleted ? 'primary' : 'outline'}
                    disabled={list.busy}
                    onPress={() => toggle(a.userId, a.deleted, a.fullName)}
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
