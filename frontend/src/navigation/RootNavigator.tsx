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
import { HomeScreen } from '../screens/home/HomeScreen';
import { DashboardScreen } from '../screens/dashboard/DashboardScreen';
import { AssistantScreen } from '../screens/assistant/AssistantScreen';
import { LoginScreen } from '../screens/auth/LoginScreen';
import { RegisterScreen } from '../screens/auth/RegisterScreen';
import { ForgotPasswordScreen } from '../screens/auth/ForgotPasswordScreen';
import { AccountScreen } from '../screens/account/AccountScreen';
import { ChangePasswordScreen } from '../screens/account/ChangePasswordScreen';
import { PatientProfilesScreen } from '../screens/profiles/PatientProfilesScreen';
import { PatientProfileFormScreen } from '../screens/profiles/PatientProfileFormScreen';
import { AddProfileScreen } from '../screens/profiles/AddProfileScreen';
import { MedicalRecordsScreen } from '../screens/records/MedicalRecordsScreen';
import { MedicalRecordDetailScreen } from '../screens/records/MedicalRecordDetailScreen';
import { DepartmentListScreen } from '../screens/booking/DepartmentListScreen';
import { DoctorListScreen } from '../screens/booking/DoctorListScreen';
import { DoctorScheduleScreen } from '../screens/booking/DoctorScheduleScreen';
import { PaymentScreen } from '../screens/booking/PaymentScreen';
import { PaymentResultScreen } from '../screens/booking/PaymentResultScreen';
import { BookingListScreen } from '../screens/booking/BookingListScreen';
import { AdminStatisticsScreen } from '../screens/admin/AdminStatisticsScreen';
import { staffScreenComponents, staffScreensForRole } from './staffScreens';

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
          {isAuthenticated ? (
            <>
              <Stack.Screen name="Dashboard" component={DashboardScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="Assistant" component={AssistantScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="Account" component={AccountScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="ChangePassword" component={ChangePasswordScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="PatientProfiles" component={PatientProfilesScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="PatientProfileForm" component={PatientProfileFormScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="AddProfile" component={AddProfileScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="MedicalRecords" component={MedicalRecordsScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="MedicalRecordDetail" component={MedicalRecordDetailScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="DepartmentList" component={DepartmentListScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="DoctorList" component={DoctorListScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="DoctorSchedule" component={DoctorScheduleScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="Payment" component={PaymentScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="PaymentResult" component={PaymentResultScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="BookingList" component={BookingListScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="AdminStatistics" component={AdminStatisticsScreen} options={{ headerShown: true, header: renderHeader }} />
              {staffScreensForRole(user?.role).map((name) => (
                <Stack.Screen key={name} name={name} component={staffScreenComponents[name]} options={{ headerShown: true, header: renderHeader }} />
              ))}
              <Stack.Screen name="Home" component={HomeScreen} options={{ headerShown: true, header: renderHeader }} />
            </>
          ) : (
            <>
              <Stack.Screen name="Home" component={HomeScreen} options={{ headerShown: true, header: renderHeader }} />
              <Stack.Screen name="Login" component={LoginScreen} />
              <Stack.Screen name="Register" component={RegisterScreen} />
              <Stack.Screen name="ForgotPassword" component={ForgotPasswordScreen} />
            </>
          )}
        </Stack.Navigator>
        {isAuthenticated ? <AssistantBubble hidden={routeName === 'Assistant'} /> : null}
      </View>
    </NavigationContainer>
  );
}
