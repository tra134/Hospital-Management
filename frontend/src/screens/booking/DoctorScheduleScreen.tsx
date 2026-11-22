import React, { useCallback, useMemo, useRef, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
  ViewStyle,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import {
  useFocusEffect,
  useNavigation,
  useRoute,
  type RouteProp,
} from '@react-navigation/native';
import { colors, spacing, typography, borderRadius } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';
import { ApiError, patientApi } from '../../services/api';
import type {
  BookingSummary,
  DoctorScheduleItem,
  PatientProfile,
  RootNavigation,
  RootStackParamList,
  TimeSlotItem,
} from '../../types';
import {
  DoctorAvatar,
  RatingStars,
  describeDate,
  doctorDisplayName,
  formatMoney,
} from './DoctorListScreen';

const formatDate = (value: string) => {
  const [year, month, day] = value.split('-');
  return year && month && day ? `${day}/${month}/${year}` : value;
};

const SESSION_LABELS: Record<DoctorScheduleItem['scheduleSession'], string> = {
  MORNING: 'Sáng',
  AFTERNOON: 'Chiều',
  EVENING: 'Tối',
  NIGHT: 'Đêm',
};

// Backend returns sessions alphabetically; show them in the order of the day.
const SESSION_ORDER: Record<DoctorScheduleItem['scheduleSession'], number> = {
  MORNING: 0,
  AFTERNOON: 1,
  EVENING: 2,
  NIGHT: 3,
};

// Same table as the legacy app (TheDuckHospital utils/timeSlotUtils): the backend creates
// timeId 0-3 for MORNING and 4-7 for AFTERNOON schedules.
const TIME_SLOT_LABELS = [
  '07:00 - 08:00',
  '08:00 - 09:00',
  '09:00 - 10:00',
  '10:00 - 11:00',
  '13:00 - 14:00',
  '14:00 - 15:00',
  '15:00 - 16:00',
  '16:00 - 17:00',
];

const timeLabel = (slot: TimeSlotItem) => TIME_SLOT_LABELS[slot.timeId] ?? `Khung ${slot.timeId}`;

const hasFreeSlot = (schedule: DoctorScheduleItem) =>
  schedule.timeSlots.some((slot) => slot.currentSlot < slot.maxSlot);

/**
 * Profile to select after the list (re)loads. `previousIds` is null on the first load.
 * A profile that appeared since the last load was just created from this screen, so it wins;
 * otherwise keep the current choice if it still exists, or take the only profile there is.
 */
const pickProfileId = (
  list: PatientProfile[],
  current: string | null,
  previousIds: Set<string> | null,
): string | null => {
  if (previousIds) {
    const created = list.filter((p) => !previousIds.has(p.patientProfileId));
    if (created.length === 1) return created[0].patientProfileId;
  }
  if (current && list.some((p) => p.patientProfileId === current)) return current;
  return list.length === 1 ? list[0].patientProfileId : null;
};

/** Booking summary card, shared with PaymentScreen. Empty fields show "Chưa chọn". */
export const BookingSummaryCard: React.FC<{ summary: BookingSummary; style?: ViewStyle }> = ({
  summary,
  style,
}) => {
  const rows: [string, string][] = [
    ['Khoa', summary.departmentName],
    ['Bác sĩ', summary.doctorName],
    ['Ngày khám', summary.date],
    ['Giờ khám', summary.time],
    ['Phòng', summary.roomName],
    ['Dịch vụ', summary.serviceName],
    ['Hồ sơ bệnh nhân', summary.patientName],
  ];
  return (
    <Card variant="outlined" style={style}>
      <Text style={styles.summaryTitle}>Thông tin đặt khám</Text>
      {rows.map(([label, value]) => (
        <View key={label} style={styles.summaryRow}>
          <Text style={styles.summaryLabel}>{label}</Text>
          <Text style={[styles.summaryValue, !value && styles.summaryEmpty]}>
            {value || 'Chưa chọn'}
          </Text>
        </View>
      ))}
      <View style={[styles.summaryRow, styles.summaryTotal]}>
        <Text style={styles.summaryLabel}>Giá khám</Text>
        <Text style={styles.price}>{formatMoney(summary.price)}</Text>
      </View>
    </Card>
  );
};

export const DoctorScheduleScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { doctor } = useRoute<RouteProp<RootStackParamList, 'DoctorSchedule'>>().params;
  const [profiles, setProfiles] = useState<PatientProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [timeSlotId, setTimeSlotId] = useState<string | null>(null);
  const [patientProfileId, setPatientProfileId] = useState<string | null>(null);
  // Profile ids from the last successful load, to spot one created via "Thêm hồ sơ".
  const knownProfileIds = useRef<Set<string> | null>(null);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setLoading(true);
        try {
          const response = await patientApi.list();
          if (!active) return;
          if (response.success) {
            const list = response.data ?? [];
            const previousIds = knownProfileIds.current;
            knownProfileIds.current = new Set(list.map((p) => p.patientProfileId));
            setProfiles(list);
            setPatientProfileId((current) => pickProfileId(list, current, previousIds));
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
    }, []),
  );

  const schedulesByDate = useMemo(() => {
    const map = doctor.doctorSchedules.reduce<Record<string, DoctorScheduleItem[]>>(
      (acc, schedule) => {
        (acc[schedule.date] ??= []).push(schedule);
        return acc;
      },
      {},
    );
    Object.values(map).forEach((list) =>
      list.sort((a, b) => SESSION_ORDER[a.scheduleSession] - SESSION_ORDER[b.scheduleSession]),
    );
    return map;
  }, [doctor.doctorSchedules]);

  const dates = useMemo(() => Object.keys(schedulesByDate).sort(), [schedulesByDate]);
  const [selectedDate, setSelectedDate] = useState<string | null>(
    () => dates.find((d) => schedulesByDate[d].some(hasFreeSlot)) ?? dates[0] ?? null,
  );
  const daySchedules = selectedDate ? schedulesByDate[selectedDate] ?? [] : [];

  const selection = useMemo(() => {
    for (const schedule of doctor.doctorSchedules) {
      const slot = schedule.timeSlots.find((s) => s.timeSlotId === timeSlotId);
      if (slot) return { schedule, slot };
    }
    return null;
  }, [doctor.doctorSchedules, timeSlotId]);

  const profile = profiles.find((p) => p.patientProfileId === patientProfileId) ?? null;

  const summary: BookingSummary = {
    departmentName: doctor.departmentName ?? '',
    doctorName: doctorDisplayName(doctor),
    date: selection
      ? `${describeDate(selection.schedule.date).weekday}, ${formatDate(selection.schedule.date)}`
      : '',
    time: selection
      ? `${timeLabel(selection.slot)} (${SESSION_LABELS[selection.schedule.scheduleSession]})`
      : '',
    roomName: selection ? selection.schedule.roomName : '',
    serviceName: selection ? selection.schedule.serviceName : '',
    patientName: profile ? profile.fullName : '',
    price: doctor.price,
  };

  const missing = [
    !timeSlotId ? 'Vui lòng chọn khung giờ' : '',
    !patientProfileId ? 'Vui lòng chọn hồ sơ bệnh nhân' : '',
  ].filter(Boolean);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Card style={styles.card}>
            <View style={styles.doctorRow}>
              <DoctorAvatar uri={doctor.avatar} size={72} />
              <View style={styles.doctorInfo}>
                <Text style={styles.heading}>{doctorDisplayName(doctor)}</Text>
                <Text style={styles.secondary}>{doctor.departmentName}</Text>
                <RatingStars rating={doctor.rating} total={doctor.totalRating} />
                <Text style={styles.price}>{formatMoney(doctor.price)}</Text>
              </View>
            </View>
          </Card>

          <Text style={styles.section}>Chọn ngày khám</Text>
          {dates.length === 0 ? <Text style={styles.text}>Bác sĩ chưa có lịch khám</Text> : null}
          {dates.length > 0 ? (
            <ScrollView
              horizontal
              showsHorizontalScrollIndicator={false}
              contentContainerStyle={styles.dateStrip}
            >
              {dates.map((date) => {
                const info = describeDate(date);
                const selected = date === selectedDate;
                const full = !schedulesByDate[date].some(hasFreeSlot);
                return (
                  <TouchableOpacity
                    key={date}
                    activeOpacity={0.7}
                    style={[
                      styles.dateItem,
                      full && styles.dateItemFull,
                      selected && styles.dateItemSelected,
                    ]}
                    onPress={() => {
                      if (date === selectedDate) return;
                      setSelectedDate(date);
                      setTimeSlotId(null);
                    }}
                  >
                    <Text style={[styles.dateWeekday, selected && styles.dateTextSelected]}>
                      {info.weekday}
                    </Text>
                    <Text style={[styles.dateDay, selected && styles.dateTextSelected]}>
                      {info.dayMonth}
                    </Text>
                    {full ? (
                      <Text style={[styles.dateFull, selected && styles.dateTextSelected]}>
                        Hết chỗ
                      </Text>
                    ) : null}
                  </TouchableOpacity>
                );
              })}
            </ScrollView>
          ) : null}

          {selectedDate ? (
            <>
              <Text style={styles.section}>Chọn giờ khám</Text>
              {daySchedules.map((schedule) => (
                <Card key={schedule.doctorScheduleId} style={styles.card}>
                  <Text style={styles.session}>
                    Buổi {SESSION_LABELS[schedule.scheduleSession].toLowerCase()}
                  </Text>
                  <View style={styles.metaRow}>
                    <Ionicons name="business-outline" size={14} color={colors.textSecondary} />
                    <Text style={styles.secondary}>Phòng {schedule.roomName}</Text>
                  </View>
                  <View style={styles.metaRow}>
                    <Ionicons name="medkit-outline" size={14} color={colors.textSecondary} />
                    <Text style={styles.secondary}>{schedule.serviceName}</Text>
                  </View>
                  <View style={styles.chips}>
                    {schedule.timeSlots.map((slot) => {
                      const remaining = Math.max(0, slot.maxSlot - slot.currentSlot);
                      const full = remaining === 0;
                      const selected = slot.timeSlotId === timeSlotId;
                      return (
                        <TouchableOpacity
                          key={slot.timeSlotId}
                          activeOpacity={0.7}
                          disabled={full}
                          style={[
                            styles.chip,
                            selected && styles.chipSelected,
                            full && styles.chipDisabled,
                          ]}
                          onPress={() => setTimeSlotId(slot.timeSlotId)}
                        >
                          <Text
                            style={[
                              styles.chipText,
                              selected && styles.chipTextSelected,
                              full && styles.chipTextDisabled,
                            ]}
                          >
                            {timeLabel(slot)}
                          </Text>
                          <Text
                            style={[
                              styles.chipSub,
                              selected && styles.chipTextSelected,
                              full && styles.chipTextDisabled,
                            ]}
                          >
                            {full ? 'Hết chỗ' : `Còn ${remaining} chỗ`}
                          </Text>
                        </TouchableOpacity>
                      );
                    })}
                  </View>
                </Card>
              ))}
            </>
          ) : null}

          <Text style={styles.section}>Chọn hồ sơ bệnh nhân</Text>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {!loading && !error && profiles.length === 0 ? (
            <Card style={styles.card}>
              <Text style={styles.text}>Bạn chưa có hồ sơ bệnh nhân</Text>
              <Button
                title="Tạo hồ sơ"
                variant="outline"
                onPress={() => navigation.navigate('PatientProfileForm')}
                style={styles.button}
              />
            </Card>
          ) : null}
          {profiles.map((item) => {
            const selected = item.patientProfileId === patientProfileId;
            return (
              <TouchableOpacity
                key={item.patientProfileId}
                activeOpacity={0.7}
                onPress={() => setPatientProfileId(item.patientProfileId)}
              >
                <Card style={selected ? { ...styles.card, ...styles.cardSelected } : styles.card}>
                  <Text style={styles.title}>{item.fullName}</Text>
                  <Text style={styles.secondary}>
                    {formatDate(item.dateOfBirth)} · {item.phoneNumber}
                  </Text>
                </Card>
              </TouchableOpacity>
            );
          })}
          {profiles.length > 0 ? (
            <Button
              title="Thêm hồ sơ"
              variant="ghost"
              size="sm"
              icon={<Ionicons name="add-circle-outline" size={18} color={colors.primary} />}
              onPress={() => navigation.navigate('PatientProfileForm')}
            />
          ) : null}

          <BookingSummaryCard summary={summary} style={styles.summary} />

          {missing.length > 0 ? (
            <View style={styles.hint}>
              {missing.map((message) => (
                <Text key={message} style={styles.hintText}>
                  {message}
                </Text>
              ))}
            </View>
          ) : null}

          <Button
            title="Tiếp tục"
            disabled={!timeSlotId || !patientProfileId}
            onPress={() => {
              if (!timeSlotId || !patientProfileId) return;
              navigation.navigate('Payment', {
                patientProfileId,
                timeSlotIds: [timeSlotId],
                total: doctor.price,
                summary,
              });
            }}
            style={styles.button}
          />
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  heading: { ...typography.h3, color: colors.text },
  price: { ...typography.button, color: colors.primary },
  section: { ...typography.h3, color: colors.text, marginTop: spacing.lg, marginBottom: spacing.md },
  card: { marginBottom: spacing.md },
  cardSelected: { borderWidth: 2, borderColor: colors.primary },
  doctorRow: { flexDirection: 'row', alignItems: 'center' },
  doctorInfo: { flex: 1, marginLeft: spacing.md, gap: spacing.xs },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  metaRow: { flexDirection: 'row', alignItems: 'center', gap: spacing.xs, marginTop: spacing.xs },
  dateStrip: { gap: spacing.sm, paddingBottom: spacing.xs },
  dateItem: {
    minWidth: 72,
    alignItems: 'center',
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    backgroundColor: colors.surface,
  },
  dateItemFull: { backgroundColor: colors.surfaceAlt },
  dateItemSelected: { backgroundColor: colors.primary, borderColor: colors.primary },
  dateWeekday: { ...typography.caption, color: colors.textSecondary },
  dateDay: { ...typography.button, color: colors.text },
  dateFull: { ...typography.caption, color: colors.error },
  dateTextSelected: { color: colors.white },
  session: { ...typography.button, color: colors.primary },
  chips: { flexDirection: 'row', flexWrap: 'wrap', marginTop: spacing.md },
  chip: {
    alignItems: 'center',
    paddingVertical: spacing.xs,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.primary,
    marginRight: spacing.sm,
    marginBottom: spacing.sm,
  },
  chipSelected: { backgroundColor: colors.primary },
  chipDisabled: { borderColor: colors.border, backgroundColor: colors.border, opacity: 0.7 },
  chipText: { ...typography.bodySmall, color: colors.primary, fontWeight: '600' },
  chipSub: { ...typography.caption, color: colors.textSecondary },
  chipTextSelected: { color: colors.white },
  chipTextDisabled: { color: colors.textLight },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary, flexShrink: 1 },
  summary: { marginTop: spacing.lg },
  summaryTitle: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  summaryRow: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'flex-start',
    paddingVertical: spacing.xs,
    gap: spacing.md,
  },
  summaryLabel: { ...typography.bodySmall, color: colors.textSecondary },
  summaryValue: { ...typography.bodySmall, color: colors.text, fontWeight: '600', flexShrink: 1, textAlign: 'right' },
  summaryEmpty: { color: colors.textLight, fontWeight: '400' },
  summaryTotal: {
    marginTop: spacing.xs,
    paddingTop: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.border,
  },
  button: { marginTop: spacing.md },
  hint: { marginTop: spacing.md, gap: spacing.xs },
  hintText: { ...typography.bodySmall, color: colors.error },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
