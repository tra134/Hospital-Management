import React, { useState } from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  TouchableOpacity,
  KeyboardAvoidingView,
  Platform,
  Alert,
  Dimensions,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { authApi } from '../../services/api';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const isDesktop = SCREEN_WIDTH > 768;

interface ForgotPasswordScreenProps {
  onNavigate: (screen: string) => void;
}

export const ForgotPasswordScreen: React.FC<ForgotPasswordScreenProps> = ({
  onNavigate,
}) => {
  const [phoneNumber, setPhoneNumber] = useState('');
  const [loading, setLoading] = useState(false);
  const [sent, setSent] = useState(false);

  const handleSendOtp = async () => {
    if (!phoneNumber.trim() || !/^0\d{9}$/.test(phoneNumber)) {
      Alert.alert('Invalid', 'Enter a valid phone number');
      return;
    }
    setLoading(true);
    try {
      const response = await authApi.forgetPassword(phoneNumber);
      if (response.success) {
        setSent(true);
        Alert.alert('OTP Sent', 'Check your phone for the reset code');
      } else {
        Alert.alert('Error', response.message);
      }
    } catch {
      Alert.alert('Error', 'Unable to send OTP');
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
        <LinearGradient
          colors={colors.gradient.heroSubtle}
          style={styles.background}
          start={{ x: 0, y: 0 }}
          end={{ x: 0, y: 1 }}
        >
          <View style={styles.content}>
            {/* Back Button */}
            <TouchableOpacity
              style={styles.backBtn}
              onPress={() => onNavigate('Login')}
            >
              <Ionicons name="arrow-back" size={24} color={colors.text} />
            </TouchableOpacity>

            {/* Icon */}
            <View style={styles.iconContainer}>
              <View style={styles.iconCircle}>
                <Ionicons name="key-outline" size={40} color={colors.primary} />
              </View>
            </View>

            {/* Title */}
            <Text style={styles.title}>Forgot Password?</Text>
            <Text style={styles.subtitle}>
              Enter your phone number and we'll send you a verification code to
              reset your password.
            </Text>

            {/* Form */}
            <View style={styles.form}>
              <Input
                label="Phone Number"
                placeholder="e.g., 0912345678"
                leftIcon="call-outline"
                value={phoneNumber}
                onChangeText={setPhoneNumber}
                keyboardType="phone-pad"
                maxLength={10}
              />

              <Button
                title={sent ? 'Resend OTP' : 'Send Reset Code'}
                onPress={handleSendOtp}
                loading={loading}
                size="lg"
                style={styles.submitButton}
              />
            </View>

            {/* Success Message */}
            {sent && (
              <View style={styles.successBox}>
                <Ionicons name="checkmark-circle" size={24} color={colors.success} />
                <View style={styles.successContent}>
                  <Text style={styles.successTitle}>OTP Sent!</Text>
                  <Text style={styles.successText}>
                    Use the debug endpoint to retrieve it (for testing).
                  </Text>
                </View>
              </View>
            )}

            {/* Back to Login */}
            <TouchableOpacity
              style={styles.loginLink}
              onPress={() => onNavigate('Login')}
            >
              <Ionicons name="arrow-back" size={16} color={colors.primary} />
              <Text style={styles.loginText}>Back to Sign In</Text>
            </TouchableOpacity>

            {/* Help Section */}
            <View style={styles.helpSection}>
              <Text style={styles.helpTitle}>Need Help?</Text>
              <Text style={styles.helpText}>
                If you're having trouble resetting your password, contact our
                support team for assistance.
              </Text>
              <TouchableOpacity style={styles.helpButton}>
                <Ionicons name="call-outline" size={16} color={colors.primary} />
                <Text style={styles.helpButtonText}>Contact Support</Text>
              </TouchableOpacity>
            </View>
          </View>
        </LinearGradient>
      </ScrollView>
    </KeyboardAvoidingView>
  );
};

const styles = StyleSheet.create({
  container: {
    flex: 1,
    backgroundColor: colors.background,
  },
  scrollContent: {
    flexGrow: 1,
  },
  background: {
    flex: 1,
    minHeight: Dimensions.get('window').height,
  },
  content: {
    flex: 1,
    padding: spacing.xl,
    justifyContent: 'center',
    maxWidth: 480,
    alignSelf: 'center',
    width: '100%',
  },

  // Back Button
  backBtn: {
    position: 'absolute',
    top: spacing.xl,
    left: spacing.xl,
    width: 40,
    height: 40,
    borderRadius: borderRadius.sm,
    backgroundColor: colors.surface,
    alignItems: 'center',
    justifyContent: 'center',
  },

  // Icon
  iconContainer: {
    alignItems: 'center',
    marginBottom: spacing.xl,
  },
  iconCircle: {
    width: 96,
    height: 96,
    borderRadius: 48,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
    borderColor: colors.primary,
    borderStyle: 'dashed',
  },

  // Title
  title: {
    ...typography.h2,
    color: colors.text,
    textAlign: 'center',
    marginBottom: spacing.sm,
  },
  subtitle: {
    ...typography.body,
    color: colors.textSecondary,
    textAlign: 'center',
    marginBottom: spacing.xl,
    lineHeight: 24,
  },

  // Form
  form: {
    gap: spacing.xs,
    marginBottom: spacing.lg,
  },
  submitButton: {
    width: '100%',
    marginTop: spacing.sm,
  },

  // Success
  successBox: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    backgroundColor: '#E8F5E9',
    padding: spacing.md,
    borderRadius: borderRadius.md,
    marginBottom: spacing.lg,
    gap: spacing.sm,
  },
  successContent: {
    flex: 1,
  },
  successTitle: {
    ...typography.body,
    color: colors.success,
    fontWeight: '600',
    marginBottom: spacing.xs,
  },
  successText: {
    ...typography.bodySmall,
    color: colors.success,
  },

  // Login Link
  loginLink: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: spacing.xs,
    marginTop: spacing.lg,
    marginBottom: spacing.xl,
  },
  loginText: {
    ...typography.body,
    color: colors.primary,
    fontWeight: '600',
  },

  // Help Section
  helpSection: {
    backgroundColor: colors.surface,
    padding: spacing.lg,
    borderRadius: borderRadius.lg,
    alignItems: 'center',
  },
  helpTitle: {
    ...typography.h3,
    color: colors.text,
    marginBottom: spacing.xs,
  },
  helpText: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    textAlign: 'center',
    marginBottom: spacing.md,
    lineHeight: 20,
  },
  helpButton: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xs,
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.md,
    borderWidth: 1,
    borderColor: colors.primary,
  },
  helpButtonText: {
    ...typography.bodySmall,
    color: colors.primary,
    fontWeight: '600',
  },
});
