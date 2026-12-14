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
import {
  REGISTER_PASSWORD_RULE,
  validateConfirmPassword,
  validateFullName,
  validateOtp,
  validatePassword,
  validatePhone,
} from '../../utils/validation';
import type { RootNavigation } from '../../types';

type Field = 'fullName' | 'phoneNumber' | 'otp' | 'password' | 'confirmPassword';
type Values = Record<Field, string>;
type Errors = Partial<Record<Field, string>>;

const validateAll = (v: Values): Errors => {
  const all: Errors = {
    fullName: validateFullName(v.fullName),
    phoneNumber: validatePhone(v.phoneNumber),
    otp: validateOtp(v.otp),
    password: validatePassword(v.password, REGISTER_PASSWORD_RULE),
    confirmPassword: validateConfirmPassword(v.password, v.confirmPassword),
  };
  (Object.keys(all) as Field[]).forEach((f) => {
    if (!all[f]) delete all[f];
  });
  return all;
};

export const RegisterScreen: React.FC = () => {
  const navigation = useNavigation<RootNavigation>();
  const { signIn } = useAuth();
  const [values, setValues] = useState<Values>({
    fullName: '',
    phoneNumber: '',
    otp: '',
    password: '',
    confirmPassword: '',
  });
  const [touched, setTouched] = useState<Partial<Record<Field, boolean>>>({});
  const [otpSent, setOtpSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [sendingOtp, setSendingOtp] = useState(false);
  const [errors, setErrors] = useState<Errors>({});
  const [formError, setFormError] = useState('');
  const [info, setInfo] = useState('');
  const { fullName, phoneNumber, password, otp } = values;

  // Shows errors only for fields the user has typed in or left; others stay clean until submit.
  const refresh = (next: Values, nextTouched: Partial<Record<Field, boolean>>) => {
    const all = validateAll(next);
    const shown: Errors = {};
    (Object.keys(all) as Field[]).forEach((f) => {
      if (nextTouched[f]) shown[f] = all[f];
    });
    setErrors(shown);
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

  const validate = () => {
    const all = validateAll(values);
    setTouched({ fullName: true, phoneNumber: true, otp: true, password: true, confirmPassword: true });
    setErrors(all);
    return Object.keys(all).length === 0;
  };

  const handleSendOtp = async () => {
    setFormError('');
    setInfo('');
    const phoneError = validatePhone(phoneNumber);
    setTouched((prev) => ({ ...prev, phoneNumber: true }));
    setErrors((prev) => ({ ...prev, phoneNumber: phoneError || undefined }));
    if (phoneError) return;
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
            <Ionicons name="arrow-back-outline" size={24} color={colors.text} />
          </TouchableOpacity>
          <Text style={styles.title}>Đăng ký</Text>
          <Input
            label="Họ và tên"
            value={values.fullName}
            onChangeText={(v) => change('fullName', v)}
            onEndEditing={() => blur('fullName')}
            error={errors.fullName}
          />
          <Input
            label="Số điện thoại"
            value={values.phoneNumber}
            onChangeText={(v) => change('phoneNumber', v)}
            onEndEditing={() => blur('phoneNumber')}
            error={errors.phoneNumber}
            keyboardType="phone-pad"
          />
          <Input
            label="Mã xác thực (OTP)"
            value={values.otp}
            onChangeText={(v) => change('otp', v)}
            onEndEditing={() => blur('otp')}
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
            value={values.password}
            onChangeText={(v) => change('password', v)}
            onEndEditing={() => blur('password')}
            error={errors.password}
            isPassword
          />
          <Input
            label="Nhập lại mật khẩu"
            value={values.confirmPassword}
            onChangeText={(v) => change('confirmPassword', v)}
            onEndEditing={() => blur('confirmPassword')}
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
  info: { ...typography.bodySmall, color: colors.textSecondary, marginTop: spacing.md },
  error: { ...typography.bodySmall, color: colors.error, marginTop: spacing.md },
  gap: { height: spacing.md },
  action: { marginVertical: spacing.lg },
  footer: { ...typography.body, color: colors.textSecondary, textAlign: 'center' },
});
