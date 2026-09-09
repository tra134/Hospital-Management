import React, { useState, useEffect } from 'react';
import { View, StyleSheet, Platform, StatusBar } from 'react-native';
import { SafeAreaProvider, SafeAreaView } from 'react-native-safe-area-context';
import { Header } from './src/components/layout/Header';
import { HomeScreen } from './src/screens/home/HomeScreen';
import { LoginScreen } from './src/screens/auth/LoginScreen';
import { RegisterScreen } from './src/screens/auth/RegisterScreen';
import { DashboardScreen } from './src/screens/dashboard/DashboardScreen';
import { ForgotPasswordScreen } from './src/screens/auth/ForgotPasswordScreen';
import { authApi } from './src/services/api';
import { colors } from './src/theme';
import type { User } from './src/types';

type Screen = 'Home' | 'Login' | 'Register' | 'Dashboard' | 'ForgotPassword';

export default function App() {
  const [currentScreen, setCurrentScreen] = useState<Screen>('Home');
  const [user, setUser] = useState<User | null>(null);
  const [token, setToken] = useState<string | null>(null);
  const [isLoading, setIsLoading] = useState(true);

  useEffect(() => {
    checkStoredAuth();
  }, []);

  const checkStoredAuth = async () => {
    try {
      if (Platform.OS === 'web') {
        const stored = localStorage.getItem('auth_token');
        if (stored) {
          setToken(stored);
          const response = await authApi.checkInfo(stored);
          if (response.success && response.data) {
            setUser({
              userId: '',
              fullName: response.data.fullName,
              phoneNumber: '',
              role: response.data.role,
              nurseType: response.data.nurseType,
            });
            setCurrentScreen('Dashboard');
          } else {
            localStorage.removeItem('auth_token');
          }
        }
      }
    } catch {
      // ignore
    } finally {
      setIsLoading(false);
    }
  };

  const handleLogin = async (newToken: string) => {
    setToken(newToken);
    if (Platform.OS === 'web') {
      localStorage.setItem('auth_token', newToken);
    }
    try {
      const response = await authApi.checkInfo(newToken);
      if (response.success && response.data) {
        setUser({
          userId: '',
          fullName: response.data.fullName,
          phoneNumber: '',
          role: response.data.role,
          nurseType: response.data.nurseType,
        });
      }
    } catch {
      // ignore
    }
    setCurrentScreen('Dashboard');
  };

  const handleLogout = async () => {
    if (token) {
      try {
        await authApi.logout(token);
      } catch {
        // ignore
      }
    }
    setToken(null);
    setUser(null);
    if (Platform.OS === 'web') {
      localStorage.removeItem('auth_token');
    }
    setCurrentScreen('Home');
  };

  const handleNavigate = (screen: string) => {
    setCurrentScreen(screen as Screen);
  };

  const renderScreen = () => {
    switch (currentScreen) {
      case 'Login':
        return <LoginScreen onLogin={handleLogin} onNavigate={handleNavigate} />;
      case 'Register':
        return <RegisterScreen onRegister={handleLogin} onNavigate={handleNavigate} />;
      case 'Dashboard':
        return <DashboardScreen user={user} onLogout={handleLogout} />;
      case 'ForgotPassword':
        return <ForgotPasswordScreen onNavigate={handleNavigate} />;
      default:
        return <HomeScreen onNavigate={handleNavigate} isAuthenticated={!!token} />;
    }
  };

  if (isLoading) {
    return (
      <View style={styles.loading}>
        <StatusBar barStyle="dark-content" backgroundColor={colors.background} />
      </View>
    );
  }

  return (
    <SafeAreaProvider>
      <SafeAreaView style={styles.safe} edges={['top']}>
        <StatusBar barStyle="dark-content" backgroundColor={colors.background} />
        <View style={styles.container}>
          <Header
            isAuthenticated={!!token}
            user={user}
            onLogin={() => setCurrentScreen('Login')}
            onLogout={handleLogout}
            onNavigate={handleNavigate}
            currentScreen={currentScreen}
          />
          <View style={styles.content}>{renderScreen()}</View>
        </View>
      </SafeAreaView>
    </SafeAreaProvider>
  );
}

const styles = StyleSheet.create({
  safe: { flex: 1, backgroundColor: colors.background },
  container: { flex: 1, backgroundColor: colors.background },
  content: { flex: 1 },
  loading: { flex: 1, backgroundColor: colors.background },
});
