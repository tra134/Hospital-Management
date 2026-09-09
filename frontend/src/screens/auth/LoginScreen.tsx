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
import { colors, spacing, borderRadius, typography, shadows } from '../../theme';
import { Input } from '../../components/common/Input';
import { Button } from '../../components/common/Button';
import { authApi } from '../../services/api';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const isDesktop = SCREEN_WIDTH > 768;

interface LoginScreenProps {
  onLogin: (token: string) => void;
  onNavigate: (screen: string) => void;
}

export const LoginScreen: React.FC<LoginScreenProps> = ({
  onLogin,
  onNavigate,
}) => {
  const [identifier, setIdentifier] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [errors, setErrors] = useState<{ identifier?: string; password?: string }>({});

  const validate = () => {
    const newErrors: typeof errors = {};
    if (!identifier.trim()) newErrors.identifier = 'Phone number or email is required';
    if (!password.trim()) newErrors.password = 'Password is required';
    setErrors(newErrors);
    return Object.keys(newErrors).length === 0;
  };

  const handleLogin = async () => {
    if (!validate()) return;
    setLoading(true);
    try {
      const response = await authApi.login(identifier, password);
      if (response.success && response.data) {
        onLogin(response.data);
      } else {
        Alert.alert('Login Failed', response.message || 'Invalid credentials');
      }
    } catch (error) {
      Alert.alert('Error', 'Unable to connect to server. Please try again.');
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
                    Trusted healthcare for you and your family
                  </Text>
                </View>

                <View style={styles.features}>
                  {[
                    { icon: 'time-outline' as const, text: '24/7 Emergency Services' },
                    { icon: 'people-outline' as const, text: 'Expert Medical Team' },
                    { icon: 'hardware-chip-outline' as const, text: 'Advanced Equipment' },
                    { icon: 'calendar-outline' as const, text: 'Easy Online Booking' },
                  ].map((feature, i) => (
                    <View key={i} style={styles.featureRow}>
                      <View style={styles.featureIcon}>
                        <Ionicons name={feature.icon} size={18} color={colors.white} />
                      </View>
                      <Text style={styles.featureText}>{feature.text}</Text>
                    </View>
                  ))}
                </View>

                <View style={styles.statsBar}>
                  <View style={styles.statItem}>
                    <Text style={styles.statNumber}>50+</Text>
                    <Text style={styles.statLabel}>Doctors</Text>
                  </View>
                  <View style={styles.statDivider} />
                  <View style={styles.statItem}>
                    <Text style={styles.statNumber}>20+</Text>
                    <Text style={styles.statLabel}>Departments</Text>
                  </View>
                  <View style={styles.statDivider} />
                  <View style={styles.statItem}>
                    <Text style={styles.statNumber}>10k+</Text>
                    <Text style={styles.statLabel}>Patients</Text>
                  </View>
                </View>
              </View>
            </LinearGradient>
          )}

          {/* Right Panel - Login Form */}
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

                <Text style={styles.welcomeBack}>Welcome Back</Text>
                <Text style={styles.subtitle}>
                  Sign in to access your health dashboard
                </Text>

                <View style={styles.form}>
                  <Input
                    label="Phone Number or Email"
                    placeholder="Enter your phone or email"
                    leftIcon="person-outline"
                    value={identifier}
                    onChangeText={setIdentifier}
                    error={errors.identifier}
                    autoCapitalize="none"
                    keyboardType="email-address"
                  />

                  <Input
                    label="Password"
                    placeholder="Enter your password"
                    leftIcon="lock-closed-outline"
                    value={password}
                    onChangeText={setPassword}
                    error={errors.password}
                    isPassword
                  />

                  <TouchableOpacity style={styles.forgotPassword}>
                    <Text style={styles.forgotText}>Forgot Password?</Text>
                  </TouchableOpacity>

                  <Button
                    title="Sign In"
                    onPress={handleLogin}
                    loading={loading}
                    size="lg"
                    style={styles.loginButton}
                  />
                </View>

                <View style={styles.divider}>
                  <View style={styles.dividerLine} />
                  <Text style={styles.dividerText}>or continue with</Text>
                  <View style={styles.dividerLine} />
                </View>

                <View style={styles.socialSection}>
                  <TouchableOpacity style={styles.socialBtn}>
                    <Ionicons name="logo-google" size={22} color="#DB4437" />
                  </TouchableOpacity>
                  <TouchableOpacity style={styles.socialBtn}>
                    <Ionicons name="logo-apple" size={22} color={colors.black} />
                  </TouchableOpacity>
                  <TouchableOpacity style={styles.socialBtn}>
                    <Ionicons name="logo-facebook" size={22} color="#4267B2" />
                  </TouchableOpacity>
                </View>

                <View style={styles.signupRow}>
                  <Text style={styles.signupText}>Don't have an account? </Text>
                  <TouchableOpacity onPress={() => onNavigate('Register')}>
                    <Text style={styles.signupLink}>Sign Up</Text>
                  </TouchableOpacity>
                </View>

                <View style={styles.trustBadges}>
                  <View style={styles.trustBadge}>
                    <Ionicons name="shield-checkmark-outline" size={14} color={colors.success} />
                    <Text style={styles.trustText}>Secure Login</Text>
                  </View>
                  <View style={styles.trustBadge}>
                    <Ionicons name="lock-closed-outline" size={14} color={colors.success} />
                    <Text style={styles.trustText}>Encrypted</Text>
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
    width: '45%',
    maxWidth: 520,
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
  features: {
    gap: spacing.md,
    marginBottom: spacing.xxl,
  },
  featureRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  featureIcon: {
    width: 36,
    height: 36,
    borderRadius: borderRadius.sm,
    backgroundColor: 'rgba(255,255,255,0.15)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  featureText: {
    ...typography.body,
    color: colors.white,
    flex: 1,
  },
  statsBar: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(255,255,255,0.1)',
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
  },
  statItem: {
    flex: 1,
    alignItems: 'center',
  },
  statNumber: {
    ...typography.h2,
    color: colors.white,
    marginBottom: spacing.xs,
  },
  statLabel: {
    ...typography.caption,
    color: colors.primaryLight,
  },
  statDivider: {
    width: 1,
    height: 40,
    backgroundColor: 'rgba(255,255,255,0.2)',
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
    maxWidth: 420,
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
  welcomeBack: {
    ...typography.h1,
    color: colors.text,
    marginBottom: spacing.xs,
  },
  subtitle: {
    ...typography.body,
    color: colors.textSecondary,
    marginBottom: spacing.xl,
  },
  form: {
    gap: spacing.xs,
  },
  forgotPassword: {
    alignSelf: 'flex-end',
    marginBottom: spacing.md,
  },
  forgotText: {
    ...typography.bodySmall,
    color: colors.primary,
    fontWeight: '500',
  },
  loginButton: {
    width: '100%',
    marginTop: spacing.sm,
  },

  // Divider
  divider: {
    flexDirection: 'row',
    alignItems: 'center',
    marginVertical: spacing.lg,
    gap: spacing.md,
  },
  dividerLine: {
    flex: 1,
    height: 1,
    backgroundColor: colors.border,
  },
  dividerText: {
    ...typography.caption,
    color: colors.textLight,
    textTransform: 'uppercase',
    letterSpacing: 0.5,
  },

  // Social
  socialSection: {
    flexDirection: 'row',
    justifyContent: 'center',
    gap: spacing.md,
    marginBottom: spacing.xl,
  },
  socialBtn: {
    width: 52,
    height: 52,
    borderRadius: borderRadius.md,
    borderWidth: 1.5,
    borderColor: colors.border,
    alignItems: 'center',
    justifyContent: 'center',
    backgroundColor: colors.white,
  },

  // Signup
  signupRow: {
    flexDirection: 'row',
    justifyContent: 'center',
    alignItems: 'center',
    marginBottom: spacing.lg,
  },
  signupText: {
    ...typography.body,
    color: colors.textSecondary,
  },
  signupLink: {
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
  trustText: {
    ...typography.caption,
    color: colors.textLight,
  },
});
