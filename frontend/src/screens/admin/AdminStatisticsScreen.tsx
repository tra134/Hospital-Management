import React, { useEffect, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, ActivityIndicator } from 'react-native';
import { colors, spacing, typography, borderRadius } from '../../theme';
import { Card } from '../../components/common/Card';
import { SelectSheet, SelectOption } from '../../components/common/SelectSheet';
import { ApiError, bookingApi, statisticsApi } from '../../services/api';
import type { DataPoint, DepartmentTotalStatistics, TotalStatistics } from '../../types';

const ALL_DEPARTMENTS = 0;

const rangeOptions: SelectOption[] = [
  { id: 7, label: '7 ngày gần nhất' },
  { id: 30, label: '30 ngày gần nhất' },
  { id: 90, label: '90 ngày gần nhất' },
];

const toApiDate = (date: Date) => {
  const pad = (n: number) => String(n).padStart(2, '0');
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
};

/** Revenue arrives in thousands of VND. */
const formatRevenue = (thousands: number) => `${(thousands * 1000).toLocaleString('vi-VN')} đ`;

const errorMessage = (e: unknown) => (e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');

const BarList: React.FC<{ points: DataPoint[]; format?: (value: number) => string }> = ({
  points,
  format = (value) => value.toLocaleString('vi-VN'),
}) => {
  if (points.length === 0) return <Text style={styles.secondary}>Không có dữ liệu</Text>;
  const max = Math.max(...points.map((p) => p.value), 1);
  return (
    <View>
      {points.map((p, i) => (
        <View key={`${i}-${p.label}`} style={styles.barRow}>
          <Text style={styles.barLabel}>{p.label}</Text>
          <View style={styles.barTrack}>
            <View style={[styles.barFill, { width: `${(p.value / max) * 100}%` }]} />
          </View>
          <Text style={styles.barValue}>{format(p.value)}</Text>
        </View>
      ))}
    </View>
  );
};

const Total: React.FC<{ label: string; value: number }> = ({ label, value }) => (
  <View style={styles.total}>
    <Text style={styles.totalValue}>{value.toLocaleString('vi-VN')}</Text>
    <Text style={styles.secondary}>{label}</Text>
  </View>
);

export const AdminStatisticsScreen: React.FC = () => {
  const [departments, setDepartments] = useState<SelectOption[]>([]);
  const [departmentId, setDepartmentId] = useState(ALL_DEPARTMENTS);
  const [days, setDays] = useState(7);

  const [total, setTotal] = useState<TotalStatistics | null>(null);
  const [departmentTotal, setDepartmentTotal] = useState<DepartmentTotalStatistics | null>(null);
  const [revenue, setRevenue] = useState<DataPoint[]>([]);
  const [bookings, setBookings] = useState<DataPoint[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    bookingApi
      .departments()
      .then((response) => {
        if (!response.success) return;
        setDepartments([
          { id: ALL_DEPARTMENTS, label: 'Toàn bệnh viện' },
          ...(response.data ?? []).map((d) => ({ id: d.departmentId, label: d.departmentName })),
        ]);
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    let active = true;
    const end = new Date();
    const start = new Date(end);
    start.setDate(end.getDate() - (days - 1));
    const startDate = toApiDate(start);
    const endDate = toApiDate(end);

    (async () => {
      setLoading(true);
      setError('');
      try {
        if (departmentId === ALL_DEPARTMENTS) {
          const [t, r, b] = await Promise.all([
            statisticsApi.total(),
            statisticsApi.revenue(startDate, endDate),
            statisticsApi.booking(startDate, endDate),
          ]);
          if (!active) return;
          const failed = [t, r, b].find((x) => !x.success);
          if (failed) throw new ApiError(failed.message);
          setTotal(t.data);
          setDepartmentTotal(null);
          setRevenue(r.data.dataPoints.map((p) => ({ label: p.label, value: p.total })));
          setBookings(b.data.dataPoints);
        } else {
          const [t, r, b] = await Promise.all([
            statisticsApi.byDepartment(departmentId),
            statisticsApi.revenueByDepartment(departmentId, startDate, endDate),
            statisticsApi.bookingByDepartment(departmentId, startDate, endDate),
          ]);
          if (!active) return;
          const failed = [t, r, b].find((x) => !x.success);
          if (failed) throw new ApiError(failed.message);
          setTotal(null);
          setDepartmentTotal(t.data);
          setRevenue(r.data.dataPoints.map((p) => ({ label: p.label, value: p.total })));
          setBookings(b.data.dataPoints);
        }
      } catch (e) {
        if (active) setError(errorMessage(e));
      } finally {
        if (active) setLoading(false);
      }
    })();
    return () => {
      active = false;
    };
  }, [departmentId, days]);

  const totalRevenue = revenue.reduce((sum, p) => sum + p.value, 0);
  const totalBookings = bookings.reduce((sum, p) => sum + p.value, 0);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Thống kê</Text>

          <View style={styles.filters}>
            <SelectSheet
              label="Khoa"
              title="Chọn khoa"
              searchPlaceholder="Tìm khoa"
              options={departments}
              value={departmentId}
              displayValue="Toàn bệnh viện"
              onSelect={(o) => setDepartmentId(Number(o.id))}
              containerStyle={styles.filter}
            />
            <SelectSheet
              label="Khoảng thời gian"
              options={rangeOptions}
              value={days}
              onSelect={(o) => setDays(Number(o.id))}
              containerStyle={styles.filter}
            />
          </View>

          {loading ? <ActivityIndicator color={colors.primary} style={styles.loading} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}

          {!loading && !error ? (
            <>
              {total ? (
                <>
                  <Card style={styles.card}>
                    <View style={styles.totals}>
                      <Total label="Bệnh nhân" value={total.totalPatients} />
                      <Total label="Khoa" value={total.totalDepartments} />
                    </View>
                  </Card>
                  <Card style={styles.card}>
                    <Text style={styles.title}>Khoa có nhiều lượt đặt khám</Text>
                    <BarList
                      points={total.topDepartments.map((d) => ({
                        label: d.departmentName,
                        value: d.totalBookings,
                      }))}
                    />
                  </Card>
                  <Card style={styles.card}>
                    <Text style={styles.title}>Phương thức thanh toán</Text>
                    <BarList points={total.paymentMethodStatistics} />
                  </Card>
                </>
              ) : null}

              {departmentTotal ? (
                <>
                  <Card style={styles.card}>
                    <View style={styles.totals}>
                      <Total label="Bệnh nhân" value={departmentTotal.totalPatients} />
                      <Total label="Bác sĩ" value={departmentTotal.totalDoctors} />
                      <Total label="Điều dưỡng" value={departmentTotal.totalNurses} />
                    </View>
                  </Card>
                  <Card style={styles.card}>
                    <Text style={styles.title}>Bác sĩ có đánh giá cao (số lượt đặt khám)</Text>
                    <BarList
                      points={departmentTotal.topDoctors.map((d) => ({
                        label: d.doctorName,
                        value: d.totalBookings,
                      }))}
                    />
                  </Card>
                </>
              ) : null}

              <Card style={styles.card}>
                <Text style={styles.title}>Doanh thu</Text>
                <Text style={styles.summary}>Tổng: {formatRevenue(totalRevenue)}</Text>
                <BarList points={revenue} format={formatRevenue} />
              </Card>

              <Card style={styles.card}>
                <Text style={styles.title}>Lượt đặt khám</Text>
                <Text style={styles.summary}>Tổng: {totalBookings.toLocaleString('vi-VN')}</Text>
                <BarList points={bookings} />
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
  heading: { ...typography.h2, color: colors.text, marginBottom: spacing.md },
  filters: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.md, marginBottom: spacing.md },
  filter: { flexGrow: 1, flexBasis: 240 },
  loading: { marginVertical: spacing.lg },
  card: { marginBottom: spacing.md },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  summary: { ...typography.body, color: colors.primary, marginBottom: spacing.sm },
  totals: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.lg },
  total: { minWidth: 100 },
  totalValue: { ...typography.h2, color: colors.primary },
  barRow: { flexDirection: 'row', alignItems: 'center', paddingVertical: spacing.xs, gap: spacing.sm },
  barLabel: { ...typography.bodySmall, color: colors.text, width: 120 },
  barTrack: {
    flex: 1,
    height: 12,
    backgroundColor: colors.surfaceAlt,
    borderRadius: borderRadius.sm,
    overflow: 'hidden',
  },
  barFill: { height: '100%', backgroundColor: colors.primaryLight },
  barValue: { ...typography.bodySmall, color: colors.textSecondary, minWidth: 90, textAlign: 'right' },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
