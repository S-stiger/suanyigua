/** 与后端 TokenService 对应的本地快速校验，仅检查格式与过期时间，不做签名校验。 */

export function tokenExpiry(token: string | null | undefined): number | null {
  if (!token) return null;
  const part = token.split('.')[0];
  if (!part) return null;
  try {
    const padded = part.replace(/-/g, '+').replace(/_/g, '/');
    const json = atob(padded + '='.repeat((4 - (padded.length % 4)) % 4));
    const payload: unknown = JSON.parse(json);
    if (!payload || typeof payload !== 'object') return null;
    const exp = (payload as { exp?: unknown }).exp;
    return typeof exp === 'number' ? exp : null;
  } catch {
    return null;
  }
}

/** 过期或格式错误返回 false；签名是否正确由后端 /auth/me 判定。 */
export function isTokenUsable(token: string | null | undefined): boolean {
  const exp = tokenExpiry(token);
  return exp !== null && exp > Date.now();
}
