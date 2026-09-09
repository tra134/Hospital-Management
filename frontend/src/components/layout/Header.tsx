import React, { useState } from 'react';
import {
  View,
  Text,
  TouchableOpacity,
  StyleSheet,
  Animated,
  Dimensions,
  Pressable,
  Platform,
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, borderRadius, typography, shadows } from '../../theme';

const { width: SCREEN_WIDTH } = Dimensions.get('window');
const isDesktop = SCREEN_WIDTH > 768;

interface HeaderProps {
  isAuthenticated: boolean;
  user?: { fullName: string; role: string } | null;
  onLogin: () => void;
  onLogout: () => void;
  onNavigate: (screen: string) => void;
  currentScreen?: string;
}

export const Header: React.FC<HeaderProps> = ({
  isAuthenticated,
  user,
  onLogin,
  onLogout,
  onNavigate,
  currentScreen = 'Home',
}) => {
  const [menuOpen, setMenuOpen] = useState(false);
  const slideAnim = React.useRef(new Animated.Value(SCREEN_WIDTH)).current;
  const fadeAnim = React.useRef(new Animated.Value(0)).current;

  const toggleMenu = () => {
    if (menuOpen) {
      Animated.parallel([
        Animated.timing(slideAnim, {
          toValue: SCREEN_WIDTH,
          duration: 300,
          useNativeDriver: true,
        }),
        Animated.timing(fadeAnim, {
          toValue: 0,
          duration: 300,
          useNativeDriver: true,
        }),
      ]).start(() => setMenuOpen(false));
    } else {
      setMenuOpen(true);
      Animated.parallel([
        Animated.timing(slideAnim, {
          toValue: 0,
          duration: 300,
          useNativeDriver: true,
        }),
        Animated.timing(fadeAnim, {
          toValue: 1,
          duration: 300,
          useNativeDriver: true,
        }),
      ]).start();
    }
  };

  const navItems = [
    { label: 'Home', screen: 'Home', icon: 'home-outline' as const },
    { label: 'Departments', screen: 'Home', icon: 'medkit-outline' as const },
    { label: 'Doctors', screen: 'Home', icon: 'people-outline' as const },
    { label: 'Services', screen: 'Home', icon: 'fitness-outline' as const },
    { label: 'About', screen: 'Home', icon: 'information-circle-outline' as const },
    { label: 'Contact', screen: 'Home', icon: 'call-outline' as const },
  ];

  const menuActions = isAuthenticated
    ? [
        { label: 'Dashboard', screen: 'Dashboard', icon: 'grid-outline' as const },
        { label: 'My Appointments', screen: 'Dashboard', icon: 'calendar-outline' as const },
        { label: 'Medical Records', screen: 'Dashboard', icon: 'document-text-outline' as const },
        { label: 'Profile', screen: 'Dashboard', icon: 'person-outline' as const },
      ]
    : [];

  const getGreeting = () => {
    const hour = new Date().getHours();
    if (hour < 12) return 'Good Morning';
    if (hour < 18) return 'Good Afternoon';
    return 'Good Evening';
  };

  return (
    <>
      <View style={styles.header}>
        <View style={styles.headerInner}>
          {/* Logo */}
          <TouchableOpacity
            style={styles.logo}
            onPress={() => onNavigate('Home')}
            activeOpacity={0.7}
          >
            <View style={styles.logoIcon}>
              <Ionicons name="medical" size={22} color={colors.white} />
            </View>
            <View style={styles.logoTextContainer}>
              <Text style={styles.logoText}>MediCare</Text>
              <Text style={styles.logoTagline}>Hospital</Text>
            </View>
          </TouchableOpacity>

          {/* Desktop Navigation */}
          {isDesktop && (
            <View style={styles.navDesktop}>
              {navItems.map((item) => (
                <TouchableOpacity
                  key={item.screen + item.label}
                  style={[
                    styles.navItem,
                    currentScreen === item.label && styles.navItemActive,
                  ]}
                  onPress={() => onNavigate(item.screen)}
                >
                  <Text
                    style={[
                      styles.navText,
                      currentScreen === item.label && styles.navTextActive,
                    ]}
                  >
                    {item.label}
                  </Text>
                </TouchableOpacity>
              ))}
            </View>
          )}

          {/* Actions - Top Right */}
          <View style={styles.actions}>
            {isAuthenticated ? (
              <View style={styles.userSection}>
                <View style={styles.avatarCircle}>
                  <Text style={styles.avatarText}>
                    {user?.fullName?.charAt(0) || 'U'}
                  </Text>
                </View>
                {isDesktop && (
                  <View style={styles.userInfo}>
                    <Text style={styles.userName} numberOfLines={1}>
                      {user?.fullName || 'User'}
                    </Text>
                    <Text style={styles.userRole}>
                      {user?.role?.replace('ROLE_', '') || 'Patient'}
                    </Text>
                  </View>
                )}
                <TouchableOpacity onPress={onLogout} style={styles.logoutBtn}>
                  <Ionicons name="log-out-outline" size={20} color={colors.error} />
                </TouchableOpacity>
              </View>
            ) : (
              <TouchableOpacity style={styles.loginBtn} onPress={onLogin}>
                <Ionicons name="log-in-outline" size={18} color={colors.primary} />
                <Text style={styles.loginText}>Login</Text>
              </TouchableOpacity>
            )}

            {/* Hamburger Menu */}
            <TouchableOpacity style={styles.menuBtn} onPress={toggleMenu}>
              <Ionicons
                name={menuOpen ? 'close' : 'menu'}
                size={24}
                color={colors.text}
              />
            </TouchableOpacity>
          </View>
        </View>
      </View>

      {/* Slide-in Sidebar Menu */}
      {menuOpen && (
        <Pressable style={styles.overlay} onPress={toggleMenu}>
          <Animated.View
            style={[
              styles.sideMenu,
              { transform: [{ translateX: slideAnim }] },
            ]}
          >
            {/* Menu Header */}
            <View style={styles.menuHeader}>
              <View style={styles.menuLogo}>
                <View style={styles.menuLogoIcon}>
                  <Ionicons name="medical" size={20} color={colors.white} />
                </View>
                <Text style={styles.menuLogoText}>MediCare</Text>
              </View>
              {isAuthenticated && (
                <View style={styles.menuUserProfile}>
                  <View style={styles.menuAvatar}>
                    <Text style={styles.menuAvatarText}>
                      {user?.fullName?.charAt(0) || 'U'}
                    </Text>
                  </View>
                  <View>
                    <Text style={styles.menuUserName}>{user?.fullName || 'User'}</Text>
                    <Text style={styles.menuUserGreeting}>{getGreeting()}</Text>
                  </View>
                </View>
              )}
            </View>

            {/* Navigation Items */}
            <View style={styles.menuSection}>
              <Text style={styles.menuSectionTitle}>Navigation</Text>
              {navItems.map((item) => (
                <TouchableOpacity
                  key={item.screen + item.label + 'menu'}
                  style={[
                    styles.menuItem,
                    currentScreen === item.label && styles.menuItemActive,
                  ]}
                  onPress={() => {
                    onNavigate(item.screen);
                    toggleMenu();
                  }}
                >
                  <View style={styles.menuItemIcon}>
                    <Ionicons name={item.icon} size={20} color={colors.primary} />
                  </View>
                  <Text style={styles.menuItemText}>{item.label}</Text>
                  <Ionicons name="chevron-forward" size={16} color={colors.textLight} />
                </TouchableOpacity>
              ))}
            </View>

            {/* User Actions */}
            {isAuthenticated && menuActions.length > 0 && (
              <View style={styles.menuSection}>
                <Text style={styles.menuSectionTitle}>Quick Actions</Text>
                {menuActions.map((item) => (
                  <TouchableOpacity
                    key={item.screen + item.label + 'action'}
                    style={styles.menuItem}
                    onPress={() => {
                      onNavigate(item.screen);
                      toggleMenu();
                    }}
                  >
                    <View style={styles.menuItemIcon}>
                      <Ionicons name={item.icon} size={20} color={colors.secondary} />
                    </View>
                    <Text style={styles.menuItemText}>{item.label}</Text>
                    <Ionicons name="chevron-forward" size={16} color={colors.textLight} />
                  </TouchableOpacity>
                ))}
              </View>
            )}

            {/* Bottom Actions */}
            <View style={styles.menuBottom}>
              {isAuthenticated ? (
                <TouchableOpacity
                  style={styles.menuLogoutBtn}
                  onPress={() => {
                    onLogout();
                    toggleMenu();
                  }}
                >
                  <Ionicons name="log-out-outline" size={20} color={colors.error} />
                  <Text style={[styles.menuItemText, { color: colors.error }]}>
                    Logout
                  </Text>
                </TouchableOpacity>
              ) : (
                <TouchableOpacity
                  style={styles.menuLoginBtn}
                  onPress={() => {
                    onLogin();
                    toggleMenu();
                  }}
                >
                  <Ionicons name="log-in-outline" size={20} color={colors.white} />
                  <Text style={styles.menuLoginText}>Sign In</Text>
                </TouchableOpacity>
              )}

              <View style={styles.menuFooter}>
                <Text style={styles.menuFooterText}>MediCare Hospital</Text>
                <Text style={styles.menuFooterSubtext}>Trusted Healthcare</Text>
              </View>
            </View>
          </Animated.View>
        </Pressable>
      )}
    </>
  );
};

const styles = StyleSheet.create({
  header: {
    backgroundColor: colors.white,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderLight,
    ...shadows.sm,
    zIndex: 50,
  },
  headerInner: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    maxWidth: 1400,
    alignSelf: 'center',
    width: '100%',
  },

  // Logo
  logo: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm },
  logoIcon: {
    width: 40,
    height: 40,
    borderRadius: borderRadius.sm,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
  },
  logoTextContainer: { marginLeft: spacing.xs },
  logoText: {
    ...typography.h3,
    color: colors.primaryDark,
    fontSize: 20,
  },
  logoTagline: {
    ...typography.caption,
    color: colors.textSecondary,
    marginTop: -2,
  },

  // Desktop Navigation
  navDesktop: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xl,
  },
  navItem: {
    paddingVertical: spacing.xs,
    paddingHorizontal: spacing.xs,
  },
  navItemActive: {
    borderBottomWidth: 2,
    borderBottomColor: colors.primary,
  },
  navText: {
    ...typography.body,
    color: colors.textSecondary,
    fontSize: 15,
  },
  navTextActive: {
    color: colors.primary,
    fontWeight: '600',
  },

  // Actions
  actions: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
  },
  userSection: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
  },
  avatarCircle: {
    width: 38,
    height: 38,
    borderRadius: 19,
    backgroundColor: colors.primaryLight,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
    borderColor: colors.primary,
  },
  avatarText: {
    ...typography.bodySmall,
    color: colors.primaryDark,
    fontWeight: '700',
    fontSize: 16,
  },
  userInfo: {
    marginRight: spacing.xs,
  },
  userName: {
    ...typography.bodySmall,
    color: colors.text,
    fontWeight: '600',
    maxWidth: 120,
  },
  userRole: {
    ...typography.caption,
    color: colors.textSecondary,
  },
  logoutBtn: {
    padding: spacing.sm,
    borderRadius: borderRadius.sm,
    backgroundColor: '#FEE2E2',
  },
  loginBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.xs,
    paddingVertical: spacing.sm,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.md,
    backgroundColor: colors.primary,
  },
  loginText: {
    ...typography.button,
    color: colors.white,
    fontSize: 14,
  },
  menuBtn: {
    padding: spacing.sm,
    borderRadius: borderRadius.sm,
    backgroundColor: colors.surfaceAlt,
  },

  // Overlay
  overlay: {
    position: 'absolute',
    top: 0,
    left: 0,
    right: 0,
    bottom: 0,
    backgroundColor: 'rgba(0, 0, 0, 0.5)',
    zIndex: 100,
  },

  // Side Menu
  sideMenu: {
    position: 'absolute',
    top: 0,
    right: 0,
    bottom: 0,
    width: Math.min(SCREEN_WIDTH * 0.85, 360),
    backgroundColor: colors.white,
    zIndex: 101,
    ...shadows.lg,
  },

  // Menu Header
  menuHeader: {
    backgroundColor: colors.primaryDark,
    paddingTop: spacing.xxl + 20,
    paddingBottom: spacing.lg,
    paddingHorizontal: spacing.lg,
  },
  menuLogo: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.sm,
    marginBottom: spacing.lg,
  },
  menuLogoIcon: {
    width: 36,
    height: 36,
    borderRadius: borderRadius.sm,
    backgroundColor: 'rgba(255,255,255,0.2)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  menuLogoText: {
    ...typography.h3,
    color: colors.white,
  },
  menuUserProfile: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    backgroundColor: 'rgba(255,255,255,0.1)',
    padding: spacing.md,
    borderRadius: borderRadius.md,
  },
  menuAvatar: {
    width: 48,
    height: 48,
    borderRadius: 24,
    backgroundColor: colors.primary,
    alignItems: 'center',
    justifyContent: 'center',
    borderWidth: 2,
    borderColor: colors.white,
  },
  menuAvatarText: {
    ...typography.h3,
    color: colors.white,
  },
  menuUserName: {
    ...typography.body,
    color: colors.white,
    fontWeight: '600',
  },
  menuUserGreeting: {
    ...typography.caption,
    color: colors.primaryLight,
  },

  // Menu Sections
  menuSection: {
    paddingTop: spacing.md,
    paddingBottom: spacing.sm,
  },
  menuSectionTitle: {
    ...typography.caption,
    color: colors.textLight,
    fontWeight: '600',
    textTransform: 'uppercase',
    letterSpacing: 1,
    paddingHorizontal: spacing.lg,
    marginBottom: spacing.sm,
  },

  // Menu Items
  menuItem: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingHorizontal: spacing.lg,
    paddingVertical: spacing.md,
    borderBottomWidth: 1,
    borderBottomColor: colors.borderLight,
  },
  menuItemActive: {
    backgroundColor: colors.surfaceAlt,
    borderLeftWidth: 3,
    borderLeftColor: colors.primary,
  },
  menuItemIcon: {
    width: 36,
    height: 36,
    borderRadius: borderRadius.sm,
    backgroundColor: colors.surfaceAlt,
    alignItems: 'center',
    justifyContent: 'center',
  },
  menuItemText: {
    ...typography.body,
    color: colors.text,
    flex: 1,
  },

  // Menu Bottom
  menuBottom: {
    position: 'absolute',
    bottom: 0,
    left: 0,
    right: 0,
    padding: spacing.lg,
    backgroundColor: colors.surfaceAlt,
    borderTopWidth: 1,
    borderTopColor: colors.borderLight,
  },
  menuLogoutBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: spacing.md,
    paddingVertical: spacing.md,
    paddingHorizontal: spacing.md,
    borderRadius: borderRadius.md,
    backgroundColor: '#FEE2E2',
    marginBottom: spacing.md,
  },
  menuLoginBtn: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: spacing.sm,
    paddingVertical: spacing.md,
    borderRadius: borderRadius.md,
    backgroundColor: colors.primary,
    marginBottom: spacing.md,
  },
  menuLoginText: {
    ...typography.button,
    color: colors.white,
  },
  menuFooter: {
    alignItems: 'center',
  },
  menuFooterText: {
    ...typography.caption,
    color: colors.textSecondary,
    fontWeight: '600',
  },
  menuFooterSubtext: {
    ...typography.caption,
    color: colors.textLight,
    fontSize: 11,
  },
});
