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

export interface AuthState {
  user: User | null;
  token: string | null;
  isLoading: boolean;
  isAuthenticated: boolean;
}

export type RootStackParamList = {
  Home: undefined;
  Login: undefined;
  Register: undefined;
  Dashboard: undefined;
  ForgotPassword: undefined;
};

export type RootNavigation = NativeStackNavigationProp<RootStackParamList>;
