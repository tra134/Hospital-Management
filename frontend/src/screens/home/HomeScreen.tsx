import React from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  Dimensions,
  TouchableOpacity,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography, shadows } from '../../theme';
import { Card } from '../../components/common/Card';
import { Button } from '../../components/common/Button';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const isDesktop = SCREEN_WIDTH > 768;

interface HomeScreenProps {
  onNavigate: (screen: string) => void;
  isAuthenticated: boolean;
}

const features = [
  {
    icon: 'calendar-outline' as const,
    title: 'Book Appointment',
    desc: 'Schedule visits with top doctors in seconds',
    color: colors.primary,
  },
  {
    icon: 'medical-outline' as const,
    title: 'Expert Doctors',
    desc: 'Access to qualified specialists across departments',
    color: '#2ECC71',
  },
  {
    icon: 'shield-checkmark-outline' as const,
    title: 'Secure & Private',
    desc: 'Your health data is protected with industry standards',
    color: '#9B59B6',
  },
  {
    icon: 'pulse-outline' as const,
    title: 'Health Tracking',
    desc: 'Monitor your medical history and prescriptions',
    color: '#F39C12',
  },
];

const departments = [
  { name: 'Cardiology', icon: 'heart-outline' as const, color: '#E74C3C', patients: '2.5k+' },
  { name: 'Neurology', icon: 'fitness-outline' as const, color: '#9B59B6', patients: '1.8k+' },
  { name: 'Orthopedics', icon: 'body-outline' as const, color: '#2ECC71', patients: '3.2k+' },
  { name: 'Pediatrics', icon: 'happy-outline' as const, color: '#F39C12', patients: '4.1k+' },
  { name: 'Dermatology', icon: 'finger-print-outline' as const, color: '#1ABC9C', patients: '1.5k+' },
  { name: 'Ophthalmology', icon: 'eye-outline' as const, color: '#3498DB', patients: '2.0k+' },
];

const whyChooseUs = [
  {
    icon: 'time-outline' as const,
    title: '24/7 Availability',
    desc: 'Round-the-clock emergency and consultation services',
  },
  {
    icon: 'people-outline' as const,
    title: 'Expert Team',
    desc: 'Board-certified doctors with years of experience',
  },
  {
    icon: 'hardware-chip-outline' as const,
    title: 'Modern Technology',
    desc: 'State-of-the-art equipment and facilities',
  },
  {
    icon: 'heart-outline' as const,
    title: 'Patient First',
    desc: 'Compassionate care tailored to your needs',
  },
];

export const HomeScreen: React.FC<HomeScreenProps> = ({
  onNavigate,
  isAuthenticated,
}) => {
  return (
    <ScrollView style={styles.container} showsVerticalScrollIndicator={false}>
      {/* Hero Section */}
      <LinearGradient
        colors={colors.gradient.hero}
        style={styles.hero}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
      >
        <View style={styles.heroContent}>
          <View style={styles.heroBadge}>
            <Ionicons name="shield-checkmark" size={14} color={colors.primaryLight} />
            <Text style={styles.heroBadgeText}>Trusted Healthcare Since 2010</Text>
          </View>
          <Text style={styles.heroTitle}>
            Your Health,{'\n'}Our Priority
          </Text>
          <Text style={styles.heroSubtitle}>
            Experience world-class medical care with our team of expert doctors
            and state-of-the-art facilities. We are committed to providing
            exceptional healthcare services.
          </Text>
          <View style={styles.heroActions}>
            <Button
              title="Book Appointment"
              onPress={() => onNavigate(isAuthenticated ? 'Dashboard' : 'Login')}
              variant="primary"
              size="lg"
              style={{ backgroundColor: colors.white }}
              textStyle={{ color: colors.primaryDark }}
            />
            <Button
              title="Learn More"
              onPress={() => {}}
              variant="outline"
              size="lg"
              style={{ borderColor: 'rgba(255,255,255,0.3)' }}
              textStyle={{ color: colors.white }}
            />
          </View>
        </View>

        <View style={styles.heroStats}>
          <View style={styles.statItem}>
            <Ionicons name="people" size={24} color={colors.primaryLight} />
            <Text style={styles.statNumber}>50+</Text>
            <Text style={styles.statLabel}>Expert Doctors</Text>
          </View>
          <View style={styles.statDivider} />
          <View style={styles.statItem}>
            <Ionicons name="medkit" size={24} color={colors.primaryLight} />
            <Text style={styles.statNumber}>20+</Text>
            <Text style={styles.statLabel}>Departments</Text>
          </View>
          <View style={styles.statDivider} />
          <View style={styles.statItem}>
            <Ionicons name="happy" size={24} color={colors.primaryLight} />
            <Text style={styles.statNumber}>10k+</Text>
            <Text style={styles.statLabel}>Happy Patients</Text>
          </View>
        </View>
      </LinearGradient>

      {/* Features Section */}
      <View style={styles.section}>
        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTitle}>Why Choose Us</Text>
          <Text style={styles.sectionSubtitle}>
            We provide comprehensive healthcare solutions with a focus on
            patient comfort and recovery
          </Text>
        </View>
        <View style={styles.featuresGrid}>
          {features.map((feature, index) => (
            <Card key={index} variant="elevated" style={styles.featureCard}>
              <View style={[styles.featureIcon, { backgroundColor: feature.color + '15' }]}>
                <Ionicons name={feature.icon} size={28} color={feature.color} />
              </View>
              <Text style={styles.featureTitle}>{feature.title}</Text>
              <Text style={styles.featureDesc}>{feature.desc}</Text>
            </Card>
          ))}
        </View>
      </View>

      {/* Departments Section */}
      <View style={[styles.section, styles.sectionAlt]}>
        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTitle}>Our Departments</Text>
          <Text style={styles.sectionSubtitle}>
            Specialized care across multiple disciplines
          </Text>
        </View>
        <ScrollView
          horizontal
          showsHorizontalScrollIndicator={false}
          contentContainerStyle={styles.departmentsScroll}
        >
          {departments.map((dept, index) => (
            <TouchableOpacity key={index} activeOpacity={0.7}>
              <Card variant="elevated" style={styles.deptCard}>
                <View
                  style={[styles.deptIcon, { backgroundColor: dept.color + '15' }]}
                >
                  <Ionicons name={dept.icon} size={32} color={dept.color} />
                </View>
                <Text style={styles.deptName}>{dept.name}</Text>
                <Text style={styles.deptPatients}>{dept.patients} Patients</Text>
              </Card>
            </TouchableOpacity>
          ))}
        </ScrollView>
      </View>

      {/* Why Choose Us - Detailed */}
      <View style={styles.section}>
        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTitle}>Our Commitment</Text>
          <Text style={styles.sectionSubtitle}>
            Excellence in healthcare through innovation and compassion
          </Text>
        </View>
        <View style={styles.commitmentGrid}>
          {whyChooseUs.map((item, index) => (
            <View key={index} style={styles.commitmentItem}>
              <View style={styles.commitmentIcon}>
                <Ionicons name={item.icon} size={24} color={colors.primary} />
              </View>
              <View style={styles.commitmentContent}>
                <Text style={styles.commitmentTitle}>{item.title}</Text>
                <Text style={styles.commitmentDesc}>{item.desc}</Text>
              </View>
            </View>
          ))}
        </View>
      </View>

      {/* CTA Section */}
      <LinearGradient
        colors={colors.gradient.primary}
        style={styles.cta}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 0 }}
      >
        <View style={styles.ctaContent}>
          <Text style={styles.ctaTitle}>Ready to Get Started?</Text>
          <Text style={styles.ctaSubtitle}>
            Book your appointment today and take the first step towards better health.
          </Text>
          <View style={styles.ctaActions}>
            <Button
              title={isAuthenticated ? 'Go to Dashboard' : 'Sign Up Now'}
              onPress={() => onNavigate(isAuthenticated ? 'Dashboard' : 'Register')}
              variant="primary"
              size="lg"
              style={{ backgroundColor: colors.white }}
              textStyle={{ color: colors.primaryDark }}
            />
            <Button
              title="Contact Us"
              onPress={() => {}}
              variant="outline"
              size="lg"
              style={{ borderColor: 'rgba(255,255,255,0.3)' }}
              textStyle={{ color: colors.white }}
            />
          </View>
        </View>
      </LinearGradient>

      {/* Footer */}
      <View style={styles.footer}>
        <View style={styles.footerContent}>
          <View style={styles.footerBrand}>
            <View style={styles.footerLogo}>
              <Ionicons name="medical" size={20} color={colors.white} />
            </View>
            <Text style={styles.footerLogoText}>MediCare</Text>
          </View>
          <Text style={styles.footerTagline}>
            Trusted healthcare for you and your family
          </Text>
          <View style={styles.footerLinks}>
            <TouchableOpacity style={styles.footerLink}>
              <Text style={styles.footerLinkText}>Privacy Policy</Text>
            </TouchableOpacity>
            <TouchableOpacity style={styles.footerLink}>
              <Text style={styles.footerLinkText}>Terms of Service</Text>
            </TouchableOpacity>
            <TouchableOpacity style={styles.footerLink}>
              <Text style={styles.footerLinkText}>Contact</Text>
            </TouchableOpacity>
          </View>
          <View style={styles.footerDivider} />
          <Text style={styles.footerCopy}>
            &copy; 2026 MediCare Hospital. All rights reserved.
          </Text>
        </View>
      </View>
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },

  // Hero
  hero: {
    paddingTop: spacing.xxl + 20,
    paddingBottom: spacing.xxl,
    paddingHorizontal: spacing.lg,
  },
  heroContent: { marginBottom: spacing.xl },
  heroBadge: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xs,
    backgroundColor: 'rgba(255,255,255,0.15)',
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.sm,
    borderRadius: borderRadius.full,
    alignSelf: 'flex-start',
    marginBottom: spacing.md,
  },
  heroBadgeText: {
    ...typography.bodySmall,
    color: colors.primaryLight,
    fontWeight: '600',
  },
  heroTitle: {
    ...typography.h1,
    color: colors.white,
    fontSize: isDesktop ? 42 : 32,
    marginBottom: spacing.md,
    lineHeight: isDesktop ? 50 : 40,
  },
  heroSubtitle: {
    ...typography.body,
    color: colors.primaryLight,
    marginBottom: spacing.lg,
    maxWidth: 500,
    lineHeight: 26,
  },
  heroActions: {
    flexDirection: isDesktop ? 'row' : 'column',
    gap: spacing.sm,
  },
  heroStats: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: 'rgba(255,255,255,0.1)',
    borderRadius: borderRadius.lg,
    padding: spacing.lg,
    gap: spacing.lg,
  },
  statItem: {
    flex: 1,
    alignItems: 'center',
    gap: spacing.xs,
  },
  statNumber: {
    ...typography.h2,
    color: colors.white,
  },
  statLabel: {
    ...typography.bodySmall,
    color: colors.primaryLight,
  },
  statDivider: {
    width: 1,
    height: 50,
    backgroundColor: 'rgba(255,255,255,0.2)',
  },

  // Sections
  section: {
    paddingVertical: spacing.xxl,
    paddingHorizontal: spacing.lg,
  },
  sectionAlt: {
    backgroundColor: colors.surfaceAlt,
  },
  sectionHeader: {
    alignItems: 'center',
    marginBottom: spacing.xl,
  },
  sectionTitle: {
    ...typography.h2,
    color: colors.text,
    textAlign: 'center',
    marginBottom: spacing.sm,
  },
  sectionSubtitle: {
    ...typography.body,
    color: colors.textSecondary,
    textAlign: 'center',
    maxWidth: 500,
    lineHeight: 24,
  },

  // Features
  featuresGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: spacing.md,
    justifyContent: 'center',
  },
  featureCard: {
    width: isDesktop ? (SCREEN_WIDTH - spacing.lg * 2 - spacing.md * 3) / 4 : (SCREEN_WIDTH - spacing.lg * 2 - spacing.md) / 2,
    alignItems: 'center',
    padding: spacing.lg,
  },
  featureIcon: {
    width: 60,
    height: 60,
    borderRadius: borderRadius.lg,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.md,
  },
  featureTitle: {
    ...typography.h3,
    color: colors.text,
    fontSize: 16,
    marginBottom: spacing.xs,
    textAlign: 'center',
  },
  featureDesc: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    textAlign: 'center',
    lineHeight: 20,
  },

  // Departments
  departmentsScroll: {
    gap: spacing.md,
    paddingHorizontal: spacing.lg,
  },
  deptCard: {
    width: 160,
    alignItems: 'center',
    padding: spacing.lg,
  },
  deptIcon: {
    width: 72,
    height: 72,
    borderRadius: borderRadius.xl,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.md,
  },
  deptName: {
    ...typography.body,
    fontWeight: '600',
    color: colors.text,
    marginBottom: spacing.xs,
  },
  deptPatients: {
    ...typography.caption,
    color: colors.textSecondary,
  },

  // Commitment
  commitmentGrid: {
    gap: spacing.md,
  },
  commitmentItem: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    gap: spacing.md,
    backgroundColor: colors.white,
    padding: spacing.lg,
    borderRadius: borderRadius.lg,
    ...shadows.sm,
  },
  commitmentIcon: {
    width: 48,
    height: 48,
    borderRadius: borderRadius.md,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
  },
  commitmentContent: {
    flex: 1,
  },
  commitmentTitle: {
    ...typography.h3,
    color: colors.text,
    fontSize: 16,
    marginBottom: spacing.xs,
  },
  commitmentDesc: {
    ...typography.bodySmall,
    color: colors.textSecondary,
    lineHeight: 20,
  },

  // CTA
  cta: {
    marginHorizontal: spacing.lg,
    marginVertical: spacing.xxl,
    borderRadius: borderRadius.xl,
    padding: spacing.xxl,
  },
  ctaContent: {
    alignItems: 'center',
  },
  ctaTitle: {
    ...typography.h2,
    color: colors.white,
    marginBottom: spacing.sm,
    textAlign: 'center',
  },
  ctaSubtitle: {
    ...typography.body,
    color: colors.primaryLight,
    textAlign: 'center',
    marginBottom: spacing.lg,
    maxWidth: 400,
    lineHeight: 24,
  },
  ctaActions: {
    flexDirection: isDesktop ? 'row' : 'column',
    gap: spacing.sm,
  },

  // Footer
  footer: {
    backgroundColor: colors.primaryDark,
    paddingVertical: spacing.xl,
    paddingHorizontal: spacing.lg,
  },
  footerContent: {
    alignItems: 'center',
    maxWidth: 600,
    alignSelf: 'center',
  },
  footerBrand: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    marginBottom: spacing.sm,
  },
  footerLogo: {
    width: 32,
    height: 32,
    borderRadius: borderRadius.sm,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  footerLogoText: {
    ...typography.h3,
    color: colors.white,
  },
  footerTagline: {
    ...typography.body,
    color: colors.primaryLight,
    marginBottom: spacing.lg,
    textAlign: 'center',
  },
  footerLinks: {
    flexDirection: 'row',
    gap: spacing.xl,
    marginBottom: spacing.lg,
  },
  footerLink: {
    paddingVertical: spacing.xs,
  },
  footerLinkText: {
    ...typography.bodySmall,
    color: colors.primaryLight,
  },
  footerDivider: {
    width: '100%',
    height: 1,
    backgroundColor: 'rgba(255,255,255,0.2)',
    marginBottom: spacing.lg,
  },
  footerCopy: {
    ...typography.caption,
    color: colors.primaryLight,
  },
});
