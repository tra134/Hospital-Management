import {
  CHANGE_PASSWORD_RULE,
  REGISTER_PASSWORD_RULE,
  removeDiacritics,
  toIsoDate,
  validateConfirmPassword,
  validateDateOfBirth,
  validateEmail,
  validateFullName,
  validateIdentityNumber,
  validateOtp,
  validatePassword,
  validatePhone,
  validateRequired,
  parseNumber,
  validateNumber,
} from '../../src/utils/validation';

describe('removeDiacritics', () => {
  it('strips Vietnamese accents, maps đ/Đ to d and lower-cases', () => {
    expect(removeDiacritics('Nguyễn Văn Đức')).toBe('nguyen van duc');
    expect(removeDiacritics('đường Hồ Chí Minh')).toBe('duong ho chi minh');
  });
});

describe('validateRequired', () => {
  it('returns the message only for blank input', () => {
    expect(validateRequired('  ', 'Bắt buộc')).toBe('Bắt buộc');
    expect(validateRequired('abc', 'Bắt buộc')).toBe('');
  });
});

describe('validatePhone', () => {
  it('accepts 10 digits starting with 0', () => {
    expect(validatePhone('0912345678')).toBe('');
  });
  it('rejects letters with the digits-only message', () => {
    expect(validatePhone('xocxcv')).toBe('Số điện thoại chỉ được chứa chữ số');
  });
  it('rejects wrong length or missing leading 0', () => {
    const msg = 'Số điện thoại phải gồm 10 chữ số và bắt đầu bằng 0';
    expect(validatePhone('912345678')).toBe(msg);
    expect(validatePhone('01234')).toBe(msg);
  });
  it('requires a value', () => {
    expect(validatePhone('')).toBe('Vui lòng nhập số điện thoại');
  });
});

describe('validateFullName', () => {
  it('accepts names with Vietnamese diacritics', () => {
    expect(validateFullName('Nguyễn Thị Ánh Tuyết')).toBe('');
    expect(validateFullName('Đặng Ưng Ơn')).toBe('');
  });
  it('accepts decomposed (NFD) input', () => {
    expect(validateFullName('Nguyễn'.normalize('NFD'))).toBe('');
  });
  it('rejects digits and symbols', () => {
    expect(validateFullName('Nguyen 123')).toBe('Họ tên chỉ được chứa chữ cái và khoảng trắng');
    expect(validateFullName('An@')).toBe('Họ tên chỉ được chứa chữ cái và khoảng trắng');
  });
  it('enforces length and presence', () => {
    expect(validateFullName('  ')).toBe('Vui lòng nhập họ tên');
    expect(validateFullName('A')).toBe('Họ tên phải từ 2 đến 50 ký tự');
    expect(validateFullName('a'.repeat(51))).toBe('Họ tên phải từ 2 đến 50 ký tự');
  });
});

describe('validatePassword / validateConfirmPassword', () => {
  it('applies the register rule (8–50)', () => {
    expect(validatePassword('1234567', REGISTER_PASSWORD_RULE)).toBe('Mật khẩu phải từ 8 đến 50 ký tự');
    expect(validatePassword('12345678', REGISTER_PASSWORD_RULE)).toBe('');
    expect(validatePassword('a'.repeat(51), REGISTER_PASSWORD_RULE)).toBe('Mật khẩu phải từ 8 đến 50 ký tự');
  });
  it('applies the change-password rule (6–32) with a custom label', () => {
    expect(validatePassword('123456', CHANGE_PASSWORD_RULE)).toBe('');
    expect(validatePassword('a'.repeat(33), CHANGE_PASSWORD_RULE, 'Mật khẩu mới')).toBe(
      'Mật khẩu mới phải từ 6 đến 32 ký tự',
    );
  });
  it('handles empty input and min-only rules', () => {
    expect(validatePassword('', CHANGE_PASSWORD_RULE)).toBe('Vui lòng nhập mật khẩu');
    expect(validatePassword('abc', { min: 4 })).toBe('Mật khẩu phải có ít nhất 4 ký tự');
  });
  it('checks the confirmation', () => {
    expect(validateConfirmPassword('abc12345', '')).toBe('Vui lòng nhập lại mật khẩu');
    expect(validateConfirmPassword('abc12345', 'abc1234')).toBe('Mật khẩu nhập lại không khớp');
    expect(validateConfirmPassword('abc12345', 'abc12345')).toBe('');
  });
});

describe('validateOtp', () => {
  it('requires exactly 6 digits', () => {
    expect(validateOtp('123456')).toBe('');
    expect(validateOtp('')).toBe('Vui lòng nhập mã xác thực');
    expect(validateOtp('12345')).toBe('Mã xác thực phải gồm 6 chữ số');
    expect(validateOtp('12a456')).toBe('Mã xác thực phải gồm 6 chữ số');
  });
});

describe('validateEmail', () => {
  it('is optional', () => {
    expect(validateEmail('')).toBe('');
    expect(validateEmail('   ')).toBe('');
  });
  it('validates the format when filled', () => {
    expect(validateEmail('an.nguyen@example.com')).toBe('');
    expect(validateEmail('an@example')).toBe('Email không hợp lệ');
  });
});

describe('validateIdentityNumber', () => {
  it('is optional and requires 12 digits when filled', () => {
    expect(validateIdentityNumber('')).toBe('');
    expect(validateIdentityNumber('012345678901')).toBe('');
    expect(validateIdentityNumber('01234567890')).toBe('Số CCCD phải gồm 12 chữ số');
    expect(validateIdentityNumber('01234567890a')).toBe('Số CCCD chỉ được chứa chữ số');
  });
});

describe('toIsoDate / validateDateOfBirth', () => {
  const today = new Date(2026, 10, 22);

  it('converts real DD/MM/YYYY dates', () => {
    expect(toIsoDate('05/01/1990')).toBe('1990-01-05');
    expect(toIsoDate('29/02/2024')).toBe('2024-02-29');
  });
  it('rejects impossible dates and other formats', () => {
    expect(toIsoDate('31/02/2000')).toBeNull();
    expect(toIsoDate('29/02/2023')).toBeNull();
    expect(toIsoDate('1990-01-05')).toBeNull();
    expect(toIsoDate('5/1/1990')).toBeNull();
  });
  it('validates date of birth', () => {
    expect(validateDateOfBirth('', today)).toBe('Vui lòng nhập ngày sinh');
    expect(validateDateOfBirth('31/02/2000', today)).toBe('Ngày sinh không hợp lệ (DD/MM/YYYY)');
    expect(validateDateOfBirth('23/11/2026', today)).toBe('Ngày sinh không được ở tương lai');
    expect(validateDateOfBirth('22/11/2026', today)).toBe('');
    expect(validateDateOfBirth('05/01/1990', today)).toBe('');
  });
});

describe('parseNumber', () => {
  it('parses plain non-negative numbers only', () => {
    expect(parseNumber('150000')).toBe(150000);
    expect(parseNumber(' 2.5 ')).toBe(2.5);
    expect(parseNumber('')).toBeNull();
    expect(parseNumber('-1')).toBeNull();
    expect(parseNumber('1e3')).toBeNull();
    expect(parseNumber('12abc')).toBeNull();
  });
});

describe('validateNumber', () => {
  it('requires a value', () => {
    expect(validateNumber(' ', { min: 0 }, 'Giá')).toBe('Vui lòng nhập giá');
  });
  it('rejects text and negative numbers', () => {
    expect(validateNumber('abc', { min: 0 }, 'Giá')).toBe('Giá phải là số hợp lệ');
    expect(validateNumber('-5', { min: 0 }, 'Giá')).toBe('Giá phải là số hợp lệ');
  });
  it('accepts zero for an inclusive minimum (@PositiveOrZero)', () => {
    expect(validateNumber('0', { min: 0 }, 'Giá')).toBe('');
  });
  it('rejects zero for an exclusive minimum (@DecimalMin inclusive = false)', () => {
    expect(validateNumber('0', { min: 0, exclusive: true }, 'Giá')).toBe('Giá phải lớn hơn 0');
    expect(validateNumber('0.5', { min: 0, exclusive: true }, 'Giá')).toBe('');
  });
  it('checks integers and the minimum', () => {
    expect(validateNumber('1.5', { min: 1, integer: true }, 'Sức chứa')).toBe('Sức chứa phải là số nguyên');
    expect(validateNumber('0', { min: 1, integer: true }, 'Sức chứa')).toBe('Sức chứa không được nhỏ hơn 1');
    expect(validateNumber('20', { min: 1, integer: true }, 'Sức chứa')).toBe('');
  });
});
