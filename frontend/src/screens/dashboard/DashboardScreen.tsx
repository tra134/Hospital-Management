import React from 'react';
import {
  View,
  Text,
  ScrollView,
  StyleSheet,
  TouchableOpacity,
  Dimensions,
} from 'react-native';
import { LinearGradient } from 'expo-linear-gradient';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography, shadows } from '../../theme';
import { Card } from '../../components/common/Card';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const isDesktop = SCREEN_WIDTH > 768;

interface DashboardScreenProps {
  user: { fullName: string; role: string } | null;
  onLogout: () => void;
}

const quickActions = [
  { icon: 'calendar-outline' as const, label: 'Book Appointment', color: colors.primary },
  { icon: 'document-text-outline' as const, label: 'Medical Records', color: '#2ECC71' },
  { icon: 'receipt-outline' as const, label: 'Transactions', color: '#F39C12' },
  { icon: 'chatbubbles-outline' as const, label: 'Messages', color: '#9B59B6' },
];

const upcomingAppointments = [
  {
    id: '1',
    doctor: 'Dr. Sarah Johnson',
    department: 'Cardiology',
    date: 'Sep 15, 2026',
    time: '10:00 AM',
    status: 'confirmed',
  },
  {
    id: '2',
    doctor: 'Dr. Michael Chen',
    department: 'General Checkup',
    date: 'Sep 22, 2026',
    time: '2:30 PM',
    status: 'pending',
  },
];

export const DashboardScreen: React.FC<DashboardScreenProps> = ({
  user,
  onLogout,
}) => {
  const getGreeting = () => {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good Morning';
    if (hour < 18) return 'Good Afternoon';
    return 'Good Evening';
  };

  return (
    <ScrollView style={styles.container} showsVerticalScrollIndicator={false}>
      {/* Welcome Section */}
      <LinearGradient
        colors={colors.gradient.hero}
        style={styles.welcomeGradient}
        start={{ x: 0, y: 0 }}
        end={{ x: 1, y: 1 }}
      >
        <View style={styles.welcome}>
          <View style={styles.welcomeContent}>
            <Text style={styles.greeting}>{getGreeting()}</Text>
            <Text style={styles.userName}>{user?.fullName || 'User'}</Text>
            <Text style={styles.userRole}>
              {user?.role?.replace('ROLE_', '') || 'Patient'}
            </Text>
          </View>
          <TouchableOpacity style={styles.notifBtn}>
            <Ionicons name="notifications-outline" size={24} color={colors.white} />
            <View style={styles.notifBadge} />
          </TouchableOpacity>
        </View>
      </LinearGradient>

      {/* Quick Actions */}
      <View style={styles.section}>
        <Text style={styles.sectionTitle}>Quick Actions</Text>
        <View style={styles.actionsGrid}>
          {quickActions.map((action, index) => (
            <TouchableOpacity key={index} activeOpacity={0.7}>
              <Card variant="elevated" style={styles.actionCard}>
                <View
                  style={[
                    styles.actionIcon,
                    { backgroundColor: action.color + '12' },
                  ]}
                >
                  <Ionicons name={action.icon} size={28} color={action.color} />
                </View>
                <Text style={styles.actionLabel}>{action.label}</Text>
              </Card>
            </TouchableOpacity>
          ))}
        </View>
      </View>

      {/* Health Summary */}
      <View style={styles.section}>
        <Text style={styles.sectionTitle}>Health Summary</Text>
        <Card variant="elevated">
          <View style={styles.healthGrid}>
            <View style={styles.healthItem}>
              <View style={[styles.healthIcon, { backgroundColor: '#FEE2E2' }]}>
                <Ionicons name="heart" size={20} color={colors.error} />
              </View>
              <Text style={styles.healthValue}>72</Text>
              <Text style={styles.healthLabel}>Heart Rate</Text>
              <Text style={styles.healthUnit}>bpm</Text>
            </View>
            <View style={styles.healthItem}>
              <View style={[styles.healthIcon, { backgroundColor: '#E0F2FE' }]}>
                <Ionicons name="water" size={20} color={colors.primary} />
              </View>
              <Text style={styles.healthValue}>120/80</Text>
              <Text style={styles.healthLabel}>Blood Pressure</Text>
              <Text style={styles.healthUnit}>mmHg</Text>
            </View>
            <View style={styles.healthItem}>
              <View style={[styles.healthIcon, { backgroundColor: '#FEF3C7' }]}>
                <Ionicons name="thermometer" size={20} color={colors.warning} />
              </View>
              <Text style={styles.healthValue}>36.5°</Text>
              <Text style={styles.healthLabel}>Temperature</Text>
              <Text style={styles.healthUnit}>°C</Text>
            </View>
          </View>
        </Card>
      </View>

      {/* Upcoming Appointments */}
      <View style={styles.section}>
        <View style={styles.sectionHeader}>
          <Text style={styles.sectionTitle}>Upcoming Appointments</Text>
          <TouchableOpacity>
            <Text style={styles.seeAll}>See All</Text>
          </TouchableOpacity>
        </View>
        {upcomingAppointments.map((apt) => (
          <Card key={apt.id} variant="elevated" style={styles.aptCard}>
            <View style={styles.aptHeader}>
              <View style={styles.aptDoctorAvatar}>
                <Ionicons name="person" size={24} color={colors.primary} />
              </View>
              <View style={styles.aptInfo}>
                <Text style={styles.aptDoctor}>{apt.doctor}</Text>
                <Text style={styles.aptDept}>{apt.department}</Text>
              </View>
              <View
                style={[
                  styles.aptStatus,
                  apt.status === 'confirmed'
                    ? styles.statusConfirmed
                    : styles.statusPending,
                ]}
              >
                <Text
                  style={[
                    styles.aptStatusText,
                    apt.status === 'confirmed'
                      ? styles.statusTextConfirmed
                      : styles.statusTextPending,
                  ]}
                >
                  {apt.status}
                </Text>
              </View>
            </View>
            <View style={styles.aptDetails}>
              <View style={styles.aptDetail}>
                <Ionicons name="calendar-outline" size={16} color={colors.textLight} />
                <Text style={styles.aptDetailText}>{apt.date}</Text>
              </View>
              <View style={styles.aptDetail}>
                <Ionicons name="time-outline" size={16} color={colors.textLight} />
                <Text style={styles.aptDetailText}>{apt.time}</Text>
              </View>
            </View>
          </Card>
        ))}
      </View>

      {/* Recent Activity */}
      <View style={styles.section}>
        <Text style={styles.sectionTitle}>Recent Activity</Text>
        <Card variant="elevated">
          {[
            { icon: 'checkmark-circle' as const, text: 'Appointment confirmed', time: '2 hours ago', color: colors.success },
            { icon: 'document-text' as const, text: 'Lab results available', time: '1 day ago', color: colors.primary },
            { icon: 'card' as const, text: 'Payment processed', time: '3 days ago', color: colors.warning },
          ].map((activity, i) => (
            <View key={i} style={styles.activityItem}>
              <View style={[styles.activityIcon, { backgroundColor: activity.color + '15' }]}>
                <Ionicons name={activity.icon} size={18} color={activity.color} />
              </View>
              <Text style={styles.activityText}>{activity.text}</Text>
              <Text style={styles.activityTime}>{activity.time}</Text>
            </View>
          ))}
        </Card>
      </View>
    </ScrollView>
  );
};

const styles = StyleSheet.create({
  container: { flex: 1, backgroundColor: colors.background },

  // Welcome
  welcomeGradient: {
    paddingTop: spacing.lg,
    paddingBottom: spacing.xl,
    paddingHorizontal: spacing.lg,
  },
  welcome: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
  },
  welcomeContent: {
    flex: 1,
  },
  greeting: {
    ...typography.body,
    color: colors.primaryLight,
    marginBottom: spacing.xs,
  },
  userName: {
    ...typography.h2,
    color: colors.white,
    marginBottom: spacing.xs,
  },
  userRole: {
    ...typography.bodySmall,
    color: colors.primaryLight,
  },
  notifBtn: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: 'rgba(255,255,255,0.15)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  notifBadge: {
    position: 'absolute',
    top: 10,
    right: 12,
    width: 10,
    height: 10,
    borderRadius: 5,
    backgroundColor: colors.error,
    borderWidth: 2,
    borderColor: colors.primary,
  },

  // Sections
  section: {
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.lg,
    marginTop: spacing.md,
  },
  sectionHeader: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: spacing.md,
  },
  sectionTitle: {
    ...typography.h3,
    color: colors.text,
  },
  seeAll: {
    ...typography.bodySmall,
    color: colors.primary,
    fontWeight: '600',
  },

  // Quick Actions
  actionsGrid: {
    flexDirection: 'row',
    flexWrap: 'wrap',
    gap: spacing.md,
  },
  actionCard: {
    width: isDesktop ? (SCREEN_WIDTH - spacing.lg * 2 - spacing.md * 3) / 4 : (SCREEN_WIDTH - spacing.lg * 2 - spacing.md) / 2,
    alignItems: 'center',
    padding: spacing.lg,
  },
  actionIcon: {
    width: 56,
    height: 56,
    borderRadius: borderRadius.lg,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.sm,
  },
  actionLabel: {
    ...typography.bodySmall,
    fontWeight: '600',
    color: colors.text,
    textAlign: 'center',
  },

  // Health Summary
  healthGrid: {
    flexDirection: 'row',
    justifyContent: 'space-around',
  },
  healthItem: {
    alignItems: 'center',
    gap: spacing.xs,
  },
  healthIcon: {
    width: 44,
    height: 44,
    borderRadius: 22,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: spacing.xs,
  },
  healthValue: {
    ...typography.h3,
    color: colors.text,
  },
  healthLabel: {
    ...typography.caption,
    color: colors.textSecondary,
  },
  healthUnit: {
    ...typography.caption,
    color: colors.textLight,
    fontSize: 10,
  },

  // Appointments
  aptCard: {
    marginBottom: spacing.md,
  },
  aptHeader: {
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: spacing.md,
  },
  aptDoctorAvatar: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
    marginRight: spacing.md,
  },
  aptInfo: {
    flex: 1,
  },
  aptDoctor: {
    ...typography.body,
    fontWeight: '600',
    color: colors.text,
  },
  aptDept: {
    ...typography.bodySmall,
    color: colors.textSecondary,
  },
  aptStatus: {
    paddingHorizontal: spacing.sm,
    paddingVertical: spacing.xs,
    borderRadius: borderRadius.full,
  },
  statusConfirmed: {
    backgroundColor: '#E8F5E9',
  },
  statusPending: {
    backgroundColor: '#FFF3E0',
  },
  aptStatusText: {
    ...typography.caption,
    fontWeight: '600',
  },
  statusTextConfirmed: {
    color: colors.success,
  },
  statusTextPending: {
    color: colors.warning,
  },
  aptDetails: {
    flexDirection: 'row',
    gap: spacing.lg,
  },
  aptDetail: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xs,
  },
  aptDetailText: {
    ...typography.bodySmall,
    color: colors.textSecondary,
  },

  // Activity
  activityItem: {
    flexDirection: 'row',
    alignItems: 'center',
    paddingVertical: spacing.sm,
    gap: spacing.sm,
  },
  activityIcon: {
    width: 32,
    height: 32,
    borderRadius: 16,
    alignItems: 'center',
    justifyContent: 'center',
  },
  activityText: {
    ...typography.bodySmall,
    color: colors.text,
    flex: 1,
  },
  activityTime: {
    ...typography.caption,
    color: colors.textLight,
  },
});
