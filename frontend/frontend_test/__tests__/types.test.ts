import type { User, AuthState, RootStackParamList } from '../../frontend/src/types';

describe('Types', () => {
  describe('User interface', () => {
    it('should have all required fields', () => {
      const user: User = {
        userId: '123',
        fullName: 'John Doe',
        phoneNumber: '0912345678',
        role: 'ROLE_USER',
      };

      expect(user.userId).toBe('123');
      expect(user.fullName).toBe('John Doe');
      expect(user.phoneNumber).toBe('0912345678');
      expect(user.role).toBe('ROLE_USER');
    });

    it('should allow optional fields', () => {
      const user: User = {
        userId: '123',
        fullName: 'John Doe',
        phoneNumber: '0912345678',
        role: 'ROLE_USER',
        email: 'john@example.com',
        avatar: 'https://example.com/avatar.jpg',
        nurseType: 'GENERAL',
        balance: 1000,
      };

      expect(user.email).toBe('john@example.com');
      expect(user.avatar).toBe('https://example.com/avatar.jpg');
      expect(user.nurseType).toBe('GENERAL');
      expect(user.balance).toBe(1000);
    });
  });

  describe('AuthState interface', () => {
    it('should have all required fields', () => {
      const authState: AuthState = {
        user: null,
        token: null,
        isLoading: false,
        isAuthenticated: false,
      };

      expect(authState.user).toBeNull();
      expect(authState.token).toBeNull();
      expect(authState.isLoading).toBe(false);
      expect(authState.isAuthenticated).toBe(false);
    });

    it('should work with user data', () => {
      const user: User = {
        userId: '123',
        fullName: 'John Doe',
        phoneNumber: '0912345678',
        role: 'ROLE_USER',
      };

      const authState: AuthState = {
        user,
        token: 'test-token',
        isLoading: false,
        isAuthenticated: true,
      };

      expect(authState.user).toEqual(user);
      expect(authState.token).toBe('test-token');
      expect(authState.isAuthenticated).toBe(true);
    });
  });

  describe('RootStackParamList', () => {
    it('should have all screen routes', () => {
      const routes: RootStackParamList = {
        Home: undefined,
        Login: undefined,
        Register: undefined,
        Dashboard: undefined,
        ForgotPassword: undefined,
      };

      expect(routes.Home).toBeUndefined();
      expect(routes.Login).toBeUndefined();
      expect(routes.Register).toBeUndefined();
      expect(routes.Dashboard).toBeUndefined();
      expect(routes.ForgotPassword).toBeUndefined();
    });
  });
});
