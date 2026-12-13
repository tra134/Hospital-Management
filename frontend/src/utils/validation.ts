// Pure form validators. Each returns a Vietnamese error message, or '' when the value is valid.
// Backend sources for each rule are noted next to it.

/** ForgetPasswordRequest.phoneNumber / CheckAccountExistRequest: ^0\d{9}$ */
export const PHONE_REGEX = /^0\d{9}$/;
/** RegisterRequest.otp: ^[0-9]{6}$ */
export const OTP_REGEX = /^\d{6}$/;
/** CCCD (citizen ID card): 12 digits. */
export const IDENTITY_REGEX = /^\d{12}$/;
/** Email part of CheckAccountExistRequest.emailOrPhoneNumber. */
export const EMAIL_REGEX = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/;
/** Latin letters, Vietnamese letters (Latin-1, Latin Extended and U+1EA0–U+1EF9) and spaces. */
const NAME_REGEX =
  /^[A-Za-zÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚÝàáâãèéêìíòóôõùúýĂăĐđĨĩŨũƠơƯư\u1EA0-\u1EF9\s]+$/;

export interface LengthRule {
  min: number;
  max?: number;
}

/** RegisterRequest.password is 6–50; the register screen already required at least 8. */
export const REGISTER_PASSWORD_RULE: LengthRule = { min: 8, max: 50 };
/** ChangePasswordRequest.newPassword: @Size(min = 6, max = 32). */
export const CHANGE_PASSWORD_RULE: LengthRule = { min: 6, max: 32 };

export const FULL_NAME_MIN = 2;
export const FULL_NAME_MAX = 50;

const toNfc = (value: string) =>
  typeof value.normalize === 'function' ? value.normalize('NFC') : value;

/** Lower-cases and strips Vietnamese diacritics (đ → d) for accent-insensitive search. */
export const removeDiacritics = (value: string) =>
  (typeof value.normalize === 'function' ? value.normalize('NFD') : value)
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/đ/g, 'd')
    .replace(/Đ/g, 'D')
    .toLowerCase();

export const validateRequired = (value: string, message: string) =>
  value.trim() ? '' : message;

export const validatePhone = (value: string) => {
  if (!value.trim()) return 'Vui lòng nhập số điện thoại';
  if (/\D/.test(value)) return 'Số điện thoại chỉ được chứa chữ số';
  if (!PHONE_REGEX.test(value)) return 'Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0';
  return '';
};

export const validateFullName = (value: string) => {
  const name = toNfc(value.trim());
  if (!name) return 'Vui lòng nhập họ tên';
  if (!NAME_REGEX.test(name)) return 'Họ tên chỉ được chứa chữ cái và khoảng trắng';
  if (name.length < FULL_NAME_MIN || name.length > FULL_NAME_MAX)
    return `Họ tên phải từ ${FULL_NAME_MIN} đến ${FULL_NAME_MAX} ký tự`;
  return '';
};

export const validatePassword = (value: string, rule: LengthRule, label = 'Mật khẩu') => {
  if (!value.trim()) return `Vui lòng nhập ${label.toLowerCase()}`;
  if (value.length < rule.min || (rule.max !== undefined && value.length > rule.max))
    return rule.max !== undefined
      ? `${label} phải từ ${rule.min} đến ${rule.max} ký tự`
      : `${label} phải có ít nhất ${rule.min} ký tự`;
  return '';
};

export const validateConfirmPassword = (password: string, confirm: string) => {
  if (!confirm) return 'Vui lòng nhập lại mật khẩu';
  if (password !== confirm) return 'Mật khẩu nhập lại không khớp';
  return '';
};

export const validateOtp = (value: string) => {
  if (!value.trim()) return 'Vui lòng nhập mã xác thực';
  if (!OTP_REGEX.test(value.trim())) return 'Mã xác thực phải gồm 6 chữ số';
  return '';
};

/** Optional field: empty is valid. */
export const validateEmail = (value: string) => {
  if (!value.trim()) return '';
  return EMAIL_REGEX.test(value.trim()) ? '' : 'Email không hợp lệ';
};

/** Optional field: empty is valid. */
export const validateIdentityNumber = (value: string) => {
  const v = value.trim();
  if (!v) return '';
  if (/\D/.test(v)) return 'Số CCCD chỉ được chứa chữ số';
  if (!IDENTITY_REGEX.test(v)) return 'Số CCCD phải gồm 12 chữ số';
  return '';
};

/** Returns YYYY-MM-DD for a real calendar date written as DD/MM/YYYY, otherwise null. */
export const toIsoDate = (value: string) => {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value.trim());
  if (!match) return null;
  const [, d, m, y] = match;
  const date = new Date(Number(y), Number(m) - 1, Number(d));
  if (date.getFullYear() !== Number(y) || date.getMonth() !== Number(m) - 1 || date.getDate() !== Number(d))
    return null;
  return `${y}-${m}-${d}`;
};

/** DD/MM/YYYY, a real date, not in the future. `today` is injectable for tests. */
export const validateDateOfBirth = (value: string, today: Date = new Date()) => {
  if (!value.trim()) return 'Vui lòng nhập ngày sinh';
  const iso = toIsoDate(value);
  if (!iso) return 'Ngày sinh không hợp lệ (DD/MM/YYYY)';
  const [y, m, d] = iso.split('-').map(Number);
  const dob = new Date(y, m - 1, d);
  const startOfToday = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  if (dob.getTime() > startOfToday.getTime()) return 'Ngày sinh không được ở tương lai';
  return '';
};

/** Parses a non-negative number typed as digits with an optional decimal part; otherwise null. */
export const parseNumber = (value: string) => {
  const v = value.trim();
  return /^\d+(\.\d+)?$/.test(v) ? Number(v) : null;
};

export interface NumberRule {
  min: number;
  /** When true the value must be greater than `min`, not equal to it. */
  exclusive?: boolean;
  integer?: boolean;
}

/** Required number field, e.g. a price (@PositiveOrZero) or a capacity (@Positive). */
export const validateNumber = (value: string, rule: NumberRule, label: string) => {
  if (!value.trim()) return `Vui lòng nhập ${label.toLowerCase()}`;
  const n = parseNumber(value);
  if (n === null) return `${label} phải là số hợp lệ`;
  if (rule.integer && !Number.isInteger(n)) return `${label} phải là số nguyên`;
  if (rule.exclusive ? n <= rule.min : n < rule.min)
    return rule.exclusive ? `${label} phải lớn hơn ${rule.min}` : `${label} không được nhỏ hơn ${rule.min}`;
  return '';
};
