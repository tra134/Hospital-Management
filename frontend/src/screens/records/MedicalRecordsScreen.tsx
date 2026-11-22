import React, { useCallback, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
} from 'react-native';
import { useFocusEffect, useNavigation } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { ApiError, recordApi } from '../../services/api';
import type { MedicalRecordGroup, RootNavigation } from '../../types';

const formatDate = (value: string) => {
  const [year, month, day] = value.split('-');
  return year && month && day ? `${day}/${month}/${year}` : value;
};

export const MedicalRecordsScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [groups, setGroups] = useState<MedicalRecordGroup[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useFocusEffect(
    useCallback(() => {
      let active = true;
      (async () => {
        setLoading(true);
        try {
          const response = await recordApi.list();
          if (!active) return;
          if (response.success) {
            setGroups(response.data ?? []);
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

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {!loading && !error && groups.length === 0 ? (
            <Text style={styles.text}>Chưa có hồ sơ khám bệnh</Text>
          ) : null}
          {groups.map((group, index) => (
            <Card key={`${group.profileName}-${index}`} style={styles.card}>
              <Text style={styles.title}>{group.profileName}</Text>
              {group.items.length === 0 ? (
                <Text style={styles.text}>Chưa có lần khám nào</Text>
              ) : (
                group.items.map((item) => (
                  <TouchableOpacity
                    key={item.medicalRecordId}
                    style={styles.row}
                    activeOpacity={0.7}
                    onPress={() =>
                      navigation.navigate('MedicalRecordDetail', {
                        medicalRecordId: item.medicalRecordId,
                      })
                    }
                  >
                    <Text style={styles.date}>{formatDate(item.date)}</Text>
                    <Text style={styles.text}>{item.departmentName}</Text>
                    <Text style={styles.secondary}>BS. {item.doctorName}</Text>
                  </TouchableOpacity>
                ))
              )}
            </Card>
          ))}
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
  title: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  row: {
    paddingVertical: spacing.sm,
    borderTopWidth: 1,
    borderTopColor: colors.border,
  },
  date: { ...typography.button, color: colors.primary },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
