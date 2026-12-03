/** 统一 API 客户端：同域相对路径访问后端，token 保存在 localStorage。 */

// 默认走同域 /api（生产由后端同时提供静态页面与接口），仅前后端分离部署时才用
// VITE_API_BASE_URL 指定绝对地址。开发时 Vite 已把 /api 代理到 localhost:8080。
export const API_BASE =
  (import.meta.env.VITE_API_BASE_URL as string | undefined)?.replace(/\/$/, '') ??
  '/api';

const TOKEN_KEY = 'syg_token';
const EMAIL_KEY = 'syg_user_email';
const NAME_KEY = 'syg_user_name';
const ROLE_KEY = 'syg_user_role';

interface ApiEnvelope<T> {
  code: number;
  message: string;
  data: T;
}

export class ApiError extends Error {
  readonly code: number;

  constructor(code: number, message: string) {
    super(message);
    this.code = code;
    this.name = 'ApiError';
  }
}

export function getToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function saveSession(token: string, email: string, role: string, name = ''): void {
  try {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(EMAIL_KEY, email);
    localStorage.setItem(NAME_KEY, name);
    localStorage.setItem(ROLE_KEY, role);
  } catch {
    // 隐私模式下不可写：本次会话仍可用，刷新后需重新登录
  }
}

export function clearSession(): void {
  try {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(EMAIL_KEY);
    localStorage.removeItem(NAME_KEY);
    localStorage.removeItem(ROLE_KEY);
  } catch {
    // ignore
  }
}

export function cachedEmail(): string {
  try {
    return localStorage.getItem(EMAIL_KEY) ?? '';
  } catch {
    return '';
  }
}

export function cachedName(): string {
  try {
    return localStorage.getItem(NAME_KEY) ?? '';
  } catch {
    return '';
  }
}

export function cachedRole(): string {
  try {
    return localStorage.getItem(ROLE_KEY) ?? 'USER';
  } catch {
    return 'USER';
  }
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  /** 登录/验证码接口设为 false */
  auth?: boolean;
}

export async function api<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const headers: Record<string, string> = { 'Content-Type': 'application/json' };
  if (options.auth !== false) {
    const token = getToken();
    if (token) headers.Authorization = `Bearer ${token}`;
  }
  let response: Response;
  try {
    response = await fetch(`${API_BASE}${path}`, {
      method: options.method ?? 'GET',
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    });
  } catch {
    throw new ApiError(-1, '网络不可用，请检查后端服务');
  }
  let envelope: ApiEnvelope<T>;
  try {
    envelope = (await response.json()) as ApiEnvelope<T>;
  } catch {
    throw new ApiError(-2, '服务响应异常');
  }
  if (envelope.code === 401) clearSession();
  if (envelope.code !== 0) {
    throw new ApiError(envelope.code, envelope.message || '请求失败');
  }
  return envelope.data;
}
