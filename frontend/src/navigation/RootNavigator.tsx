import React, { useState } from 'react';
import { ActivityIndicator, View } from 'react-native';
import { DefaultTheme, NavigationContainer, useNavigationContainerRef } from '@react-navigation/native';
import { createNativeStackNavigator } from '@react-navigation/native-stack';
import { useAuth } from '../context/AuthContext';
import { colors } from '../theme';
import type { RootStackParamList } from '../types';
import { linking } from './linking';
import { Header } from '../components/layout/Header';
import { AssistantBubble } from '../components/assistant/AssistantBubble';
import { screensForRole, signedOutScreens } from './roleScreens';
import { screenComponents } from './screenComponents';

const Stack = createNativeStackNavigator<RootStackParamList>();

const theme = {
  ...DefaultTheme,
  dark: false,
  colors: {
    ...DefaultTheme.colors,
    background: colors.background,
  },
};

const renderHeader = () => <Header />;

/** Auth screens draw their own layout without the top bar. */
const noHeaderScreens: string[] = ['Login', 'Register', 'ForgotPassword'];

export function RootNavigator() {
  const { isAuthenticated, isLoading, user } = useAuth();
  const navigationRef = useNavigationContainerRef<RootStackParamList>();
  const [routeName, setRouteName] = useState<string>();
  const syncRouteName = () => setRouteName(navigationRef.getCurrentRoute()?.name);

  if (isLoading) {
    return (
      <View
        style={{
          flex: 1,
          alignItems: 'center',
          justifyContent: 'center',
          backgroundColor: colors.background,
        }}
      >
        <ActivityIndicator size="large" color={colors.primary} />
      </View>
    );
  }

  return (
    <NavigationContainer
      ref={navigationRef}
      onReady={syncRouteName}
      onStateChange={syncRouteName}
      linking={linking}
      theme={theme}
      documentTitle={{ formatter: () => 'Hospital Management' }}
    >
      <View style={{ flex: 1 }}>
        <Stack.Navigator screenOptions={{ headerShown: false }}>
          {/* Only the screens the current role may use are registered. */}
          {(isAuthenticated ? screensForRole(user?.role) : signedOutScreens).map((name) => (
            <Stack.Screen
              key={name}
              name={name}
              component={screenComponents[name]}
              options={noHeaderScreens.includes(name) ? undefined : { headerShown: true, header: renderHeader }}
            />
          ))}
        </Stack.Navigator>
        {isAuthenticated ? <AssistantBubble hidden={routeName === 'Assistant'} /> : null}
      </View>
    </NavigationContainer>
  );
}
