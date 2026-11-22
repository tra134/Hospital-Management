import React, { useCallback, useState } from 'react';
import { View, Text, ScrollView, StyleSheet, ActivityIndicator, Alert, Platform } from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { patientApi } from '../../services/api';
import type { PatientProfile, RootNavigation } from '../../types';

const genderLabels: Record<string, string> = { MALE: 'Nam', FEMALE: 'Nữ', OTHER: 'Khác' };

const formatDate = (iso: string) => {
  const [y, m, d] = iso.split('-');
  return d && m && y ? `${d}/${m}/${y}` : iso;
};

const formatAddress = (p: PatientProfile) =>
  [p.streetName, p.wardName, p.districtName, p.provinceName].filter(Boolean).join(', ');

export const PatientProfilesScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [profiles, setProfiles] = useState<PatientProfile[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const response = await patientApi.list();
      if (response.success) setProfiles(response.data ?? []);
      else setError(response.message);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể tải danh sách hồ sơ');
    } finally {
      setLoading(false);
    }
  }, []);

  useFocusEffect(
    useCallback(() => {
      load();
    }, [load])
  );

  const remove = async (id: string) => {
    setBusy(true);
    setError('');
    try {
      const response = await patientApi.remove(id);
      if (!response.success) setError(response.message);
      else await load();
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Không thể xoá hồ sơ');
    } finally {
      setBusy(false);
    }
  };

  const confirmRemove = (id: string) => {
    const message = 'Bạn có chắc chắn muốn xoá hồ sơ này?';
    if (Platform.OS === 'web') {
      if (window.confirm(message)) remove(id);
    } else {
      Alert.alert('Xoá hồ sơ', message, [
        { text: 'Huỷ', style: 'cancel' },
        { text: 'Xoá', style: 'destructive', onPress: () => remove(id) },
      ]);
    }
  };

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <View style={styles.actions}>
            <Button title="Tạo hồ sơ mới" onPress={() => navigation.navigate('PatientProfileForm')} />
            <Button
              title="Thêm hồ sơ đã có"
              variant="outline"
              onPress={() => navigation.navigate('AddProfile')}
            />
          </View>
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {loading ? (
            <ActivityIndicator color={colors.primary} />
          ) : profiles.length === 0 ? (
            <Text style={styles.note}>Chưa có hồ sơ bệnh nhân</Text>
          ) : (
            profiles.map((p) => (
              <Card key={p.patientProfileId} style={styles.card}>
                <Text style={styles.title}>{p.fullName}</Text>
                {p.patientCode ? <Text style={styles.text}>Mã bệnh nhân: {p.patientCode}</Text> : null}
                <Text style={styles.text}>Ngày sinh: {formatDate(p.dateOfBirth)}</Text>
                <Text style={styles.text}>Giới tính: {genderLabels[p.gender] ?? p.gender}</Text>
                <Text style={styles.text}>Số điện thoại: {p.phoneNumber}</Text>
                {formatAddress(p) ? <Text style={styles.text}>Địa chỉ: {formatAddress(p)}</Text> : null}
                <View style={styles.actions}>
                  <Button
                    title="Sửa"
                    size="sm"
                    disabled={busy}
                    onPress={() => navigation.navigate('PatientProfileForm', { profile: p })}
                  />
                  <Button
                    title="Xoá"
                    size="sm"
                    variant="outline"
                    disabled={busy}
                    onPress={() => confirmRemove(p.patientProfileId)}
                  />
                </View>
              </Card>
            ))
          )}
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  actions: { flexDirection: 'row', flexWrap: 'wrap', gap: spacing.sm, marginVertical: spacing.md },
  card: { marginBottom: spacing.md },
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  text: { ...typography.body, color: colors.text, marginBottom: spacing.xs },
  note: { ...typography.body, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.md },
});
