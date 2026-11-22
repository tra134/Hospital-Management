import React, { useState } from 'react';
import { View, Text, ScrollView, StyleSheet } from 'react-native';
import { colors, spacing, typography } from '../../theme';
import { Button } from '../../components/common/Button';
import { Card } from '../../components/common/Card';
import { Input } from '../../components/common/Input';
import { ApiError, authApi } from '../../services/api';
import {
  CHANGE_PASSWORD_RULE,
  validateConfirmPassword,
  validatePassword,
  validateRequired,
} from '../../utils/validation';

type Field = 'oldPassword' | 'newPassword' | 'confirmPassword';
type Values = Record<Field, string>;

const validateAll = (v: Values): Partial<Record<Field, string>> => {
  const result: Partial<Record<Field, string>> = {};
  const oldError = validateRequired(v.oldPassword, 'Vui lòng nhập mật khẩu hiện tại');
  const newError = validatePassword(v.newPassword, CHANGE_PASSWORD_RULE, 'Mật khẩu mới');
  const confirmError = validateConfirmPassword(v.newPassword, v.confirmPassword);
  if (oldError) result.oldPassword = oldError;
  if (newError) result.newPassword = newError;
  if (confirmError) result.confirmPassword = confirmError;
  return result;
};

export const ChangePasswordScreen: React.FC = () => {
  const [values, setValues] = useState<Values>({ oldPassword: '', newPassword: '', confirmPassword: '' });
  const [touched, setTouched] = useState<Partial<Record<Field, boolean>>>({});
  const [fieldErrors, setFieldErrors] = useState<Partial<Record<Field, string>>>({});
  const [error, setError] = useState('');
  const [done, setDone] = useState('');
  const [submitting, setSubmitting] = useState(false);

  // Re-validates only touched fields, so untouched fields stay clean until blur/typing/submit.
  const refresh = (next: Values, nextTouched: Partial<Record<Field, boolean>>) => {
    const all = validateAll(next);
    const shown: Partial<Record<Field, string>> = {};
    (Object.keys(nextTouched) as Field[]).forEach((f) => {
      if (nextTouched[f] && all[f]) shown[f] = all[f];
    });
    setFieldErrors(shown);
  };

  const change = (field: Field, value: string) => {
    const next = { ...values, [field]: value };
    const nextTouched = { ...touched, [field]: true };
    setValues(next);
    setTouched(nextTouched);
    refresh(next, nextTouched);
  };

  const blur = (field: Field) => {
    const nextTouched = { ...touched, [field]: true };
    setTouched(nextTouched);
    refresh(values, nextTouched);
  };

  const submit = async () => {
    setDone('');
    const all = validateAll(values);
    setTouched({ oldPassword: true, newPassword: true, confirmPassword: true });
    setFieldErrors(all);
    setError('');
    if (Object.keys(all).length > 0) return;
    setSubmitting(true);
    try {
      const { oldPassword, newPassword, confirmPassword } = values;
      const response = await authApi.changePassword(oldPassword, newPassword, confirmPassword);
      if (response.success) {
        setDone('Đổi mật khẩu thành công');
        setValues({ oldPassword: '', newPassword: '', confirmPassword: '' });
        setTouched({});
        setFieldErrors({});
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
              value={values.oldPassword}
              onChangeText={(v) => change('oldPassword', v)}
              onEndEditing={() => blur('oldPassword')}
              error={fieldErrors.oldPassword}
            />
            <Input
              label="Mật khẩu mới"
              isPassword
              value={values.newPassword}
              onChangeText={(v) => change('newPassword', v)}
              onEndEditing={() => blur('newPassword')}
              error={fieldErrors.newPassword}
            />
            <Input
              label="Nhập lại mật khẩu mới"
              isPassword
              value={values.confirmPassword}
              onChangeText={(v) => change('confirmPassword', v)}
              onEndEditing={() => blur('confirmPassword')}
              error={fieldErrors.confirmPassword}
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
