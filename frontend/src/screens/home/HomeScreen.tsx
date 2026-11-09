import React from 'react';
import { View, Text, ScrollView, StyleSheet } from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { colors, spacing, typography } from '../../theme';
import { Button } from '../../components/common/Button';
import { useAuth } from '../../context/AuthContext';
import type { RootNavigation } from '../../types';

const steps = [
  'Chọn bác sĩ',
  'Chọn ngày và buổi khám',
  'Thanh toán và nhận phiếu khám',
];

export const HomeScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { isAuthenticated } = useAuth();

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Text style={styles.title}>Đặt lịch khám bệnh trực tuyến</Text>
          <Text style={styles.text}>
            Chọn bác sĩ, đặt lịch và nhận phiếu khám ngay trên điện thoại hoặc máy tính.
          </Text>
          <View style={styles.action}>
            <Button
              title="Đặt lịch khám"
              onPress={() => navigation.navigate(isAuthenticated ? 'Dashboard' : 'Login')}
            />
          </View>
          <Text style={styles.subtitle}>Cách đặt lịch</Text>
          {steps.map((step, i) => (
            <Text key={step} style={styles.step}>
              {i + 1}. {step}
            </Text>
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
  title: { ...typography.h1, color: colors.text, marginBottom: spacing.sm },
  text: { ...typography.body, color: colors.textSecondary },
  action: { marginVertical: spacing.lg, alignSelf: 'flex-start' },
  subtitle: { ...typography.h3, color: colors.text, marginBottom: spacing.sm },
  step: { ...typography.body, color: colors.text, marginBottom: spacing.xs },
});
