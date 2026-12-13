import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { SelectSheet, SelectOption } from '../../components/common/SelectSheet';
import { adminApi, bookingApi, unwrap } from '../../services/api';
import { ADMIN_PAGE_SIZE, formatMoney, optionsOf, serviceTypeLabels } from '../../utils/admin';
import { confirmAction } from '../../utils/confirm';
import { parseNumber, validateNumber, validateRequired } from '../../utils/validation';
import type { AdminService, ServiceType } from '../../types';
import { Pagination, SearchBar, adminStyles as styles, useAdminList } from './adminShared';

const ALL = 'ALL';
const serviceTypeOptions = optionsOf(serviceTypeLabels);

interface Editing {
  /** Set when editing: only the price can change. */
  service?: AdminService;
  serviceName: string;
  price: string;
  serviceType: ServiceType;
  departmentId: number | null;
}

const emptyErrors = { serviceName: '', price: '', departmentId: '' };

/**
 * Medical services: GET /admin/services/filtered, POST /admin/services,
 * PUT /admin/services/{id} (price), DELETE /admin/services/{id}, PUT .../restore.
 */
export const AdminServicesScreen: React.FC = () => {
  const [search, setSearch] = useState('');
  const [serviceType, setServiceType] = useState<ServiceType | typeof ALL>(ALL);
  const [departments, setDepartments] = useState<SelectOption[]>([]);
  const [editing, setEditing] = useState<Editing | null>(null);
  const [errors, setErrors] = useState(emptyErrors);

  const list = useAdminList(`${search}|${serviceType}`, (page) =>
    adminApi.services(
      { search, page, limit: ADMIN_PAGE_SIZE },
      serviceType === ALL ? undefined : [serviceType]
    )
  );

  useEffect(() => {
    bookingApi
      .departments()
      .then((r) => setDepartments(unwrap(r).map((d) => ({ id: d.departmentId, label: d.departmentName }))))
      .catch(() => {});
  }, []);

  const startEdit = (s?: AdminService) => {
    setErrors(emptyErrors);
    setEditing(
      s
        ? { service: s, serviceName: s.serviceName, price: String(s.price), serviceType: s.serviceType, departmentId: null }
        : { serviceName: '', price: '', serviceType: 'MedicalExamination', departmentId: null }
    );
  };

  const save = async () => {
    if (!editing) return;
    const { service } = editing;
    const next = service
      ? // UpdateServiceRequest: price > 0.
        { ...emptyErrors, price: validateNumber(editing.price, { min: 0, exclusive: true }, 'Giá') }
      : {
          serviceName: validateRequired(editing.serviceName, 'Vui lòng nhập tên dịch vụ'),
          // CreateServicesRequest: price >= 0, department required.
          price: validateNumber(editing.price, { min: 0 }, 'Giá'),
          departmentId: editing.departmentId === null ? 'Vui lòng chọn khoa' : '',
        };
    setErrors(next);
    if (Object.values(next).some(Boolean)) return;
    const price = parseNumber(editing.price) as number;
    const ok = await list.run(() =>
      service
        ? adminApi.updateServicePrice(service.serviceId, price)
        : adminApi.createService({
            serviceName: editing.serviceName.trim(),
            price,
            serviceType: editing.serviceType,
            departmentId: editing.departmentId as number,
          })
    );
    if (ok) setEditing(null);
  };

  const remove = (s: AdminService) =>
    confirmAction('Ngừng dịch vụ', `Ngừng cung cấp ${s.serviceName}?`, () =>
      list.run(() => adminApi.deleteService(s.serviceId))
    );

  const restore = (s: AdminService) =>
    confirmAction('Khôi phục dịch vụ', `Khôi phục ${s.serviceName}?`, () =>
      list.run(() => adminApi.restoreService(s.serviceId))
    );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Quản lý dịch vụ</Text>
          <SearchBar placeholder="Tìm theo tên dịch vụ hoặc khoa" onSearch={setSearch} />
          <View style={styles.filters}>
            <SelectSheet
              label="Loại dịch vụ"
              options={[{ id: ALL, label: 'Khám bệnh và xét nghiệm' }, ...serviceTypeOptions]}
              value={serviceType}
              onSelect={(o) => setServiceType(o.id as ServiceType | typeof ALL)}
              containerStyle={styles.filter}
            />
          </View>

          {editing ? (
            <Card style={styles.card}>
              <Text style={styles.formTitle}>
                {editing.service ? `Sửa giá: ${editing.service.serviceName}` : 'Thêm dịch vụ'}
              </Text>
              {!editing.service ? (
                <>
                  <Input
                    label="Tên dịch vụ"
                    value={editing.serviceName}
                    onChangeText={(serviceName) => setEditing({ ...editing, serviceName })}
                    error={errors.serviceName}
                  />
                  <SelectSheet
                    label="Loại dịch vụ"
                    options={serviceTypeOptions}
                    value={editing.serviceType}
                    onSelect={(o) => setEditing({ ...editing, serviceType: o.id as ServiceType })}
                  />
                  <SelectSheet
                    label="Khoa"
                    searchPlaceholder="Tìm khoa"
                    options={departments}
                    value={editing.departmentId}
                    onSelect={(o) => setEditing({ ...editing, departmentId: Number(o.id) })}
                    error={errors.departmentId}
                  />
                </>
              ) : null}
              <Input
                label="Giá (đồng)"
                value={editing.price}
                onChangeText={(price) => setEditing({ ...editing, price })}
                keyboardType="decimal-pad"
                error={errors.price}
              />
              <View style={styles.formActions}>
                <Button title="Lưu" onPress={save} loading={list.busy} />
                <Button title="Huỷ" variant="outline" onPress={() => setEditing(null)} />
              </View>
            </Card>
          ) : (
            <View style={styles.addRow}>
              <Button title="Thêm dịch vụ" onPress={() => startEdit()} />
            </View>
          )}

          <Text style={[styles.secondary, styles.card]}>
            Máy chủ không trả về trạng thái ngừng của dịch vụ, nên cả hai thao tác Ngừng và Khôi phục đều hiển thị.
          </Text>
          {list.error ? <Text style={styles.error}>{list.error}</Text> : null}
          {list.loading ? (
            <ActivityIndicator color={colors.primary} style={styles.loading} />
          ) : list.items.length === 0 ? (
            <Text style={styles.secondary}>Không có dịch vụ phù hợp</Text>
          ) : (
            list.items.map((s) => (
              <Card key={s.serviceId} style={styles.card}>
                <Text style={styles.title}>{s.serviceName}</Text>
                <Text style={styles.text}>
                  {serviceTypeLabels[s.serviceType] ?? s.serviceType}
                  {s.departmentName ? ` · ${s.departmentName}` : ''}
                </Text>
                <Text style={styles.text}>Giá: {formatMoney(s.price)}</Text>
                <View style={styles.actions}>
                  <Button title="Sửa giá" size="sm" variant="outline" disabled={list.busy} onPress={() => startEdit(s)} />
                  <Button title="Ngừng" size="sm" variant="outline" disabled={list.busy} onPress={() => remove(s)} />
                  <Button title="Khôi phục" size="sm" variant="ghost" disabled={list.busy} onPress={() => restore(s)} />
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
