import { describe, expect, it } from 'vitest';
import { isTokenUsable, tokenExpiry } from '../src/shared/authToken';

function encode(payload: object): string {
  const json = JSON.stringify(payload);
  const base64 = btoa(json).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `${base64}.signature`;
}

describe('authToken 本地快速校验', () => {
  it('解析有效载荷的过期时间', () => {
    const exp = Date.now() + 7 * 24 * 60 * 60 * 1000;
    const token = encode({ uid: 1, exp });
    expect(tokenExpiry(token)).toBe(exp);
    expect(isTokenUsable(token)).toBe(true);
  });

  it('过期与非法 token 不可用', () => {
    expect(isTokenUsable(encode({ uid: 1, exp: Date.now() - 1000 }))).toBe(false);
    expect(isTokenUsable(null)).toBe(false);
    expect(tokenExpiry('not-a-token')).toBeNull();
  });
});
