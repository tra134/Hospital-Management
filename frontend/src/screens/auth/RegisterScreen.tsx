import React, { useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  Dimensions,
  TouchableOpacity,
  KeyboardAvoidingView,
  Platform,
  Alert,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { authApi } from '../../services/api';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const isDesktop = SCREEN_WIDTH > 768;

interface RegisterScreenProps {
  onRegister: (token: string) => void;
  onNavigate: (screen: string) => void;
}

export const RegisterScreen: React.FC<RegisterScreenProps> = ({
  onRegister,
  onNavigate,
}) => {
  const [fullName, setFullName] = useState('');
  const [phoneNumber, setPhoneNumber] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [otp, setOtp] = useState('');
  const [otpSent, setOtpSent] = useState(false);
  const [loading, setLoading] = useState(false);
  const [sendingOtp, setSendingOtp] = useState(false);
  const [errors, setErrors] = useState<Record<string, string>>({});

  const validate = () => {
    const newErrors: Record<string, string> = {};
    if (!fullName.trim()) newErrors.fullName = 'Full name is required';
    if (!phoneNumber.trim()) newErrors.phoneNumber = 'Phone number is required';
    else if (!/^0\d{9}$/.test(phoneNumber))
      newErrors.phoneNumber = 'Invalid phone number (e.g., 0912345678)';
    if (!password.trim()) newErrors.password = 'Password is required';
    else if (password.length < 8) newErrors.password = 'Password must be at least 8 characters';
    if (password !== confirmPassword)
      newErrors.confirmPassword = 'Passwords do not match';
    if (!otp.trim()) newErrors.otp = 'OTP is required';
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleSendOtp = async () => {
    if (!phoneNumber.trim || !/^0\d{9}$/.test(phoneNumber)) {
      setErrors({ phoneNumber: 'Enter a valid phone number first' });
      return;
    }
    setSendingOtp(true);
    try {
      const response = await authApi.sendOtp(phoneNumber);
      if (response.success) {
        setOtpSent(true);
        Alert.alert('OTP Sent', 'Check your phone for the verification code');
      } else {
        Alert.alert('Error', response.message || 'Failed to send OTP');
      }
    } catch {
      Alert.alert('Error', 'Unable to send OTP');
    } finally {
      setSendingOtp(false);
    }
  };

  const handleRegister = async () => {
    if (!validate()) return;
    setLoading(true);
    try {
      const response = await authApi.register(phoneNumber, fullName, password, otp);
      if (response.success && response.data) {
        onRegister(response.data);
      } else {
        Alert.alert('Registration Failed', response.message || 'Please check your details');
      }
    } catch {
      Alert.alert('Error', 'Unable to connect to server');
    } finally {
      setLoading(false);
    }
  };

  return (
    <KeyboardAvoidingView
      style={styles.container}
      behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
    >
      <ScrollView
        contentContainerStyle={styles.scrollContent}
        showsVerticalScrollIndicator={false}
      >
        <View style={styles.layout}>
          {/* Left Panel - Branding */}
          {isDesktop && (
            <LinearGradient
              colors={colors.gradient.heroLeft}
              style={styles.leftPanel}
              start={{ x: 0, y: 0 }}
              end={{ x: 1, y: 1 }}
            >
              <View style={styles.leftContent}>
                <TouchableOpacity
                  style={styles.backBtn}
                  onPress={() => onNavigate('Home')}
                >
                  <Ionicons name="arrow-back" size={24} color={colors.white} />
                </TouchableOpacity>

                <View style={styles.brandSection}>
                  <View style={styles.brandIcon}>
                    <Ionicons name="medical" size={48} color={colors.white} />
                  </View>
                  <Text style={styles.brandName}>MediCare</Text>
                  <Text style={styles.brandTagline}>
                    Join thousands of patients who trust us with their health
                  </Text>
                </View>

                <View style={styles.testimonial}>
                  <Ionicons name="chatbubble-ellipses" size={24} color={colors.primaryLight} />
                  <Text style={styles.testimonialText}>
                    "MediCare made it so easy to book appointments and manage my
                    health records. Highly recommended!"
                  </Text>
                  <Text style={styles.testimonialAuthor}>— Dr. Sarah Johnson</Text>
                </View>

                <View style={styles.trustSection}>
                  {[
                    { icon: 'shield-checkmark-outline' as const, text: 'HIPAA Compliant' },
                    { icon: 'lock-closed-outline' as const, text: '256-bit Encryption' },
                    { icon: 'checkmark-circle-outline' as const, text: 'Verified Doctors' },
                  ].map((item, i) => (
                    <View key={i} style={styles.trustItem}>
                      <Ionicons name={item.icon} size={18} color={colors.primaryLight} />
                      <Text style={styles.trustText}>{item.text}</Text>
                    </View>
                  ))}
                </View>
              </View>
            </LinearGradient>
          )}

          {/* Right Panel - Register Form */}
          <View style={styles.rightPanel}>
            <LinearGradient
              colors={colors.gradient.heroSubtle}
              style={styles.rightBackground}
              start={{ x: 0, y: 0 }}
              end={{ x: 0, y: 1 }}
            >
              <View style={styles.formContainer}>
                {/* Mobile Back Button */}
                {!isDesktop && (
                  <TouchableOpacity
                    style={styles.mobileBackBtn}
                    onPress={() => onNavigate('Home')}
                  >
                    <Ionicons name="arrow-back" size={24} color={colors.text} />
                  </TouchableOpacity>
                )}

                {/* Mobile Logo */}
                {!isDesktop && (
                  <View style={styles.mobileLogoSection}>
                    <View style={styles.mobileLogoIcon}>
                      <Ionicons name="medical" size={32} color={colors.primary} />
                    </View>
                    <Text style={styles.mobileLogoText}>MediCare</Text>
                  </View>
                )}

                <Text style={styles.title}>Create Account</Text>
                <Text style={styles.subtitle}>
                  Fill in your details to get started
                </Text>

                <View style={styles.form}>
                  <Input
                    label="Full Name"
                    placeholder="Enter your full name"
                    leftIcon="person-outline"
                    value={fullName}
                    onChangeText={setFullName}
                    error={errors.fullName}
                  />

                  <View>
                    <Input
                      label="Phone Number"
                      placeholder="e.g., 0912345678"
                      leftIcon="call-outline"
                      value={phoneNumber}
                      onChangeText={setPhoneNumber}
                      error={errors.phoneNumber}
                      keyboardType="phone-pad"
                      maxLength={10}
                    />
                    {otpSent && (
                      <View style={styles.otpSentBadge}>
                        <Ionicons name="checkmark-circle" size={14} color={colors.success} />
                        <Text style={styles.otpSentText}>OTP sent successfully</Text>
                      </View>
                    )}
                  </View>

                  <View style={styles.otpRow}>
                    <View style={{ flex: 1 }}>
                      <Input
                        label="OTP Code"
                        placeholder="Enter 6-digit code"
                        leftIcon="keypad-outline"
                        value={otp}
                        onChangeText={setOtp}
                        error={errors.otp}
                        keyboardType="number-pad"
                        maxLength={6}
                      />
                    </View>
                    <Button
                      title={otpSent ? 'Resend' : 'Send OTP'}
                      onPress={handleSendOtp}
                      variant="outline"
                      size="sm"
                      loading={sendingOtp}
                      style={styles.otpButton}
                    />
                  </View>

                  <Input
                    label="Password"
                    placeholder="At least 8 characters"
                    leftIcon="lock-closed-outline"
                    value={password}
                    onChangeText={setPassword}
                    error={errors.password}
                    isPassword
                  />

                  <Input
                    label="Confirm Password"
                    placeholder="Re-enter your password"
                    leftIcon="lock-closed-outline"
                    value={confirmPassword}
                    onChangeText={setConfirmPassword}
                    error={errors.confirmPassword}
                    isPassword
                  />

                  <Button
                    title="Create Account"
                    onPress={handleRegister}
                    loading={loading}
                    size="lg"
                    style={styles.registerButton}
                  />
                </View>

                <View style={styles.loginRow}>
                  <Text style={styles.loginText}>Already have an account? </Text>
                  <TouchableOpacity onPress={() => onNavigate('Login')}>
                    <Text style={styles.loginLink}>Sign In</Text>
                  </TouchableOpacity>
                </View>

                <View style={styles.trustBadges}>
                  <View style={styles.trustBadge}>
                    <Ionicons name="shield-checkmark-outline" size={14} color={colors.success} />
                    <Text style={styles.trustBadgeText}>Secure Registration</Text>
                  </View>
                  <View style={styles.trustBadge}>
                    <Ionicons name="lock-closed-outline" size={14} color={colors.success} />
                    <Text style={styles.trustBadgeText}>Protected Data</Text>
                  </View>
                </View>
              </View>
            </LinearGradient>
          </View>
        </View>
      </ScrollView>
    </KeyboardAvoidingView>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },
  scrollContent: { flexGrow: 1 },
  layout: {
    flexDirection: 'row',
    minHeight: Dimensions.get('window').height,
  },

  // Left Panel
  leftPanel: {
    width: '42%',
    maxWidth: 480,
  },
  leftContent: {
    flex: 1,
    padding: spacing.xl,
    justifyContent: 'space-between',
  },
  backBtn: {
    width: 40,
    height: 40,
    borderRadius: borderRadius.sm,
    backgroundColor: 'rgba(255,255,255,0.15)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.xl,
  },
  brandSection: {
    marginBottom: spacing.xxl,
  },
  brandIcon: {
    width: 72,
    height: 72,
    borderRadius: borderRadius.lg,
    backgroundColor: 'rgba(255,255,255,0.2)',
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.md,
  },
  brandName: {
    ...typography.h1,
    color: colors.white,
    marginBottom: spacing.xs,
    fontSize: 36,
  },
  brandTagline: {
    ...typography.body,
    color: colors.primaryLight,
    lineHeight: 24,
  },
  testimonial: {
    backgroundColor: 'rgba(255,255,255,0.1)',
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    marginBottom: spacing.xxl,
  },
  testimonialText: {
    ...typography.body,
    color: colors.white,
    fontStyle: 'italic',
    marginTop: spacing.sm,
    marginBottom: spacing.sm,
    lineHeight: 24,
  },
  testimonialAuthor: {
    ...typography.bodySmall,
    color: colors.primaryLight,
    fontWeight: '600',
  },
  trustSection: {
    gap: spacing.md,
  },
  trustItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  trustText: {
    ...typography.body,
    color: colors.white,
  },

  // Right Panel
  rightPanel: {
    flex: 1,
  },
  rightBackground: {
    flex: 1,
    alignItems: 'center',
    justifyContent: 'center',
    paddingHorizontal: spacing.xl,
  },
  formContainer: {
    width: '100%',
    maxWidth: 440,
    paddingVertical: spacing.xl,
  },

  // Mobile
  mobileBackBtn: {
    width: 40,
    height: 40,
    borderRadius: borderRadius.sm,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.lg,
  },
  mobileLogoSection: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    marginBottom: spacing.xl,
  },
  mobileLogoIcon: {
    width: 48,
    height: 48,
    borderRadius: borderRadius.md,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  mobileLogoText: {
    ...typography.h2,
    color: colors.primaryDark,
  },

  // Form
  title: {
    ...typography.h1,
    color: colors.text,
    marginBottom: spacing.xs,
  },
  subtitle: {
    ...typography.body,
    color: colors.textSecondary,
    marginBottom: spacing.lg,
  },
  form: {
    gap: spacing.xs,
  },
  otpRow: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: spacing.sm,
  },
  otpButton: {
    marginBottom: spacing.md,
    minWidth: 100,
  },
  otpSentBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xs,
    marginTop: -spacing.sm,
    marginBottom: spacing.md,
  },
  otpSentText: {
    ...typography.caption,
    color: colors.success,
  },
  registerButton: {
    width: '100%',
    marginTop: spacing.sm,
  },

  // Login Row
  loginRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    marginTop: spacing.lg,
    marginBottom: spacing.lg,
  },
  loginText: {
    ...typography.body,
    color: colors.textSecondary,
  },
  loginLink: {
    ...typography.body,
    color: colors.primary,
    fontWeight: '600',
  },

  // Trust Badges
  trustBadges: {
    flexDirection: 'row',
    justifyContent: 'center',
    gap: spacing.lg,
  },
  trustBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xs,
  },
  trustBadgeText: {
    ...typography.caption,
    color: colors.textLight,
  },
});
