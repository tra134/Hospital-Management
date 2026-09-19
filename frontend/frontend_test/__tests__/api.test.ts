import { authApi } from '../../frontend/src/services/api';

// Mock fetch
global.fetch = jest.fn();

describe('Auth API', () => {
  beforeEach(() => {
    (fetch as jest.Mock).mockClear();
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

      await expect(authApi.login('test@example.com', 'password')).rejects.toThrow('Network error');
    });

    it('should handle invalid JSON response', async () => {
      (fetch as jest.Mock).mockResolvedValue({
        json: () => Promise.reject(new Error('Invalid JSON')),
      });

      await expect(authApi.login('test@example.com', 'password')).rejects.toThrow('Invalid JSON');
    });
  });
});
