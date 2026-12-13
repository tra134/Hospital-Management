import React, { useState } from 'react';
import { View, Text, ScrollView, ActivityIndicator } from 'react-native';
import { colors } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { SelectSheet } from '../../components/common/SelectSheet';
import { adminApi } from '../../services/api';
import { ADMIN_PAGE_SIZE, formatMoney, medicineUnitLabels, optionsOf } from '../../utils/admin';
import { confirmAction } from '../../utils/confirm';
import { parseNumber, validateNumber, validateRequired } from '../../utils/validation';
import type { AdminMedicine, MedicineUnit } from '../../types';
import { DeletedBadge, Pagination, SearchBar, adminStyles as styles, useAdminList } from './adminShared';

const unitOptions = optionsOf(medicineUnitLabels);

interface Editing {
  medicineId?: number;
  medicineName: string;
  price: string;
  quantity: string;
  unit: MedicineUnit;
}

const emptyErrors = { medicineName: '', price: '', quantity: '' };

/** Medicines: GET /admin/medicines/filtered, POST /admin/medicines, PUT /admin/medicines/{id}, DELETE, PUT .../restore. */
export const AdminMedicinesScreen: React.FC = () => {
  const [search, setSearch] = useState('');
  const [editing, setEditing] = useState<Editing | null>(null);
  const [errors, setErrors] = useState(emptyErrors);

  const list = useAdminList(search, (page) => adminApi.medicines({ search, page, limit: ADMIN_PAGE_SIZE }));

  const startEdit = (m?: AdminMedicine) => {
    setErrors(emptyErrors);
    setEditing(
      m
        ? {
            medicineId: m.medicineId,
            medicineName: m.medicineName,
            price: String(m.price),
            quantity: String(m.quantity),
            unit: m.unit,
          }
        : { medicineName: '', price: '', quantity: '', unit: 'BOX' }
    );
  };

  const save = async () => {
    if (!editing) return;
    // CreateMedicineRequest: name required, price >= 0, quantity >= 0 (integer).
    const next = {
      medicineName: validateRequired(editing.medicineName, 'Vui lòng nhập tên thuốc'),
      price: validateNumber(editing.price, { min: 0 }, 'Giá'),
      quantity: validateNumber(editing.quantity, { min: 0, integer: true }, 'Số lượng'),
    };
    setErrors(next);
    if (Object.values(next).some(Boolean)) return;
    const form = {
      medicineName: editing.medicineName.trim(),
      price: parseNumber(editing.price) as number,
      quantity: parseNumber(editing.quantity) as number,
      unit: editing.unit,
    };
    const ok = await list.run(() =>
      editing.medicineId === undefined
        ? adminApi.createMedicine(form)
        : adminApi.updateMedicine(editing.medicineId, form)
    );
    if (ok) setEditing(null);
  };

  const toggle = (m: AdminMedicine) =>
    confirmAction(
      m.deleted ? 'Khôi phục thuốc' : 'Xoá thuốc',
      m.deleted ? `Khôi phục ${m.medicineName}?` : `Xoá ${m.medicineName}?`,
      () =>
        list.run(() => (m.deleted ? adminApi.restoreMedicine(m.medicineId) : adminApi.deleteMedicine(m.medicineId)))
    );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Quản lý thuốc</Text>
          <SearchBar placeholder="Tìm theo tên thuốc" onSearch={setSearch} />

          {editing ? (
            <Card style={styles.card}>
              <Text style={styles.formTitle}>{editing.medicineId === undefined ? 'Thêm thuốc' : 'Sửa thuốc'}</Text>
              <Input
                label="Tên thuốc"
                value={editing.medicineName}
                onChangeText={(medicineName) => setEditing({ ...editing, medicineName })}
                error={errors.medicineName}
              />
              <Input
                label="Giá (đồng)"
                value={editing.price}
                onChangeText={(price) => setEditing({ ...editing, price })}
                keyboardType="decimal-pad"
                error={errors.price}
              />
              <Input
                label="Số lượng tồn"
                value={editing.quantity}
                onChangeText={(quantity) => setEditing({ ...editing, quantity })}
                keyboardType="number-pad"
                error={errors.quantity}
              />
              <SelectSheet
                label="Đơn vị"
                options={unitOptions}
                value={editing.unit}
                onSelect={(o) => setEditing({ ...editing, unit: o.id as MedicineUnit })}
              />
              <View style={styles.formActions}>
                <Button title="Lưu" onPress={save} loading={list.busy} />
                <Button title="Huỷ" variant="outline" onPress={() => setEditing(null)} />
              </View>
            </Card>
          ) : (
            <View style={styles.addRow}>
              <Button title="Thêm thuốc" onPress={() => startEdit()} />
            </View>
          )}

          {list.error ? <Text style={styles.error}>{list.error}</Text> : null}
          {list.loading ? (
            <ActivityIndicator color={colors.primary} style={styles.loading} />
          ) : list.items.length === 0 ? (
            <Text style={styles.secondary}>Không có thuốc phù hợp</Text>
          ) : (
            list.items.map((m) => (
              <Card key={m.medicineId} style={styles.card}>
                <View style={styles.rowBetween}>
                  <Text style={styles.title}>{m.medicineName}</Text>
                  <DeletedBadge deleted={m.deleted} />
                </View>
                <Text style={styles.text}>
                  {formatMoney(m.price)} / {medicineUnitLabels[m.unit] ?? m.unit} · Tồn kho: {m.quantity}
                </Text>
                <View style={styles.actions}>
                  {!m.deleted ? (
                    <Button title="Sửa" size="sm" variant="outline" disabled={list.busy} onPress={() => startEdit(m)} />
                  ) : null}
                  <Button
                    title={m.deleted ? 'Khôi phục' : 'Xoá'}
                    size="sm"
                    variant={m.deleted ? 'primary' : 'outline'}
                    disabled={list.busy}
                    onPress={() => toggle(m)}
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
