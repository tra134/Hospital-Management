const API_BASE = process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080/api';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  statusCode: number;
}

export class ApiError extends Error {
  status?: number;

  constructor(message: string, status?: number) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

let currentToken: string | null = null;
let unauthorizedHandler: (() => void) | null = null;

export function setApiToken(token: string | null) {
  currentToken = token;
}

export function setUnauthorizedHandler(fn: (() => void) | null) {
  unauthorizedHandler = fn;
}

async function apiRequest<T>(
  endpoint: string,
  options: RequestInit = {}
): Promise<ApiResponse<T>> {
  const url = `${API_BASE}${endpoint}`;
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...(options.headers as Record<string, string> | undefined),
  };
  if (currentToken && !headers.Authorization) {
    headers.Authorization = `Bearer ${currentToken}`;
  }

  let response: Response;
  try {
    response = await fetch(url, { ...options, headers });
  } catch {
    throw new ApiError('Không thể kết nối đến máy chủ. Vui lòng thử lại.');
  }

  let body: ApiResponse<T>;
  try {
    body = (await response.json()) as ApiResponse<T>;
  } catch {
    throw new ApiError('Máy chủ trả về dữ liệu không hợp lệ.', response.status);
  }

  if (response.status === 401 && headers.Authorization) {
    unauthorizedHandler?.();
  }
  return body;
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
    apiRequest<{ role: string; fullName: string; nurseType?: string | null }>(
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
