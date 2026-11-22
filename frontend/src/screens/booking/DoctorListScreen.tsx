import React, { useEffect, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
  Image,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { useNavigation, useRoute, type RouteProp } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ApiError, bookingApi } from '../../services/api';
import type { DoctorItem, RootNavigation, RootStackParamList } from '../../types';

// Backend enum com.Hospital.api.modules.staff.constant.Degree: BS, ThS, TS, PGS, GS.
const DEGREE_PREFIX: Record<string, string> = {
  BS: 'BS.',
  ThS: 'ThS. BS.',
  TS: 'TS. BS.',
  PGS: 'PGS. TS. BS.',
  GS: 'GS. TS. BS.',
};

export const doctorDisplayName = (doctor: Pick<DoctorItem, 'doctorName' | 'degree'>) =>
  `${(doctor.degree && DEGREE_PREFIX[doctor.degree]) || 'BS.'} ${doctor.doctorName}`;

export const formatMoney = (value: number) => `${value.toLocaleString('vi-VN')} đ`;

const WEEKDAYS = ['CN', 'T2', 'T3', 'T4', 'T5', 'T6', 'T7'];

/** "2025-06-12" -> { weekday: "T5", dayMonth: "12/06", full: "12/06/2025" } (local date, no TZ shift). */
export const describeDate = (value: string) => {
  const [year, month, day] = value.split('-').map(Number);
  if (!year || !month || !day) return { weekday: '', dayMonth: value, full: value };
  const pad = (n: number) => String(n).padStart(2, '0');
  const weekday = WEEKDAYS[new Date(year, month - 1, day).getDay()];
  return {
    weekday,
    dayMonth: `${pad(day)}/${pad(month)}`,
    full: `${pad(day)}/${pad(month)}/${year}`,
  };
};

/** Earliest schedule date that still has a free slot. */
export const nextAvailableDate = (doctor: DoctorItem): string | null => {
  const dates = doctor.doctorSchedules
    .filter((s) => s.timeSlots.some((slot) => slot.currentSlot < slot.maxSlot))
    .map((s) => s.date)
    .sort();
  return dates[0] ?? null;
};

export const DoctorAvatar: React.FC<{ uri: string | null; size?: number }> = ({
  uri,
  size = 64,
}) => {
  const [failed, setFailed] = useState(false);
  useEffect(() => setFailed(false), [uri]);
  const shape = { width: size, height: size, borderRadius: size / 2 };
  if (!uri || failed) {
    return (
      <View style={[styles.avatarFallback, shape]}>
        <Ionicons name="person" size={size * 0.55} color={colors.primary} />
      </View>
    );
  }
  return <Image source={{ uri }} style={shape} onError={() => setFailed(true)} />;
};

export const RatingStars: React.FC<{ rating: number; total: number }> = ({ rating, total }) => {
  const value = Math.max(0, Math.min(5, rating || 0));
  return (
    <View style={styles.ratingRow}>
      {[1, 2, 3, 4, 5].map((i) => (
        <Ionicons
          key={i}
          name={value >= i ? 'star' : value >= i - 0.5 ? 'star-half' : 'star-outline'}
          size={14}
          color={colors.warning}
        />
      ))}
      <Text style={styles.ratingText}>
        {value.toFixed(1)} ({total} đánh giá)
      </Text>
    </View>
  );
};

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
          {doctors.map((doctor) => {
            const next = nextAvailableDate(doctor);
            const nextInfo = next ? describeDate(next) : null;
            const open = () => navigation.navigate('DoctorSchedule', { doctor });
            return (
              <TouchableOpacity key={doctor.doctorId} activeOpacity={0.7} onPress={open}>
                <Card style={styles.card}>
                  <View style={styles.cardRow}>
                    <DoctorAvatar uri={doctor.avatar} />
                    <View style={styles.info}>
                      <Text style={styles.title}>{doctorDisplayName(doctor)}</Text>
                      <View style={styles.metaRow}>
                        <Ionicons name="medkit-outline" size={14} color={colors.textSecondary} />
                        <Text style={styles.secondary}>
                          {doctor.departmentName || departmentName}
                        </Text>
                      </View>
                      <RatingStars rating={doctor.rating} total={doctor.totalRating} />
                      <View style={styles.metaRow}>
                        <Ionicons name="calendar-outline" size={14} color={colors.textSecondary} />
                        <Text style={styles.secondary}>
                          {nextInfo
                            ? `Lịch gần nhất: ${nextInfo.weekday}, ${nextInfo.full}`
                            : 'Đã kín lịch'}
                        </Text>
                      </View>
                    </View>
                  </View>
                  <View style={styles.footer}>
                    <Text style={styles.price}>{formatMoney(doctor.price)}</Text>
                    <Button title="Đặt lịch" size="sm" onPress={open} />
                  </View>
                </Card>
              </TouchableOpacity>
            );
          })}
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
  cardRow: { flexDirection: 'row', alignItems: 'flex-start' },
  info: { flex: 1, marginLeft: spacing.md, gap: spacing.xs },
  metaRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.xs },
  avatarFallback: {
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 1,
    borderColor: colors.border,
  },
  ratingRow: { flexDirection: 'row', alignItems: 'center', gap: 2 },
  ratingText: { ...typography.caption, color: colors.textSecondary, marginLeft: spacing.xs },
  footer: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: spacing.md,
    paddingTop: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.borderLight,
  },
  title: { ...typography.h3, color: colors.text },
  price: { ...typography.button, color: colors.primary },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary, flexShrink: 1 },
  pagination: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    marginTop: spacing.sm,
  },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
