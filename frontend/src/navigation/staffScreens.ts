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
import { LabQueueScreen } from '../screens/staff/lab/LabQueueScreen';
import { LabCompleteScreen } from '../screens/staff/lab/LabCompleteScreen';
import { InpatientRoomsScreen } from '../screens/staff/inpatient/InpatientRoomsScreen';
import { InpatientBedsScreen } from '../screens/staff/inpatient/InpatientBedsScreen';
import { InpatientPatientScreen } from '../screens/staff/inpatient/InpatientPatientScreen';
import { NurseQueueScreen } from '../screens/staff/nurse/NurseQueueScreen';
import { DoctorTestsScreen } from '../screens/staff/doctor/DoctorTestsScreen';
import { DoctorAdmissionScreen } from '../screens/staff/doctor/DoctorAdmissionScreen';
import { DoctorHistoryScreen } from '../screens/staff/doctor/DoctorHistoryScreen';
import { HeadDoctorScheduleScreen } from '../screens/staff/head/HeadDoctorScheduleScreen';
import { HeadNurseScheduleScreen } from '../screens/staff/head/HeadNurseScheduleScreen';
import { DepartmentTransfersScreen } from '../screens/staff/transfer/DepartmentTransfersScreen';
import { DoctorInpatientsScreen } from '../screens/staff/doctor/DoctorInpatientsScreen';
import { DoctorTransferScreen } from '../screens/staff/transfer/DoctorTransferScreen';
import { StaffNotificationsScreen } from '../screens/staff/notifications/StaffNotificationsScreen';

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
  LabQueue: LabQueueScreen,
  LabComplete: LabCompleteScreen,
  InpatientRooms: InpatientRoomsScreen,
  InpatientBeds: InpatientBedsScreen,
  InpatientPatient: InpatientPatientScreen,
  NurseQueue: NurseQueueScreen,
  DoctorTests: DoctorTestsScreen,
  DoctorAdmission: DoctorAdmissionScreen,
  DoctorHistory: DoctorHistoryScreen,
  HeadDoctorSchedule: HeadDoctorScheduleScreen,
  HeadNurseSchedule: HeadNurseScheduleScreen,
  DepartmentTransfers: DepartmentTransfersScreen,
  DoctorInpatients: DoctorInpatientsScreen,
  DoctorTransfer: DoctorTransferScreen,
  StaffNotifications: StaffNotificationsScreen,
};
