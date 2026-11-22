import React, { useEffect, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
} from 'react-native';
import { useNavigation, useRoute, type RouteProp } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ApiError, bookingApi } from '../../services/api';
import type { DoctorItem, RootNavigation, RootStackParamList } from '../../types';

export const DoctorListScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { departmentId, departmentName } =
    useRoute<RouteProp<RootStackParamList, 'DoctorList'>>().params;
  const [doctors, setDoctors] = useState<DoctorItem[]>([]);
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      setLoading(true);
      try {
        const response = await bookingApi.doctors(departmentId, page, 10);
        if (!active) return;
        if (response.success) {
          setDoctors(response.data?.items ?? []);
          setTotalPages(response.data?.totalPages ?? 1);
          setError('');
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
  }, [departmentId, page]);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>{departmentName}</Text>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {!loading && !error && doctors.length === 0 ? (
            <Text style={styles.text}>Chưa có bác sĩ nào có lịch khám</Text>
          ) : null}
          {doctors.map((doctor) => (
            <TouchableOpacity
              key={doctor.doctorId}
              activeOpacity={0.7}
              onPress={() => navigation.navigate('DoctorSchedule', { doctor })}
            >
              <Card style={styles.card}>
                <Text style={styles.title}>BS. {doctor.doctorName}</Text>
                {doctor.degree ? <Text style={styles.secondary}>{doctor.degree}</Text> : null}
                <Text style={styles.price}>{doctor.price.toLocaleString('vi-VN')} đ</Text>
                <Text style={styles.secondary}>
                  Đánh giá: {doctor.rating} ({doctor.totalRating} lượt)
                </Text>
              </Card>
            </TouchableOpacity>
          ))}
          {totalPages > 1 ? (
            <View style={styles.pagination}>
              <Button
                title="Trang trước"
                variant="outline"
                size="sm"
                disabled={loading || page <= 1}
                onPress={() => setPage(page - 1)}
              />
              <Text style={styles.text}>
                {page}/{totalPages}
              </Text>
              <Button
                title="Trang sau"
                variant="outline"
                size="sm"
                disabled={loading || page >= totalPages}
                onPress={() => setPage(page + 1)}
              />
            </View>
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
  heading: { ...typography.h2, color: colors.text, marginBottom: spacing.md },
  card: { marginBottom: spacing.md },
  title: { ...typography.h3, color: colors.text },
  price: { ...typography.button, color: colors.primary, marginTop: spacing.xs },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  pagination: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: spacing.sm,
  },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
