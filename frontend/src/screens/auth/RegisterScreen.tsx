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
import { useAuth } from '../../context/AuthContext';
import type { RootNavigation } from '../../types';

const PHONE_REGEX = /^0\d{9}$/;

export const RegisterScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { signIn } = useAuth();
  const [fullName, setFullName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [sendingOtp, setSendingOtp] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [formError, setFormError] = useState('');
  const [info, setInfo] = useState('');

  const validate = () => {
    const newErrors: Record<string, string> = {};
    if (!fullName.trim()) newErrors.fullName = 'Vui lòng nhập họ tên';
    if (!phoneNumber.trim()) newErrors.phoneNumber = 'Vui lòng nhập số điện thoại';
    else if (!PHONE_REGEX.test(phoneNumber))
      newErrors.phoneNumber = 'Số điện thoại không hợp lệ (ví dụ: 0912345678)';
    if (!password.trim()) newErrors.password = 'Vui lòng nhập mật khẩu';
    else if (password.length < 8) newErrors.password = 'Mật khẩu phải có ít nhất 8 ký tự';
    if (password !== confirmPassword) newErrors.confirmPassword = 'Mật khẩu nhập lại không khớp';
    if (!otp.trim()) newErrors.otp = 'Vui lòng nhập mã xác thực';
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSendOtp = async () => {
    setFormError('');
    setInfo('');
    if (!phoneNumber.trim() || !PHONE_REGEX.test(phoneNumber)) {
      setErrors({ phoneNumber: 'Vui lòng nhập số điện thoại hợp lệ trước' });
      return;
    }
    setErrors({});
    setSendingOtp(true);
    try {
      // check-account-exist issues the OTP for a new number; send-otp only works for existing accounts.
      const response = await authApi.checkAccount(phoneNumber);
      if (response.data === true) {
        setFormError('Số điện thoại này đã được đăng ký. Vui lòng đăng nhập.');
      } else if (response.statusCode === 200) {
        setOtpSent(true);
        setInfo('Đã gửi mã xác thực đến số điện thoại của bạn.');
      } else {
        setFormError('Không thể gửi mã xác thực. Vui lòng thử lại.');
      }
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Không thể gửi mã xác thực');
    } finally {
      setSendingOtp(false);
    }
  };

  const handleRegister = async () => {
    setFormError('');
    setInfo('');
    if (!validate()) return;
    setLoading(true);
    try {
      const response = await authApi.register(phoneNumber, fullName.trim(), password, otp.trim());
      if (response.success && response.data) {
        await signIn(response.data);
      } else {
        setFormError('Đăng ký không thành công. Vui lòng kiểm tra lại thông tin và mã xác thực.');
      }
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'Không thể đăng ký. Vui lòng thử lại.');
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
            <Ionicons name="arrow-back" size={24} color={colors.text} />
          </TouchableOpacity>
          <Text style={styles.title}>Đăng ký</Text>
          <Input label="Họ và tên" value={fullName} onChangeText={setFullName} error={errors.fullName} />
          <Input
            label="Số điện thoại"
            value={phoneNumber}
            onChangeText={setPhoneNumber}
            error={errors.phoneNumber}
            keyboardType="phone-pad"
          />
          <Input
            label="Mã xác thực (OTP)"
            value={otp}
            onChangeText={setOtp}
            error={errors.otp}
            keyboardType="number-pad"
          />
          <Button
            title={otpSent ? 'Gửi lại mã' : 'Gửi mã xác thực'}
            variant="outline"
            onPress={handleSendOtp}
            loading={sendingOtp}
          />
          <View style={styles.gap} />
          <Input
            label="Mật khẩu"
            value={password}
            onChangeText={setPassword}
            error={errors.password}
            isPassword
          />
          <Input
            label="Nhập lại mật khẩu"
            value={confirmPassword}
            onChangeText={setConfirmPassword}
            error={errors.confirmPassword}
            isPassword
          />
          {info ? <Text style={styles.info}>{info}</Text> : null}
          {formError ? <Text style={styles.error}>{formError}</Text> : null}
          <View style={styles.action}>
            <Button title="Đăng ký" onPress={handleRegister} loading={loading} />
          </View>
          <TouchableOpacity onPress={() => navigation.navigate('Login')}>
            <Text style={styles.footer}>
              Đã có tài khoản? <Text style={styles.link}>Đăng nhập</Text>
            </Text>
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
  link: { ...typography.body, color: colors.primary },
  info: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.md },
  error: { ...typography.bodySmall, color: colors.error, marginTop: spacing.md },
  gap: { height: spacing.md },
  action: { marginVertical: spacing.lg },
  footer: { ...typography.body, color: colors.textSecondary, textAlign: 'center' },
});
