import React, { useEffect, useState } from 'react';
import { ActivityIndicator, Text, View } from 'react-native';
import { colors } from '../../../theme';
import { transferApi } from '../../../services/staffApi';
import { TRANSFER_STATE_LABELS, errorText, formatDay, unwrap } from '../../../utils/staff';
import type { DepartmentTransfer } from '../../../types/staff';
import { staffStyles as s } from '../styles';

/** One transfer as a short block: route, state, reason and the answer. */
export const TransferItem: React.FC<{ transfer: DepartmentTransfer }> = ({ transfer: t }) => (
  <View style={s.item}>
    <Text style={s.title}>
      {t.fromDepartmentName ?? '-'} → {t.toDepartmentName ?? '-'}
    </Text>
    <Text style={s.strong}>{TRANSFER_STATE_LABELS[t.state]}</Text>
    {t.patientName ? <Text style={s.secondary}>Bệnh nhân: {t.patientName} · Mã nhập viện: {t.hospitalAdmissionCode}</Text> : null}
    <Text style={s.secondary}>
      Gửi {formatDay(t.requestedAt)}
      {t.requestedByName ? ` bởi ${t.requestedByName}` : ''}
    </Text>
    {t.reason ? <Text style={s.text}>Lý do: {t.reason}</Text> : null}
    {t.state === 'REJECTED' && t.rejectReason ? <Text style={s.error}>Lý do từ chối: {t.rejectReason}</Text> : null}
    {t.state === 'ACCEPTED' ? (
      <Text style={s.secondary}>
        Phòng {t.toRoomName ?? '-'} · Bác sĩ {t.toDoctorName ?? '-'} · Ngày chuyển {formatDay(t.transferDate)}
      </Text>
    ) : null}
  </View>
);

/** Transfer history of one hospital admission (oldest first). */
export const TransferHistory: React.FC<{ hospitalAdmissionId: string; refreshKey?: number }> = ({
  hospitalAdmissionId,
  refreshKey = 0,
}) => {
  const [items, setItems] = useState<DepartmentTransfer[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const data = await unwrap(transferApi.history(hospitalAdmissionId));
        if (active) {
          setItems(data);
          setError('');
        }
      } catch (e) {
        if (active) setError(errorText(e));
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [hospitalAdmissionId, refreshKey]);

  if (loading) return <ActivityIndicator color={colors.primary} />;
  return (
    <View>
      {error ? <Text style={s.error}>{error}</Text> : null}
      {!error && items.length === 0 ? <Text style={s.secondary}>Chưa có lần chuyển khoa nào.</Text> : null}
      {items.map((t) => (
        <TransferItem key={t.departmentTransferId} transfer={t} />
      ))}
    </View>
  );
};
