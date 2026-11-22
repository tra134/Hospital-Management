import type { LinkingOptions } from '@react-navigation/native';
import type { RootStackParamList } from '../types';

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
    },
  },
};
