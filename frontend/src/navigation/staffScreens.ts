// Staff screen registration, kept apart from RootNavigator so it can be merged into the shared
// role -> screen table: (a) staffRoleScreens, (b) staffScreenComponents, (c) staffLinking.
import type React from 'react';
import type { StaffScreenName } from './staffRoles';
import { DoctorTodayScreen } from '../screens/staff/doctor/DoctorTodayScreen';
import { DoctorPatientsScreen } from '../screens/staff/doctor/DoctorPatientsScreen';
import { DoctorExamScreen } from '../screens/staff/doctor/DoctorExamScreen';
import { DoctorPrescriptionScreen } from '../screens/staff/doctor/DoctorPrescriptionScreen';
import { NurseCheckInScreen } from '../screens/staff/nurse/NurseCheckInScreen';
import { NurseCounterBookingScreen } from '../screens/staff/nurse/NurseCounterBookingScreen';
import { CashierPaymentScreen } from '../screens/staff/cashier/CashierPaymentScreen';
import { PharmacistPrescriptionsScreen } from '../screens/staff/pharmacist/PharmacistPrescriptionsScreen';
import { PharmacistPrescriptionDetailScreen } from '../screens/staff/pharmacist/PharmacistPrescriptionDetailScreen';
import { PharmacistMedicinesScreen } from '../screens/staff/pharmacist/PharmacistMedicinesScreen';
import { SupportConversationsScreen } from '../screens/staff/support/SupportConversationsScreen';
import { SupportChatScreen } from '../screens/staff/support/SupportChatScreen';

export { staffRoleScreens, staffLinking, staffScreensForRole } from './staffRoles';
export type { StaffScreenName } from './staffRoles';

export const staffScreenComponents: Record<StaffScreenName, React.ComponentType<any>> = {
  DoctorToday: DoctorTodayScreen,
  DoctorPatients: DoctorPatientsScreen,
  DoctorExam: DoctorExamScreen,
  DoctorPrescription: DoctorPrescriptionScreen,
  NurseCheckIn: NurseCheckInScreen,
  NurseCounterBooking: NurseCounterBookingScreen,
  CashierPayment: CashierPaymentScreen,
  PharmacistPrescriptions: PharmacistPrescriptionsScreen,
  PharmacistPrescriptionDetail: PharmacistPrescriptionDetailScreen,
  PharmacistMedicines: PharmacistMedicinesScreen,
  SupportConversations: SupportConversationsScreen,
  SupportChat: SupportChatScreen,
};
