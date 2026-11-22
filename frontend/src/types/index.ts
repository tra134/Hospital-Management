import type { NativeStackNavigationProp } from '@react-navigation/native-stack';

export interface User {
  userId: string;
  fullName: string;
  phoneNumber: string;
  email?: string;
  avatar?: string;
  role: string;
  nurseType?: string;
  balance?: number;
}

export type AssistantRole = 'user' | 'assistant';
export interface AssistantMessage { role: AssistantRole; content: string; }
export interface AssistantAnswer { answer: string; sources: string[]; }

export type RootStackParamList = {
  Home: undefined;
  Login: undefined;
  Register: undefined;
  Dashboard: undefined;
  ForgotPassword: undefined;
  Assistant: { medicalExaminationId?: string } | undefined;
};

export type RootNavigation = NativeStackNavigationProp<RootStackParamList>;
