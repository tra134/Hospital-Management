import React from 'react';
import { View, Text, ScrollView, StyleSheet } from 'react-native';
import { colors, spacing, typography } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { useNavigation } from '@react-navigation/native';
import type { RootNavigation } from '../../types';
import { useAuth } from '../../context/AuthContext';

const roleLabels: Record<string, string> = {
  User: 'Bệnh nhân',
  Doctor: 'Bác sĩ',
  HeadDoctor: 'Trưởng khoa (bác sĩ)',
  Nurse: 'Điều dưỡng',
  HeadNurse: 'Điều dưỡng trưởng',
  Admin: 'Quản trị viên',
  Cashier: 'Thu ngân',
  Pharmacist: 'Dược sĩ',
  LaboratoryTechnician: 'Kỹ thuật viên xét nghiệm',
  SupportAgent: 'Nhân viên hỗ trợ',
};

const nurseTypeLabels: Record<string, string> = {
  CLINICAL_NURSE: 'Điều dưỡng phòng khám',
  INPATIENT_NURSE: 'Điều dưỡng nội trú',
};

export const DashboardScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { user, signOut } = useAuth();
  if (!user) return null;

  const isNurse = user.role === 'Nurse' || user.role === 'HeadNurse';

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Card>
            <Text style={styles.title}>Xin chào, {user.fullName}</Text>
            <Text style={styles.text}>Vai trò: {roleLabels[user.role] ?? user.role}</Text>
            {isNurse && user.nurseType ? (
              <Text style={styles.text}>
                Loại điều dưỡng: {nurseTypeLabels[user.nurseType] ?? user.nurseType}
              </Text>
            ) : null}
            <Text style={styles.note}>
              Các tính năng dành cho vai trò này sẽ được bổ sung trong các bản cập nhật tiếp theo.
            </Text>
            {user.role === 'User' ? (
              <>
                <View style={styles.action}>
                  <Button title="Đặt lịch khám" onPress={() => navigation.navigate('DepartmentList')} />
                </View>
                <View style={styles.action}>
                  <Button title="Lịch hẹn của tôi" onPress={() => navigation.navigate('BookingList')} />
                </View>
                <View style={styles.action}>
                  <Button title="Tài khoản" onPress={() => navigation.navigate('Account')} />
                </View>
              </>
            ) : null}
            <View style={styles.action}>
              <Button title="Hỏi trợ lý" onPress={() => navigation.navigate('Assistant')} />
            </View>
            <View style={styles.action}>
              <Button title="Đăng xuất" variant="outline" onPress={() => signOut()} />
            </View>
          </Card>
        </View>
      </ScrollView>
    </View>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { padding: spacing.lg },
  content: { width: '100%', maxWidth: 960, alignSelf: 'center' },
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.sm },
  text: { ...typography.body, color: colors.text, marginBottom: spacing.xs },
  note: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.md },
  action: { marginTop: spacing.lg, alignSelf: 'flex-start' },
});
