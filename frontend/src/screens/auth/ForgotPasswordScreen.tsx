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
import { authApi } from '../../services/api';
import { validatePhone } from '../../utils/validation';
import type { RootNavigation } from '../../types';

export const ForgotPasswordScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const [phone, setPhone] = useState('');
  const [loading, setLoading] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState('');
  const [phoneError, setPhoneError] = useState('');

  const handleSend = async () => {
    setError('');
    const invalid = validatePhone(phone.trim());
    setPhoneError(invalid);
    if (invalid) return;
    setLoading(true);
    try {
      const response = await authApi.forgetPassword(phone.trim());
      if (response.success) {
        setSent(true);
      } else {
        setSent(false);
        setError('Không thể gửi mã xác thực. Vui lòng kiểm tra lại số điện thoại.');
      }
    } catch (e) {
      setSent(false);
      setError(e instanceof Error ? e.message : 'Không thể gửi mã xác thực');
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
            onPress={() => navigation.navigate('Login')}
            accessibilityLabel="Quay lại đăng nhập"
            accessibilityRole="button"
            style={styles.back}
          >
            <Ionicons name="arrow-back-outline" size={24} color={colors.text} />
          </TouchableOpacity>
          <Text style={styles.title}>Quên mật khẩu</Text>
          <Input
            label="Số điện thoại"
            value={phone}
            onChangeText={(v) => {
              setPhone(v);
              setPhoneError(validatePhone(v.trim()));
            }}
            onEndEditing={() => setPhoneError(validatePhone(phone.trim()))}
            error={phoneError || undefined}
            keyboardType="phone-pad"
          />
          {sent ? (
            <Text style={styles.info}>Đã gửi mã xác thực đến số điện thoại của bạn.</Text>
          ) : null}
          {error ? <Text style={styles.error}>{error}</Text> : null}
          <View style={styles.action}>
            <Button title={sent ? 'Gửi lại mã' : 'Gửi mã xác thực'} onPress={handleSend} loading={loading} />
          </View>
          <TouchableOpacity onPress={() => navigation.navigate('Login')}>
            <Text style={styles.link}>Quay lại đăng nhập</Text>
          </TouchableOpacity>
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
  link: { ...typography.body, color: colors.primary, textAlign: 'center' },
  info: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.md },
  error: { ...typography.bodySmall, color: colors.error, marginTop: spacing.md },
  action: { marginVertical: spacing.lg },
});
