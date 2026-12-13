import type {
  AssistantAnswer,
  AssistantImage,
  AssistantMessage,
  AccountBooking,
  DataPoint,
  Department,
  DepartmentRevenuePoint,
  DepartmentTotalStatistics,
  RevenuePoint,
  TotalStatistics,
  DoctorItem,
  Paginated,
  PaymentMethod,
  PaymentResponse,
  TransactionInfo,
  WalletInfo,
  District,
  Gender,
  MedicalRecordDetail,
  MedicalRecordGroup,
  Nation,
  PatientProfile,
  PatientProfileForm,
  Province,
  Ward,
} from '../types';

const API_BASE = process.env.EXPO_PUBLIC_API_URL ?? 'http://localhost:8080/api';

interface ApiResponse<T> {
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

export async function apiRequest<T>(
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

  forgetPassword: (phoneNumber: string) =>
    apiRequest<boolean>('/auth/forget-password', {
      method: 'POST',
      body: JSON.stringify({ phoneNumber }),
    }),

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

  changePassword: (oldPassword: string, newPassword: string, confirmNewPassword: string) =>
    apiRequest<boolean>('/auth/change-password', {
      method: 'POST',
      body: JSON.stringify({ oldPassword, newPassword, confirmNewPassword }),
    }),
};

const PROFILES = '/patients/patient-profiles';

export const patientApi = {
  list: () => apiRequest<PatientProfile[]>(PROFILES),

  // The create response is an entity, so callers reload the list instead of reading it.
  create: (form: PatientProfileForm) =>
    apiRequest<unknown>(PROFILES, { method: 'POST', body: JSON.stringify(form) }),

  update: (patientProfileId: string, form: PatientProfileForm) =>
    apiRequest<unknown>(`${PROFILES}/${patientProfileId}`, {
      method: 'PUT',
      body: JSON.stringify(form),
    }),

  remove: (patientProfileId: string) =>
    apiRequest<boolean>(`${PROFILES}/${patientProfileId}`, { method: 'DELETE' }),

  findByInfo: (fullName: string, yearOfBirth: number, provinceId: number, gender: Gender) =>
    apiRequest<PatientProfile[]>(`${PROFILES}/search-patient_code`, {
      method: 'POST',
      body: JSON.stringify({ fullName, yearOfBirth, provinceId, gender }),
    }),

  sendOtp: (patientProfileId: string, phoneNumber: string) =>
    apiRequest<boolean>(`${PROFILES}/send-otp`, {
      method: 'POST',
      body: JSON.stringify({ patientProfileId, phoneNumber }),
    }),

  addProfile: (patientProfileId: string, otp: string) =>
    apiRequest<PatientProfile>(`${PROFILES}/add-profile`, {
      method: 'POST',
      body: JSON.stringify({ patientProfileId, otp }),
    }),
};

export const addressApi = {
  provinces: () => apiRequest<Province[]>('/addresses/provinces'),
  districts: (provinceId: number) =>
    apiRequest<District[]>(`/addresses/districts?provinceId=${provinceId}`),
  wards: (districtId: number) => apiRequest<Ward[]>(`/addresses/wards?districtId=${districtId}`),
  nations: () => apiRequest<Nation[]>('/nations'),
};

export const bookingApi = {
  departments: () => apiRequest<Department[]>('/departments'),

  doctors: (departmentId: number, page = 1, limit = 10) =>
    apiRequest<Paginated<DoctorItem>>(
      `/doctors?departmentId=${departmentId}&page=${page}&limit=${limit}`
    ),

  create: (
    patientProfileId: string,
    timeSlotIds: string[],
    paymentMethod: PaymentMethod,
    pinCode?: string,
    mobile = true
  ) =>
    apiRequest<PaymentResponse>('/booking', {
      method: 'POST',
      body: JSON.stringify({ patientProfileId, timeSlotIds, paymentMethod, mobile, pinCode }),
    }),

  list: () => apiRequest<AccountBooking[]>('/booking'),
};

export const walletApi = {
  info: () => apiRequest<WalletInfo>('/wallet/wallet-info'),
};

export const transactionApi = {
  get: (transactionId: string) =>
    apiRequest<TransactionInfo | null>(`/transactions/${transactionId}`),
};

/** VNPay puts our transaction id in vnp_OrderInfo as "Thanh toan don hang:<uuid>". */
export function transactionIdFromVnPayUrl(paymentUrl: string): string | null {
  const match = /[?&]vnp_OrderInfo=([^&]*)/.exec(paymentUrl);
  if (!match) return null;
  const info = decodeURIComponent(match[1].replace(/\+/g, ' '));
  const id = info.split(':')[1];
  return id ? id.trim() : null;
}

export const recordApi = {
  list: () => apiRequest<MedicalRecordGroup[]>('/medical-records'),
  detail: (medicalRecordId: string) =>
    apiRequest<MedicalRecordDetail>(`/medical-records/${medicalRecordId}`),
};

const STATISTICS = '/admin/statistics';

/** startDate and endDate are yyyy-MM-dd. */
export const statisticsApi = {
  total: () => apiRequest<TotalStatistics>(STATISTICS),
  byDepartment: (departmentId: number) =>
    apiRequest<DepartmentTotalStatistics>(`${STATISTICS}/${departmentId}`),
  revenue: (startDate: string, endDate: string) =>
    apiRequest<{ dataPoints: RevenuePoint[] }>(
      `${STATISTICS}/revenue?startDate=${startDate}&endDate=${endDate}`
    ),
  revenueByDepartment: (departmentId: number, startDate: string, endDate: string) =>
    apiRequest<{ dataPoints: DepartmentRevenuePoint[] }>(
      `${STATISTICS}/revenue/${departmentId}?startDate=${startDate}&endDate=${endDate}`
    ),
  booking: (startDate: string, endDate: string) =>
    apiRequest<{ dataPoints: DataPoint[] }>(
      `${STATISTICS}/booking?startDate=${startDate}&endDate=${endDate}`
    ),
  bookingByDepartment: (departmentId: number, startDate: string, endDate: string) =>
    apiRequest<{ dataPoints: DataPoint[] }>(
      `${STATISTICS}/booking/${departmentId}?startDate=${startDate}&endDate=${endDate}`
    ),
};

/** Splits `data:<mime>;base64,<data>` into the shape expected by /assistant/ask. */
export function splitDataUrl(dataUrl: string): AssistantImage | null {
  const match = /^data:([^;,]+);base64,([\s\S]+)$/.exec(dataUrl);
  return match ? { mimeType: match[1], data: match[2] } : null;
}

export const assistantApi = {
  ask: (
    question: string,
    history: AssistantMessage[],
    medicalExaminationId?: string,
    image?: AssistantImage
  ) =>
    apiRequest<AssistantAnswer>('/assistant/ask', {
      method: 'POST',
      // JSON.stringify drops undefined keys, so `image` is omitted when absent.
      body: JSON.stringify({ question, history, medicalExaminationId, image }),
    }),
};
