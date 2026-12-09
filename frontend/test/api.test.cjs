const { test, afterEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const ts = require('typescript');
const axios = require('axios');
// Transpile the real API module for Node 20; no browser or HTTP server is needed.
const compiled = ts.transpileModule(fs.readFileSync(require.resolve('../lib/api.ts'), 'utf8'), {
  compilerOptions: { module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020, esModuleInterop: true }
}).outputText;
const exported = {};
new Function('require', 'exports', compiled)(require, exported);
const { api } = exported;
const originalGet = axios.get;
afterEach(() => { axios.get = originalGet; });
test('writes carry a session CSRF token and credentials', async () => {
 axios.get = async (url, config) => {
  assert.ok(url.endsWith('/api/v1/auth/csrf'));
  assert.equal(config.withCredentials, true);
  return { data: { headerName: 'X-CSRF-TOKEN', token: 'session-token' } };
 };
 await api.put('/api/v1/roadmaps/1/progress', { completed: true }, { adapter: async config => {
  assert.equal(config.headers.get('X-CSRF-TOKEN'), 'session-token');
  assert.equal(config.withCredentials, true);
  return { data: {}, status: 200, statusText: 'OK', headers: {}, config };
 }});
});
test('reads do not require a CSRF request', async () => {
 axios.get = async () => { throw new Error('Unexpected CSRF fetch'); };
 await api.get('/api/v1/auth/me', { adapter: async config => ({ data: {}, status: 200, statusText: 'OK', headers: {}, config }) });
});
test('failed CSRF fetch blocks the mutation', async () => {
 let sent = false;
 axios.get = async () => { throw new Error('CSRF unavailable'); };
 await assert.rejects(api.delete('/api/v1/roadmaps/1', { adapter: async () => { sent = true; } }), /CSRF unavailable/);
 assert.equal(sent, false);
});
test('a fresh token is used after session changes', async () => {
 let count = 0;
 axios.get = async () => ({ data: { headerName: 'X-CSRF-TOKEN', token: `token-${++count}` } });
 const tokens = [];
 const adapter = async config => { tokens.push(config.headers.get('X-CSRF-TOKEN')); return { data: {}, status: 200, statusText: 'OK', headers: {}, config }; };
 await api.post('/api/v1/auth/login', {}, { adapter });
 await api.post('/api/v1/auth/logout', {}, { adapter });
 assert.deepEqual(tokens, ['token-1', 'token-2']);
});
