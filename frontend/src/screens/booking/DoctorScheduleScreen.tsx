import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
} from 'react-native';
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
  DoctorScheduleItem,
  PatientProfile,
  RootNavigation,
  RootStackParamList,
} from '../../types';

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

export const DoctorScheduleScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { doctor } = useRoute<RouteProp<RootStackParamList, 'DoctorSchedule'>>().params;
  const [profiles, setProfiles] = useState<PatientProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [timeSlotId, setTimeSlotId] = useState<string | null>(null);
  const [patientProfileId, setPatientProfileId] = useState<string | null>(null);

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setLoading(true);
        try {
          const response = await patientApi.list();
          if (!active) return;
          if (response.success) {
            setProfiles(response.data ?? []);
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

  const schedulesByDate = doctor.doctorSchedules.reduce<Record<string, DoctorScheduleItem[]>>(
    (acc, schedule) => {
      (acc[schedule.date] ??= []).push(schedule);
      return acc;
    },
    {},
  );

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>BS. {doctor.doctorName}</Text>
          <Text style={styles.secondary}>{doctor.departmentName}</Text>
          <Text style={styles.price}>{doctor.price.toLocaleString('vi-VN')} đ</Text>

          <Text style={styles.section}>Chọn giờ khám</Text>
          {doctor.doctorSchedules.length === 0 ? (
            <Text style={styles.text}>Bác sĩ chưa có lịch khám</Text>
          ) : null}
          {Object.entries(schedulesByDate).map(([date, schedules]) => (
            <Card key={date} style={styles.card}>
              <Text style={styles.title}>{formatDate(date)}</Text>
              {schedules.map((schedule) => (
                <View key={schedule.doctorScheduleId} style={styles.row}>
                  <Text style={styles.date}>{SESSION_LABELS[schedule.scheduleSession]}</Text>
                  <Text style={styles.secondary}>
                    Phòng {schedule.roomName} · {schedule.serviceName}
                  </Text>
                  <View style={styles.chips}>
                    {schedule.timeSlots.map((slot) => {
                      const full = slot.currentSlot >= slot.maxSlot;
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
                            {TIME_SLOT_LABELS[slot.timeId] ?? `Khung ${slot.timeId}`}
                          </Text>
                        </TouchableOpacity>
                      );
                    })}
                  </View>
                </View>
              ))}
            </Card>
          ))}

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
          {profiles.map((profile) => {
            const selected = profile.patientProfileId === patientProfileId;
            return (
              <TouchableOpacity
                key={profile.patientProfileId}
                activeOpacity={0.7}
                onPress={() => setPatientProfileId(profile.patientProfileId)}
              >
                <Card style={selected ? { ...styles.card, ...styles.cardSelected } : styles.card}>
                  <Text style={styles.title}>{profile.fullName}</Text>
                  <Text style={styles.secondary}>
                    {formatDate(profile.dateOfBirth)} · {profile.phoneNumber}
                  </Text>
                </Card>
              </TouchableOpacity>
            );
          })}

          <Button
            title="Tiếp tục"
            disabled={!timeSlotId || !patientProfileId}
            onPress={() => {
              if (!timeSlotId || !patientProfileId) return;
              navigation.navigate('Payment', {
                patientProfileId,
                timeSlotIds: [timeSlotId],
                total: doctor.price,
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
  heading: { ...typography.h2, color: colors.text },
  price: { ...typography.button, color: colors.primary, marginTop: spacing.xs },
  section: { ...typography.h3, color: colors.text, marginTop: spacing.lg, marginBottom: spacing.md },
  card: { marginBottom: spacing.md },
  cardSelected: { borderWidth: 2, borderColor: colors.primary },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  row: {
    paddingVertical: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.border,
  },
  date: { ...typography.button, color: colors.primary },
  chips: { flexDirection: 'row', flexWrap: 'wrap', marginTop: spacing.sm },
  chip: {
    paddingVertical: spacing.xs,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.full,
    borderWidth: 1,
    borderColor: colors.primary,
    marginRight: spacing.sm,
    marginBottom: spacing.sm,
  },
  chipSelected: { backgroundColor: colors.primary },
  chipDisabled: { borderColor: colors.border, backgroundColor: colors.border },
  chipText: { ...typography.bodySmall, color: colors.primary },
  chipTextSelected: { color: colors.white },
  chipTextDisabled: { color: colors.textSecondary },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  button: { marginTop: spacing.md },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
