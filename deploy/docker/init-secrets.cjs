const fs = require('node:fs');
const crypto = require('node:crypto');
const targets = ['/secrets/postgres/password', '/secrets/app/password', '/secrets/demo/accounts.json'];
if (fs.existsSync('/existing-db/PG_VERSION') && targets.some(file => !fs.existsSync(file))) {
  console.error('Existing DB has missing secret volumes. Restore the original secrets; passwords will not be reset.');
  process.exit(1);
}
for (const file of targets) {
  if (fs.existsSync(file)) {
    if (!fs.readFileSync(file, 'utf8').trim()) throw new Error('Existing secret file is empty; restore it manually.');
    continue;
  }
  let data = crypto.randomBytes(32).toString('base64url') + '\n';
  if (file.endsWith('accounts.json')) data = JSON.stringify({accounts: ['A','B'].map(label => ({
    email: `docker-demo-${label.toLowerCase()}@example.test`,
    nickname: `로컬 채점 ${label}`,
    password: crypto.randomBytes(24).toString('base64url'),
  }))}, null, 2) + '\n';
  // Scoped named volumes, not the host or image. Non-root service users need read access.
  fs.writeFileSync(file, data, {flag: 'wx', mode: 0o444});
}
console.log('Secret volumes ready; existing values preserved.');
