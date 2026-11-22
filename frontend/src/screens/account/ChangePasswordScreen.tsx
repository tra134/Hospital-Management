import React, { useState } from 'react';
import { View, Text, ScrollView, StyleSheet } from 'react-native';
import { colors, spacing, typography } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { ApiError, authApi } from '../../services/api';

export const ChangePasswordScreen: React.FC = () => {
  const [oldPassword, setOldPassword] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [error, setError] = useState('');
  const [done, setDone] = useState('');
  const [submitting, setSubmitting] = useState(false);

  const submit = async () => {
    setDone('');
    if (!oldPassword || !newPassword || !confirmPassword) {
      setError('Vui lòng nhập đầy đủ thông tin');
      return;
    }
    if (newPassword.length < 6 || newPassword.length > 32) {
      setError('Mật khẩu mới phải từ 6 đến 32 ký tự');
      return;
    }
    if (newPassword !== confirmPassword) {
      setError('Mật khẩu nhập lại không khớp');
      return;
    }
    setError('');
    setSubmitting(true);
    try {
      const response = await authApi.changePassword(oldPassword, newPassword, confirmPassword);
      if (response.success) {
        setDone('Đổi mật khẩu thành công');
        setOldPassword('');
        setNewPassword('');
        setConfirmPassword('');
      } else {
        setError(response.message);
      }
    } catch (e) {
      setError(e instanceof ApiError ? e.message : 'Đã có lỗi xảy ra');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <View style={styles.container}>
      <ScrollView contentContainerStyle={styles.scroll}>
        <View style={styles.content}>
          <Card>
            <Text style={styles.title}>Đổi mật khẩu</Text>
            <Input
              label="Mật khẩu hiện tại"
              isPassword
              value={oldPassword}
              onChangeText={setOldPassword}
            />
            <Input
              label="Mật khẩu mới"
              isPassword
              value={newPassword}
              onChangeText={setNewPassword}
            />
            <Input
              label="Nhập lại mật khẩu mới"
              isPassword
              value={confirmPassword}
              onChangeText={setConfirmPassword}
            />
            {error ? <Text style={styles.error}>{error}</Text> : null}
            {done ? <Text style={styles.success}>{done}</Text> : null}
            <View style={styles.action}>
              <Button title="Đổi mật khẩu" onPress={submit} loading={submitting} disabled={submitting} />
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
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.md },
  error: { ...typography.bodySmall, color: colors.error, marginBottom: spacing.sm },
  success: { ...typography.bodySmall, color: colors.text, marginBottom: spacing.sm },
  action: { marginTop: spacing.sm, alignSelf: 'flex-start' },
});
