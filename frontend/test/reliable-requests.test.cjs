const { test, beforeEach } = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const ts = require('typescript');
const { randomUUID } = require('node:crypto');
const values = new Map();
global.localStorage = { getItem: key => values.get(key) ?? null, setItem: (key,value) => values.set(key,value), removeItem: key => values.delete(key) };
if (!global.crypto) global.crypto = { randomUUID };
let transport;
const compiled = ts.transpileModule(fs.readFileSync(require.resolve('../lib/reliable-requests.ts'), 'utf8'), {
 compilerOptions: {module: ts.ModuleKind.CommonJS, target: ts.ScriptTarget.ES2020}
}).outputText;
const exportsForTest = {};
new Function('require','exports',compiled)(name => {
 if (name !== './api') throw new Error('Unexpected import');
 return { api: { request: config => transport(config) } };
},exportsForTest);
const {savePending,readPending,submitPending} = exportsForTest;
beforeEach(() => values.clear());
test('timeout preserves the ID and payload across reload and retry', async () => {
 const original=savePending('alice:react','/api/v1/chat','post',{message:'hello',topic:'react'});
 transport=async () => {throw new Error('Response lost');};
 await assert.rejects(submitPending('alice:react',original));
 const restored=readPending('alice:react');
 assert.deepEqual(restored,original);
 assert.deepEqual(savePending('alice:react','/api/v1/chat','post',{message:'different'}), original);
 transport=async config => {
  assert.equal(config.headers['Idempotency-Key'],original.key);
  assert.deepEqual(config.data,original.payload);
  return {data:{id:42}};
 };
 assert.deepEqual(await submitPending('alice:react',restored),{id:42});
 assert.equal(readPending('alice:react'),null);
});
test('pending operations are separated by signed-in user', () => {
 const a=savePending('alice:react','/api/v1/chat','post',{message:'a'});
 const b=savePending('bob:react','/api/v1/chat','post',{message:'b'});
 assert.notEqual(a.key,b.key);
});
test('storage failure prevents creation of an untracked request', () => {
 const original=global.localStorage.setItem;
 global.localStorage.setItem=() => {throw new Error('Storage full');};
 try {assert.throws(() => savePending('alice:react','/api/v1/chat','post',{}),/Storage full/);}
 finally {global.localStorage.setItem=original;}
});
