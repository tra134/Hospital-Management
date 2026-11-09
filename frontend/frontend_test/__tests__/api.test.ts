import { authApi, setApiToken, setUnauthorizedHandler } from '../../src/services/api';

// Mock fetch
global.fetch = jest.fn();

describe('Auth API', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockReset();
    setApiToken(null);
    setUnauthorizedHandler(null);
  });

  describe('login', () => {
    it('should call login endpoint with correct parameters', async () => {
      const mockResponse = {
        success: true,
        message: 'Login successful',
        data: 'test-token-123',
        statusCode: 200,
      };

      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.resolve(mockResponse),
      });

      const result = await authApi.login('test@example.com', 'password123');

      expect(fetch).toHaveBeenCalledWith(
        'http://localhost:8080/api/auth/login-password',
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            emailOrPhoneNumber: 'test@example.com',
            passwordOrOTP: 'password123',
          }),
        }
      );
      expect(result).toEqual(mockResponse);
    });
  });

  describe('loginWithOtp', () => {
    it('should call login-otp endpoint', async () => {
      const mockResponse = {
        success: true,
        message: 'OTP login successful',
        data: 'test-token-456',
        statusCode: 200,
      };

      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.resolve(mockResponse),
      });

      const result = await authApi.loginWithOtp('0912345678', '123456');

      expect(fetch).toHaveBeenCalledWith(
        'http://localhost:8080/api/auth/login-otp',
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            emailOrPhoneNumber: '0912345678',
            passwordOrOTP: '123456',
          }),
        }
      );
      expect(result).toEqual(mockResponse);
    });
  });

  describe('register', () => {
    it('should call register endpoint with all required fields', async () => {
      const mockResponse = {
        success: true,
        message: 'Registration successful',
        data: 'test-token-789',
        statusCode: 200,
      };

      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.resolve(mockResponse),
      });

      const result = await authApi.register(
        '0912345678',
        'John Doe',
        'password123',
        '123456'
      );

      expect(fetch).toHaveBeenCalledWith(
        'http://localhost:8080/api/auth/register',
        {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({
            phoneNumber: '0912345678',
            fullName: 'John Doe',
            password: 'password123',
            otp: '123456',
          }),
        }
      );
      expect(result).toEqual(mockResponse);
    });
  });

  describe('checkToken', () => {
    it('should call check-token endpoint with authorization header', async () => {
      const mockResponse = {
        success: true,
        message: 'Token valid',
        data: { valid: true, role: 'ROLE_USER', fullName: 'John Doe', phoneNumber: '0912345678' },
        statusCode: 200,
      };

      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.resolve(mockResponse),
      });

      const result = await authApi.checkToken('test-token');

      expect(fetch).toHaveBeenCalledWith(
        'http://localhost:8080/api/auth/check-token',
        {
          headers: {
            'Content-Type': 'application/json',
            Authorization: 'Bearer test-token',
          },
        }
      );
      expect(result).toEqual(mockResponse);
    });
  });

  describe('logout', () => {
    it('should call logout endpoint with GET method', async () => {
      const mockResponse = {
        success: true,
        message: 'Logout successful',
        data: true,
        statusCode: 200,
      };

      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.resolve(mockResponse),
      });

      const result = await authApi.logout('test-token');

      expect(fetch).toHaveBeenCalledWith(
        'http://localhost:8080/api/auth/logout',
        {
          method: 'GET',
          headers: {
            'Content-Type': 'application/json',
            Authorization: 'Bearer test-token',
          },
        }
      );
      expect(result).toEqual(mockResponse);
    });
  });

  describe('error handling', () => {
    it('should handle network errors', async () => {
      (fetch as jest.Mock).mockRejectedValue(new Error('Network error'));

      await expect(authApi.login('test@example.com', 'password')).rejects.toThrow('Không thể kết nối đến máy chủ. Vui lòng thử lại.');
    });

    it('should handle invalid JSON response', async () => {
      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.reject(new Error('Invalid JSON')),
      });

      await expect(authApi.login('test@example.com', 'password')).rejects.toThrow('Máy chủ trả về dữ liệu không hợp lệ.');
    });

    it('should attach the stored token as a Bearer header', async () => {
      setApiToken('stored-token');
      (fetch as jest.Mock).mockResolvedValue({ status: 200, json: () => Promise.resolve({ success: true }) });

      await authApi.checkAccount('0912345678');

      const init = (fetch as jest.Mock).mock.calls[0][1];
      expect(init.headers.Authorization).toBe('Bearer stored-token');
    });

    it('should not send an Authorization header without a token', async () => {
      (fetch as jest.Mock).mockResolvedValue({ status: 200, json: () => Promise.resolve({ success: true }) });

      await authApi.checkAccount('0912345678');

      const init = (fetch as jest.Mock).mock.calls[0][1];
      expect(Object.keys(init.headers)).not.toContain('Authorization');
    });

    it('should call the unauthorized handler on 401 for an authenticated request', async () => {
      const handler = jest.fn();
      setUnauthorizedHandler(handler);
      const body = { success: false, message: 'Unauthorized', data: null, statusCode: 401 };
      (fetch as jest.Mock).mockResolvedValue({ status: 401, json: () => Promise.resolve(body) });

      const result = await authApi.checkInfo('expired-token');

      expect(handler).toHaveBeenCalledTimes(1);
      expect(result).toEqual(body);
    });

    it('should not call the unauthorized handler on 401 without authentication', async () => {
      const handler = jest.fn();
      setUnauthorizedHandler(handler);
      (fetch as jest.Mock).mockResolvedValue({
        status: 401,
        json: () => Promise.resolve({ success: false, message: 'Bad credentials', data: null, statusCode: 401 }),
      });

      await authApi.login('test@example.com', 'wrong');

      expect(handler).not.toHaveBeenCalled();
    });
  });
});
