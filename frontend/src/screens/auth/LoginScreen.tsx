import React, { useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  TouchableOpacity,
  KeyboardAvoidingView,
  Platform,
} from 'react-native';
import { useNavigation } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, typography } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { DemoLoginPanel } from '../../components/auth/DemoLoginPanel';
import { authApi } from '../../services/api';
import { useAuth } from '../../context/AuthContext';
import { validateRequired } from '../../utils/validation';
import type { RootNavigation } from '../../types';

type Field = 'identifier' | 'password';

const validators: Record<Field, (value: string) => string> = {
  identifier: (v) => validateRequired(v, 'Vui lòng nhập số điện thoại hoặc email'),
  password: (v) => validateRequired(v, 'Vui lòng nhập mật khẩu'),
};

export const LoginScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { signIn } = useAuth();
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<Partial<Record<Field, string>>>({});
  const [formError, setFormError] = useState('');

  const checkField = (field: Field, value: string) =>
    setErrors((prev) => ({ ...prev, [field]: validators[field](value) || undefined }));

  const validate = () => {
    const newErrors: typeof errors = {};
    const identifierError = validators.identifier(identifier);
    const passwordError = validators.password(password);
    if (identifierError) newErrors.identifier = identifierError;
    if (passwordError) newErrors.password = passwordError;
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleLogin = async () => {
    setFormError('');
    if (!validate()) return;
    setLoading(true);
    try {
      const response = await authApi.login(identifier.trim(), password);
      if (response.success && response.data) {
        await signIn(response.data);
      } else {
        setFormError('Thông tin đăng nhập không đúng');
      }
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Không thể đăng nhập. Vui lòng thử lại.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
    >
      <ScrollView contentContainerStyle={styles.scroll} keyboardShouldPersistTaps="handled">
        <View style={styles.form}>
          <TouchableOpacity
            onPress={() => navigation.navigate('Home')}
            accessibilityLabel="Quay lại trang chủ"
            accessibilityRole="button"
            style={styles.back}
          >
            <Ionicons name="arrow-back-outline" size={24} color={colors.text} />
          </TouchableOpacity>
          <Text style={styles.title}>Đăng nhập</Text>
          <Input
            label="Số điện thoại hoặc email"
            value={identifier}
            onChangeText={(v) => {
              setIdentifier(v);
              checkField('identifier', v);
            }}
            onEndEditing={() => checkField('identifier', identifier)}
            error={errors.identifier}
            autoCapitalize="none"
            keyboardType="email-address"
          />
          <Input
            label="Mật khẩu"
            value={password}
            onChangeText={(v) => {
              setPassword(v);
              checkField('password', v);
            }}
            onEndEditing={() => checkField('password', password)}
            error={errors.password}
            isPassword
          />
          <TouchableOpacity onPress={() => navigation.navigate('ForgotPassword')}>
            <Text style={styles.link}>Quên mật khẩu?</Text>
          </TouchableOpacity>
          {formError ? <Text style={styles.error}>{formError}</Text> : null}
          <View style={styles.action}>
            <Button title="Đăng nhập" onPress={handleLogin} loading={loading} />
          </View>
          <TouchableOpacity onPress={() => navigation.navigate('Register')}>
            <Text style={styles.footer}>
              Chưa có tài khoản? <Text style={styles.link}>Đăng ký</Text>
            </Text>
          </TouchableOpacity>
          <DemoLoginPanel />
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scroll: { flexGrow: 1, justifyContent: 'center', padding: spacing.lg },
  form: { width: '100%', maxWidth: 420, alignSelf: 'center' },
  back: { alignSelf: 'flex-start', marginBottom: spacing.md },
  title: { ...typography.h2, color: colors.text, marginBottom: spacing.lg },
  link: { ...typography.body, color: colors.primary },
  error: { ...typography.bodySmall, color: colors.error, marginTop: spacing.md },
  action: { marginVertical: spacing.lg },
  footer: { ...typography.body, color: colors.textSecondary, textAlign: 'center' },
});
