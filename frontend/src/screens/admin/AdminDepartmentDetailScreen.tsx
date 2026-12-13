import React, { useCallback, useEffect, useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { useRoute, RouteProp } from '@react-navigation/native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { SelectSheet } from '../../components/common/SelectSheet';
import { adminApi } from '../../services/api';
import { confirmAction } from '../../utils/confirm';
import type { AdminDepartment, DepartmentMember, RootStackParamList } from '../../types';
import { adminStyles as styles, errorText } from './adminShared';

type Kind = 'doctors' | 'nurses';

interface Members {
  current: DepartmentMember[];
  available: DepartmentMember[];
  error: string;
}

const emptyMembers: Members = { current: [], available: [], error: '' };

const kindText: Record<Kind, { title: string; one: string; head: string }> = {
  doctors: { title: 'Bác sĩ', one: 'bác sĩ', head: 'Trưởng khoa' },
  nurses: { title: 'Điều dưỡng', one: 'điều dưỡng', head: 'Điều dưỡng trưởng' },
};

/** Settles both lists; each one may fail on its own and shows its own error. */
async function loadMembers(departmentId: number, kind: Kind): Promise<Members> {
  const [current, available] = await Promise.allSettled([
    kind === 'doctors' ? adminApi.departmentDoctors(departmentId) : adminApi.departmentNurses(departmentId),
    kind === 'doctors' ? adminApi.doctorsWithoutDepartment() : adminApi.nursesWithoutDepartment(),
  ]);
  const failed = [current, available].find((r) => r.status === 'rejected') as PromiseRejectedResult | undefined;
  return {
    current: current.status === 'fulfilled' ? current.value ?? [] : [],
    available: available.status === 'fulfilled' ? available.value ?? [] : [],
    error: failed ? errorText(failed.reason, `Không thể tải danh sách ${kindText[kind].one}`) : '',
  };
}

/**
 * Doctors and nurses of one department: GET /admin/departments/{id}/doctors|nurses,
 * GET /admin/doctors|nurses/not-in-department, PUT|DELETE /admin/departments/{id}/doctors|nurses/{staffId},
 * and PUT /admin/departments/{id} with headDoctorId / headNurseId.
 */
export const AdminDepartmentDetailScreen: React.FC = () => {
  const { departmentId } = useRoute<RouteProp<RootStackParamList, 'AdminDepartmentDetail'>>().params;
  const [department, setDepartment] = useState<AdminDepartment | null>(null);
  const [members, setMembers] = useState<Record<Kind, Members>>({ doctors: emptyMembers, nurses: emptyMembers });
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [d, doctors, nurses] = await Promise.all([
        adminApi.department(departmentId),
        loadMembers(departmentId, 'doctors'),
        loadMembers(departmentId, 'nurses'),
      ]);
      setDepartment(d);
      setMembers({ doctors, nurses });
    } catch (e) {
      setError(errorText(e, 'Không thể tải thông tin khoa'));
    } finally {
      setLoading(false);
    }
  }, [departmentId]);

  useEffect(() => {
    load();
  }, [load]);

  const run = async (action: () => Promise<unknown>) => {
    setBusy(true);
    setError('');
    try {
      await action();
      await load();
    } catch (e) {
      setError(errorText(e));
    } finally {
      setBusy(false);
    }
  };

  const makeHead = (kind: Kind, staffId: string) => {
    if (!department) return;
    run(() =>
      adminApi.updateDepartment(departmentId, {
        departmentName: department.departmentName,
        description: department.description ?? '',
        ...(kind === 'doctors' ? { headDoctorId: staffId } : { headNurseId: staffId }),
      })
    );
  };

  const remove = (kind: Kind, m: DepartmentMember) =>
    confirmAction(`Gỡ ${kindText[kind].one}`, `Gỡ ${m.fullName} khỏi khoa?`, () =>
      run(() => adminApi.removeDepartmentMember(departmentId, kind, m.staffId))
    );

  const headId = (kind: Kind) => (kind === 'doctors' ? department?.headDoctorId : department?.headNurseId);

  const renderSection = (kind: Kind) => {
    const { current, available, error: sectionError } = members[kind];
    const text = kindText[kind];
    return (
      <Card style={styles.card}>
        <Text style={styles.formTitle}>
          {text.title} ({current.length})
        </Text>
        {sectionError ? <Text style={styles.error}>{sectionError}</Text> : null}
        <SelectSheet
          label={`Thêm ${text.one} chưa thuộc khoa nào`}
          placeholder={available.length ? `Chọn ${text.one}` : `Không còn ${text.one} nào chưa có khoa`}
          options={available.map((m) => ({ id: m.staffId, label: m.fullName }))}
          value={null}
          disabled={busy || available.length === 0}
          onSelect={(o) => run(() => adminApi.addDepartmentMember(departmentId, kind, String(o.id)))}
        />
        {current.length === 0 ? <Text style={styles.secondary}>Chưa có {text.one} nào</Text> : null}
        {current.map((m) => {
          const isHead = headId(kind) === m.staffId;
          return (
            <View key={m.staffId} style={styles.memberRow}>
              <View style={styles.flex}>
                <Text style={styles.text}>
                  {m.fullName}
                  {isHead ? ` (${text.head.toLowerCase()})` : ''}
                </Text>
                {m.phoneNumber ? <Text style={styles.secondary}>{m.phoneNumber}</Text> : null}
              </View>
              <View style={styles.formActions}>
                {!isHead ? (
                  <Button
                    title={`Đặt làm ${text.head.toLowerCase()}`}
                    size="sm"
                    variant="outline"
                    disabled={busy}
                    onPress={() => makeHead(kind, m.staffId)}
                  />
                ) : null}
                <Button title="Gỡ" size="sm" variant="ghost" disabled={busy} onPress={() => remove(kind, m)} />
              </View>
            </View>
          );
        })}
      </Card>
    );
  };

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>{department?.departmentName ?? 'Khoa'}</Text>
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {loading && !department ? (
            <ActivityIndicator color={colors.primary} style={styles.loading} />
          ) : department ? (
            <>
              <Card style={styles.card}>
                <Text style={styles.text}>Trưởng khoa: {department.headDoctorName ?? 'Chưa có'}</Text>
                <Text style={styles.text}>Điều dưỡng trưởng: {department.headNurseName ?? 'Chưa có'}</Text>
                {!department.description ? (
                  <Text style={styles.secondary}>
                    Khoa chưa có mô tả; hãy thêm mô tả trước khi đặt trưởng khoa.
                  </Text>
                ) : null}
              </Card>
              {renderSection('doctors')}
              {renderSection('nurses')}
            </>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};
