import type { LinkingOptions } from '@react-navigation/native';
import type { RootStackParamList } from '../types';
import { staffLinking } from './staffRoles';

export const linking: LinkingOptions<RootStackParamList> = {
  prefixes: ['hospitalmanagement://'],
  config: {
    screens: {
      Home: '',
      Login: 'login',
      Register: 'register',
      ForgotPassword: 'forgot-password',
      Dashboard: 'dashboard',
      Assistant: 'assistant',
      Account: 'account',
      ChangePassword: 'change-password',
      PatientProfiles: 'patient-profiles',
      PatientProfileForm: 'patient-profile-form',
      AddProfile: 'add-profile',
      MedicalRecords: 'medical-records',
      MedicalRecordDetail: 'medical-records/:medicalRecordId',
      DepartmentList: 'booking/departments',
      DoctorList: 'booking/doctors',
      DoctorSchedule: 'booking/schedule',
      Payment: 'booking/payment',
      PaymentResult: 'app/payment/:transactionId',
      BookingList: 'bookings',
      AdminStatistics: 'admin/statistics',
      AdminAccounts: 'admin/accounts',
      AdminStaffs: 'admin/staffs',
      AdminDepartments: 'admin/departments',
      AdminDepartmentDetail: 'admin/departments/:departmentId',
      AdminRooms: 'admin/rooms',
      AdminServices: 'admin/services',
      AdminMedicines: 'admin/medicines',
      AdminSchedules: 'admin/schedules',
      ...staffLinking,
    },
  },
};
