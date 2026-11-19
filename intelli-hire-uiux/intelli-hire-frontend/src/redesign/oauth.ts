import { Api } from './api';

interface OAuthAttempt {
  provider: string;
  state: string;
  accountId?: number;
}

const key = 'intellihire.oauth-state';

export async function startOAuth(api: Api, provider: string, accountId?: number): Promise<void> {
  const result = await api.request<{ authorization_url: string; state: string }>(
    'GET', '/oauth/' + encodeURIComponent(provider) + '/authorize', { public: true }
  );
  const target = new URL(result.authorization_url);
  if (target.protocol !== 'https:') throw new Error('Địa chỉ đăng nhập không hợp lệ.');
  const attempt: OAuthAttempt = { provider, state: result.state, accountId };
  sessionStorage.setItem(key, JSON.stringify(attempt));
  location.assign(target.href);
}

export function takeOAuthAttempt(provider: string, state: string): OAuthAttempt {
  const stored = sessionStorage.getItem(key);
  sessionStorage.removeItem(key);
  try {
    const attempt = JSON.parse(stored ?? 'null') as OAuthAttempt | null;
    if (attempt?.provider === provider && attempt.state === state) return attempt;
  } catch {
    // Treat malformed session data as an expired authorization attempt.
  }
  throw new Error('Không thể xác minh yêu cầu. Vui lòng bắt đầu lại.');
}
