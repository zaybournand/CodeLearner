import http from 'k6/http';
const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
export { BASE_URL };
export function login() {
  if (!__ENV.TEST_EMAIL || !__ENV.TEST_PASSWORD) throw new Error('Set TEST_EMAIL and TEST_PASSWORD for a disposable test account.');
  const tokenResponse = http.get(`${BASE_URL}/api/v1/auth/csrf`);
  if (tokenResponse.status !== 200) throw new Error('Unable to fetch CSRF token');
  const token = tokenResponse.json();
  return http.post(`${BASE_URL}/api/v1/auth/login`, JSON.stringify({email: __ENV.TEST_EMAIL, password: __ENV.TEST_PASSWORD}), {
    headers: {'Content-Type': 'application/json', [token.headerName]: token.token}
  });
}
