import React, { useEffect, useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  ActivityIndicator,
  TouchableOpacity,
} from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Card } from '../../components/common/Card';
import { ApiError, bookingApi } from '../../services/api';
import type { Department, RootNavigation } from '../../types';

export const DepartmentListScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [departments, setDepartments] = useState<Department[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    (async () => {
      try {
        const response = await bookingApi.departments();
        if (!active) return;
        if (response.success) {
          setDepartments((response.data ?? []).filter((d) => !d.deleted));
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
  }, []);

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.heading}>Chọn chuyên khoa</Text>
          {loading ? <ActivityIndicator color={colors.primary} /> : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          {!loading && !error && departments.length === 0 ? (
            <Text style={styles.text}>Chưa có chuyên khoa nào</Text>
          ) : null}
          {departments.map((department) => (
            <TouchableOpacity
              key={department.departmentId}
              activeOpacity={0.7}
              onPress={() =>
                navigation.navigate('DoctorList', {
                  departmentId: department.departmentId,
                  departmentName: department.departmentName,
                })
              }
            >
              <Card style={styles.card}>
                <Text style={styles.title}>{department.departmentName}</Text>
                {department.description ? (
                  <Text style={styles.secondary}>{department.description}</Text>
                ) : null}
              </Card>
            </TouchableOpacity>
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
  heading: { ...typography.h2, color: colors.text, marginBottom: spacing.md },
  card: { marginBottom: spacing.md },
  title: { ...typography.h3, color: colors.text },
  text: { ...typography.body, color: colors.text },
  secondary: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.xs },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
});
