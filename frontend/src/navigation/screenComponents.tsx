import type React from 'react';
import type { ScreenName } from './roleScreens';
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
import { AdminAccountsScreen } from '../screens/admin/AdminAccountsScreen';
import { AdminStaffsScreen } from '../screens/admin/AdminStaffsScreen';
import { AdminDepartmentsScreen } from '../screens/admin/AdminDepartmentsScreen';
import { AdminDepartmentDetailScreen } from '../screens/admin/AdminDepartmentDetailScreen';
import { AdminRoomsScreen } from '../screens/admin/AdminRoomsScreen';
import { AdminServicesScreen } from '../screens/admin/AdminServicesScreen';
import { AdminMedicinesScreen } from '../screens/admin/AdminMedicinesScreen';
import { AdminSchedulesScreen } from '../screens/admin/AdminSchedulesScreen';
import { staffScreenComponents } from './staffScreens';

/**
 * Component for every route. Which routes a role may open is decided in `roleScreens.ts`;
 * a new screen needs an entry here, in `RootStackParamList` and in a role list.
 */
export const screenComponents: Record<ScreenName, React.ComponentType<any>> = {
  // Shared and signed-out
  Home: HomeScreen,
  Login: LoginScreen,
  Register: RegisterScreen,
  ForgotPassword: ForgotPasswordScreen,
  Dashboard: DashboardScreen,
  Assistant: AssistantScreen,
  ChangePassword: ChangePasswordScreen,

  // Patient
  Account: AccountScreen,
  PatientProfiles: PatientProfilesScreen,
  PatientProfileForm: PatientProfileFormScreen,
  AddProfile: AddProfileScreen,
  MedicalRecords: MedicalRecordsScreen,
  MedicalRecordDetail: MedicalRecordDetailScreen,
  DepartmentList: DepartmentListScreen,
  DoctorList: DoctorListScreen,
  DoctorSchedule: DoctorScheduleScreen,
  Payment: PaymentScreen,
  PaymentResult: PaymentResultScreen,
  BookingList: BookingListScreen,

  // Admin
  AdminStatistics: AdminStatisticsScreen,
  AdminAccounts: AdminAccountsScreen,
  AdminStaffs: AdminStaffsScreen,
  AdminDepartments: AdminDepartmentsScreen,
  AdminDepartmentDetail: AdminDepartmentDetailScreen,
  AdminRooms: AdminRoomsScreen,
  AdminServices: AdminServicesScreen,
  AdminMedicines: AdminMedicinesScreen,
  AdminSchedules: AdminSchedulesScreen,

  // Staff
  ...staffScreenComponents,
};
