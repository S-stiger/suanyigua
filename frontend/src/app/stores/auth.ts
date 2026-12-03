import { reactive } from 'vue';
import { isTokenUsable } from '../../shared/authToken';
import {
  ApiError,
  api,
  cachedEmail,
  cachedRole,
  clearSession,
  getToken,
  saveSession,
} from '../../shared/api/request';

interface AuthState {
  loggedIn: boolean;
  checking: boolean;
  email: string;
  role: string;
  loginOpen: boolean;
}

export const auth = reactive<AuthState>({
  loggedIn: false,
  checking: true,
  email: '',
  role: 'USER',
  loginOpen: false,
});

let pendingAction: (() => void) | null = null;

export interface LoginData {
  token: string;
  email: string;
  role: string;
}

/** 页面进入时判断登录态；未登录由调用方弹出登录层。 */
export async function initAuth(): Promise<void> {
  auth.checking = true;
  const token = getToken();
  if (!isTokenUsable(token)) {
    clearSession();
    auth.loggedIn = false;
    auth.checking = false;
    return;
  }
  try {
    const me = await api<{ email: string; role: string }>('/auth/me');
    auth.email = me.email;
    auth.role = me.role;
    auth.loggedIn = true;
  } catch (e) {
    clearSession();
    auth.loggedIn = false;
    if (e instanceof ApiError && e.code === -1) {
      // 后端暂未启动时保留缓存，避免每次打开都强制重新登录
      auth.email = cachedEmail();
      auth.role = cachedRole();
    }
  } finally {
    auth.checking = false;
  }
}

/** 打开登录层；onSuccess 用于"点功能时未登录"的续接动作。 */
export function openLogin(onSuccess?: () => void): void {
  pendingAction = onSuccess ?? null;
  auth.loginOpen = true;
}

export function closeLogin(): void {
  auth.loginOpen = false;
  pendingAction = null;
}

export async function sendLoginCode(email: string): Promise<string | null> {
  const data = await api<{ sent: boolean; devCode: string | null }>('/auth/code', {
    method: 'POST',
    body: { email },
    auth: false,
  });
  return data.devCode ?? null;
}

export async function loginWithCode(email: string, code: string): Promise<void> {
  const data = await api<LoginData>('/auth/login', {
    method: 'POST',
    body: { email, code },
    auth: false,
  });
  saveSession(data.token, data.email, data.role);
  auth.email = data.email;
  auth.role = data.role;
  auth.loggedIn = true;
  const next = pendingAction;
  auth.loginOpen = false;
  pendingAction = null;
  next?.();
}

export function logout(): void {
  clearSession();
  auth.loggedIn = false;
  auth.email = '';
  auth.role = 'USER';
  auth.loginOpen = false;
  pendingAction = null;
}
