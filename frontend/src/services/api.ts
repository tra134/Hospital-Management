import type {
  AdminAccount,
  AdminDepartment,
  AdminDoctorSchedule,
  AdminMedicine,
  AdminPage,
  AdminRoom,
  AdminService,
  AdminStaff,
  BackendRole,
  DepartmentMember,
  MedicineForm,
  RoomForm,
  RoomType,
  ServiceType,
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
  FollowUpReminder,
  Gender,
  MedicalRecordDetail,
  MedicalRecordGroup,
  Nation,
  PatientProfile,
  PatientProfileForm,
  Province,
  Ward,
} from '../types';
import type { DemoRole } from '../utils/demoLogin';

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
  // A FormData body needs the runtime to set the multipart boundary, so no JSON content type then.
  const isForm = typeof FormData !== 'undefined' && options.body instanceof FormData;
  const headers: Record<string, string> = {
    ...(isForm ? {} : { 'Content-Type': 'application/json' }),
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

/** Returns `data`, or throws the backend message when `success` is false. */
export function unwrap<T>(response: ApiResponse<T>): T {
  if (!response.success) throw new ApiError(response.message || 'Đã có lỗi xảy ra', response.statusCode);
  return response.data;
}

type QueryValue = string | number | boolean | (string | number | boolean)[] | undefined;

/** Builds `?a=1&b=x&b=y`. Arrays repeat the key; undefined values and empty arrays are left out. */
export function toQuery(params: Record<string, QueryValue>): string {
  const parts: string[] = [];
  for (const [key, value] of Object.entries(params)) {
    if (value === undefined) continue;
    for (const v of Array.isArray(value) ? value : [value]) {
      parts.push(`${encodeURIComponent(key)}=${encodeURIComponent(String(v))}`);
    }
  }
  return parts.length ? `?${parts.join('&')}` : '';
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

  /** Only answers when the backend runs with APP_DEMO_ENABLED=true; returns a token like `login`. */
  demoLogin: (role: DemoRole) =>
    apiRequest<string>('/auth/demo-login', {
      method: 'POST',
      body: JSON.stringify({ role }),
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

export const followUpApi = {
  list: () => apiRequest<FollowUpReminder[]>('/patients/follow-ups'),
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

/** Shared filters of the admin `/filtered` endpoints. `page` is 0-based. */
export interface AdminListQuery {
  search: string;
  page: number;
  limit: number;
  /** Values of the `deleted` column to include; undefined means both. */
  deleted?: boolean[];
}

const ADMIN = '/admin';

async function adminPage<T, K extends string>(
  endpoint: string,
  key: K,
  params: Record<string, QueryValue>
): Promise<AdminPage<T>> {
  const data = unwrap(
    await apiRequest<Record<K, T[]> & { total: number }>(`${endpoint}${toQuery(params)}`)
  );
  return { items: data[key] ?? [], total: data.total ?? 0 };
}

const send = (endpoint: string, method: 'POST' | 'PUT' | 'DELETE', body?: unknown) =>
  apiRequest<unknown>(endpoint, {
    method,
    body: body === undefined ? undefined : JSON.stringify(body),
  }).then(unwrap);

export const adminApi = {
  accounts: (q: AdminListQuery, roles?: BackendRole[]) =>
    adminPage<AdminAccount, 'accounts'>(`${ADMIN}/accounts/filtered`, 'accounts', {
      search: q.search, page: q.page, limit: q.limit, accountRole: roles, accountStatus: q.deleted,
    }),
  deleteAccount: (userId: string) => send(`${ADMIN}/accounts/${userId}`, 'DELETE'),
  restoreAccount: (userId: string) => send(`${ADMIN}/accounts/${userId}/restore`, 'PUT'),

  staffs: (q: AdminListQuery, roles?: BackendRole[]) =>
    adminPage<AdminStaff, 'staffs'>(`${ADMIN}/staffs/filtered`, 'staffs', {
      search: q.search, page: q.page, limit: q.limit, staffRole: roles, staffStatus: q.deleted,
    }),
  deleteStaff: (staffId: string) => send(`${ADMIN}/staffs/${staffId}`, 'DELETE'),
  restoreStaff: (staffId: string) => send(`${ADMIN}/staffs/${staffId}/restore`, 'PUT'),

  departments: (q: AdminListQuery) =>
    adminPage<AdminDepartment, 'departments'>(`${ADMIN}/departments/filtered`, 'departments', {
      search: q.search, page: q.page, limit: q.limit,
    }),
  department: async (departmentId: number) =>
    unwrap(await apiRequest<AdminDepartment>(`${ADMIN}/departments/${departmentId}`)),
  createDepartment: (departmentName: string, description: string) =>
    send(`${ADMIN}/departments`, 'POST', { departmentName, description }),
  /** The backend requires name and description; head ids are optional. */
  updateDepartment: (
    departmentId: number,
    body: { departmentName: string; description: string; headDoctorId?: string; headNurseId?: string }
  ) => send(`${ADMIN}/departments/${departmentId}`, 'PUT', body),
  deleteDepartment: (departmentId: number) => send(`${ADMIN}/departments/${departmentId}`, 'DELETE'),
  restoreDepartment: (departmentId: number) =>
    send(`${ADMIN}/departments/${departmentId}/restore`, 'PUT'),

  departmentDoctors: async (departmentId: number) =>
    unwrap(await apiRequest<DepartmentMember[]>(`${ADMIN}/departments/${departmentId}/doctors`)),
  departmentNurses: async (departmentId: number) =>
    unwrap(await apiRequest<DepartmentMember[]>(`${ADMIN}/departments/${departmentId}/nurses`)),
  doctorsWithoutDepartment: async () =>
    unwrap(await apiRequest<DepartmentMember[]>(`${ADMIN}/doctors/not-in-department`)),
  nursesWithoutDepartment: async () =>
    unwrap(await apiRequest<DepartmentMember[]>(`${ADMIN}/nurses/not-in-department`)),
  addDepartmentMember: (departmentId: number, kind: 'doctors' | 'nurses', staffId: string) =>
    send(`${ADMIN}/departments/${departmentId}/${kind}/${staffId}`, 'PUT'),
  removeDepartmentMember: (departmentId: number, kind: 'doctors' | 'nurses', staffId: string) =>
    send(`${ADMIN}/departments/${departmentId}/${kind}/${staffId}`, 'DELETE'),

  rooms: (q: AdminListQuery, roomTypes?: RoomType[]) =>
    adminPage<AdminRoom, 'rooms'>(`${ADMIN}/rooms/filtered`, 'rooms', {
      search: q.search, page: q.page, limit: q.limit, roomType: roomTypes, status: q.deleted,
    }),
  allRooms: async () => unwrap(await apiRequest<AdminRoom[]>(`${ADMIN}/rooms`)),
  createRoom: (form: RoomForm) => send(`${ADMIN}/rooms`, 'POST', form),
  updateRoom: (roomId: number, form: RoomForm) => send(`${ADMIN}/rooms/${roomId}`, 'PUT', form),
  deleteRoom: (roomId: number) => send(`${ADMIN}/rooms/${roomId}`, 'DELETE'),
  restoreRoom: (roomId: number) => send(`${ADMIN}/rooms/${roomId}/restore`, 'PUT'),

  services: (q: AdminListQuery, serviceTypes?: ServiceType[]) =>
    adminPage<AdminService, 'medicalServices'>(`${ADMIN}/services/filtered`, 'medicalServices', {
      search: q.search, page: q.page, limit: q.limit, serviceTypes,
    }),
  activeTests: async () => unwrap(await apiRequest<AdminService[]>(`${ADMIN}/services/active-tests`)),
  createService: (body: { serviceName: string; price: number; serviceType: ServiceType; departmentId: number }) =>
    send(`${ADMIN}/services`, 'POST', body),
  /** Only the price can be changed. */
  updateServicePrice: (serviceId: number, price: number) =>
    send(`${ADMIN}/services/${serviceId}`, 'PUT', { price }),
  deleteService: (serviceId: number) => send(`${ADMIN}/services/${serviceId}`, 'DELETE'),
  restoreService: (serviceId: number) => send(`${ADMIN}/services/${serviceId}/restore`, 'PUT'),

  medicines: (q: AdminListQuery) =>
    adminPage<AdminMedicine, 'medicines'>(`${ADMIN}/medicines/filtered`, 'medicines', {
      search: q.search, page: q.page, limit: q.limit,
    }),
  createMedicine: (form: MedicineForm) => send(`${ADMIN}/medicines`, 'POST', form),
  updateMedicine: (medicineId: number, form: MedicineForm) =>
    send(`${ADMIN}/medicines/${medicineId}`, 'PUT', form),
  deleteMedicine: (medicineId: number) => send(`${ADMIN}/medicines/${medicineId}`, 'DELETE'),
  restoreMedicine: (medicineId: number) => send(`${ADMIN}/medicines/${medicineId}/restore`, 'PUT'),

  /** date is yyyy-MM-dd. */
  roomSchedules: async (roomId: number, date: string) =>
    unwrap(
      await apiRequest<AdminDoctorSchedule[]>(
        `${ADMIN}/doctor-schedules/room${toQuery({ roomId, date })}`
      )
    ),
  roomScheduleDates: async (roomId: number) =>
    unwrap(await apiRequest<string[]>(`${ADMIN}/doctor-schedules/room/${roomId}/date-has-schedule`)),
};
