import React, { useState } from 'react';
import { View, Text, TouchableOpacity, StyleSheet, useWindowDimensions } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { useNavigation } from '@react-navigation/native';
import { Ionicons } from '@expo/vector-icons';
import { colors, spacing, typography, borderRadius } from '../../theme';
import { useAuth } from '../../context/AuthContext';
import type { RootNavigation } from '../../types';

export const Header: React.FC = () => {
  const insets = useSafeAreaInsets();
  const { width } = useWindowDimensions();
  const isWide = width >= 768;
  const navigation = useNavigation<RootNavigation>();
  const { user, isAuthenticated, signOut } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);

  const go = (screen: 'Home' | 'Login' | 'Register' | 'Dashboard') => {
    setMenuOpen(false);
    navigation.navigate(screen);
  };

  const links: { label: string; onPress: () => void }[] = [
    { label: 'Trang chủ', onPress: () => go('Home') },
    ...(isAuthenticated
      ? [
          { label: 'Tổng quan', onPress: () => go('Dashboard') },
          { label: user?.fullName ?? '', onPress: () => go('Dashboard') },
          {
            label: 'Đăng xuất',
            onPress: () => {
              setMenuOpen(false);
              signOut();
            },
          },
        ]
      : [
          { label: 'Đăng nhập', onPress: () => go('Login') },
          { label: 'Đăng ký', onPress: () => go('Register') },
        ]),
  ];

  return (
    <View style={[styles.container, { paddingTop: insets.top }]}>
      <View style={styles.bar}>
        <TouchableOpacity onPress={() => go('Home')} accessibilityRole="link">
          <Text style={styles.brand}>Hospital Management</Text>
        </TouchableOpacity>
        {isWide ? (
          <View style={styles.row}>
            {links.map((l) => (
              <TouchableOpacity key={l.label} onPress={l.onPress} accessibilityRole="link">
                <Text style={styles.link}>{l.label}</Text>
              </TouchableOpacity>
            ))}
          </View>
        ) : (
          <TouchableOpacity
            onPress={() => setMenuOpen((open) => !open)}
            accessibilityLabel="Mở menu"
            accessibilityRole="button"
          >
            <Ionicons name="menu-outline" size={26} color={colors.text} />
          </TouchableOpacity>
        )}
      </View>
      {!isWide && menuOpen && (
        <View style={styles.list}>
          {links.map((l) => (
            <TouchableOpacity key={l.label} onPress={l.onPress} style={styles.item}>
              <Text style={styles.link}>{l.label}</Text>
            </TouchableOpacity>
          ))}
        </View>
      )}
    </View>
  );
};

const styles = StyleSheet.create({
  container: {
    backgroundColor: colors.background,
  },
  bar: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: spacing.md,
    paddingVertical: spacing.md,
  },
  brand: { ...typography.h3, fontWeight: '800', color: colors.text },
  row: { flexDirection: 'row', alignItems: 'center', gap: spacing.lg },
  link: { ...typography.body, color: colors.text },
  list: { backgroundColor: colors.surfaceAlt, borderRadius: borderRadius.lg, marginHorizontal: spacing.md, marginBottom: spacing.sm },
  item: { paddingHorizontal: spacing.md, paddingVertical: spacing.md },
});
