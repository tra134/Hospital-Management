import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, ActivityIndicator } from 'react-native';
import { RouteProp, useRoute } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { ApiError, recordApi } from '../../services/api';
import type { MedicalRecordDetail, RootStackParamList } from '../../types';

const formatDate = (value: string) => {
  const [year, month, day] = value.split('-');
  return year && month && day ? `${day}/${month}/${year}` : value;
};

const Field: React.FC<{ label: string; value: string }> = ({ label, value }) => (
  <View style={styles.field}>
    <Text style={styles.label}>{label}</Text>
    <Text style={styles.text}>{value}</Text>
  </View>
);

export const MedicalRecordDetailScreen: React.FC = () => {
  const route = useRoute<RouteProp<RootStackParamList, 'MedicalRecordDetail'>>();
  const { medicalRecordId } = route.params;
  const [record, setRecord] = useState<MedicalRecordDetail | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const response = await recordApi.detail(medicalRecordId);
        if (!active) return;
        if (response.success && response.data) {
          setRecord(response.data);
        } else {
          setError(response.message);
        }
      } catch (e) {
        if (active) setError(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [medicalRecordId]);

  const items = record?.prescriptionItems ?? [];

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {record ? (
            <>
              <Card style={styles.card}>
                <Field label="Bệnh nhân" value={record.patientProfile.fullName} />
                <Field label="Mã đặt khám" value={record.bookingCode} />
                <Field label="Ngày khám" value={formatDate(record.date)} />
                <Field label="Khoa" value={record.departmentName} />
                <Field label="Bác sĩ" value={record.doctorName} />
                <Field label="Triệu chứng" value={record.symptom ?? 'Chưa có'} />
                <Field label="Chẩn đoán" value={record.diagnosis ?? 'Chưa có'} />
                {record.icd10Code ? (
                  <>
                    <Field label="Mã ICD-10" value={`${record.icd10Code} – ${record.icd10Name ?? ''}`} />
                    <Field label="Nhóm bệnh" value={record.icd10Group ?? 'Chưa có'} />
                  </>
                ) : null}
                <Field
                  label="Ngày tái khám"
                  value={record.reExaminationDate ? formatDate(record.reExaminationDate) : 'Không có'}
                />
              </Card>
              <Card>
                <Text style={styles.title}>Đơn thuốc</Text>
                {items.length === 0 ? (
                  <Text style={styles.text}>Không có đơn thuốc</Text>
                ) : (
                  items.map((item) => (
                    <View key={item.prescriptionItemId} style={styles.row}>
                      <Text style={styles.name}>{item.medicineName ?? 'Chưa có'}</Text>
                      <Text style={styles.text}>Số lượng: {item.quantity}</Text>
                      <Text style={styles.secondary}>{item.dosageInstruction ?? 'Chưa có'}</Text>
                      <Text style={styles.text}>{item.total.toLocaleString('vi-VN') + ' đ'}</Text>
                    </View>
                  ))
                )}
              </Card>
            </>
          ) : null}
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  card: { marginBottom: spacing.md },
  field: { marginBottom: spacing.sm },
  label: { ...typography.bodySmall, color: colors.textSecondary },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  name: { ...typography.button, color: colors.text },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  row: { paddingVertical: spacing.sm, borderTopWidth: 1, borderTopColor: colors.border },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
