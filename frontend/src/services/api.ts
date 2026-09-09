const API_BASE = 'http://localhost:8080/api';

interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  statusCode: number;
}

async function apiRequest<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<ApiResponse<T>> {
  const url = `${API_BASE}${endpoint}`;
  const response = await fetch(url, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...options.headers,
    },
  });
  return response.json() as Promise<ApiResponse<T>>;
}

export const authApi = {
  login: (emailOrPhoneNumber: string, passwordOrOTP: string) =>
    apiRequest<string>('/auth/login-password', {
      method: 'POST',
      body: JSON.stringify({ emailOrPhoneNumber, passwordOrOTP }),
    }),

  loginWithOtp: (emailOrPhoneNumber: string, passwordOrOTP: string) =>
    apiRequest<string>('/auth/login-otp', {
      method: 'POST',
      body: JSON.stringify({ emailOrPhoneNumber, passwordOrOTP }),
    }),

  register: (phoneNumber: string, fullName: string, password: string, otp: string) =>
    apiRequest<string>('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ phoneNumber, fullName, password, otp }),
    }),

  checkAccount: (emailOrPhoneNumber: string) =>
    apiRequest<boolean>('/auth/check-account-exist', {
      method: 'POST',
      body: JSON.stringify({ emailOrPhoneNumber }),
    }),

  sendOtp: (emailOrPhoneNumber: string) =>
    apiRequest<boolean>('/auth/send-otp', {
      method: 'POST',
      body: JSON.stringify({ emailOrPhoneNumber }),
    }),

  forgetPassword: (phoneNumber: string) =>
    apiRequest<boolean>('/auth/forget-password', {
      method: 'POST',
      body: JSON.stringify({ phoneNumber }),
    }),

  checkToken: (token: string) =>
    apiRequest<{ valid: boolean; role: string; fullName: string; phoneNumber: string }>(
      '/auth/check-token',
      { headers: { Authorization: `Bearer ${token}` } }
    ),

  checkInfo: (token: string) =>
    apiRequest<{ role: string; fullName: string; nurseType?: string }>(
      '/auth/check-info',
      { headers: { Authorization: `Bearer ${token}` } }
    ),

  logout: (token: string) =>
    apiRequest<boolean>('/auth/logout', {
      method: 'GET',
      headers: { Authorization: `Bearer ${token}` },
    }),

  changePassword: (
    token: string,
    oldPassword: string,
    newPassword: string,
    confirmNewPassword: string
  ) =>
    apiRequest<boolean>('/auth/change-password', {
      method: 'POST',
      headers: { Authorization: `Bearer ${token}` },
      body: JSON.stringify({ oldPassword, newPassword, confirmNewPassword }),
    }),
};
