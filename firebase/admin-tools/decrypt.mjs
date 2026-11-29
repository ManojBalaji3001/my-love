#!/usr/bin/env node
// Opens an admin box: a value the app encrypted for the admin key (it starts with byte 01).
// Usage: node decrypt.mjs <path-to-admin-private-key.pem> <base64-box>
// See docs/ADMIN_PANEL.md, "Encrypted data". Needs only Node.js, no packages.
import { readFileSync } from 'node:fs';
import { privateDecrypt, createDecipheriv, constants } from 'node:crypto';

export function openAdminBox(privateKeyPem, boxBase64) {
  const box = Buffer.from(boxBase64, 'base64');
  if (box[0] !== 1) throw new Error(`Not an admin box (kind ${box[0]}). Kinds 2 and 3 can only be opened on a user's phone.`);
  const wrappedLength = box.readUInt16BE(1);
  const wrapped = box.subarray(3, 3 + wrappedLength);
  const iv = box.subarray(3 + wrappedLength, 3 + wrappedLength + 12);
  const body = box.subarray(3 + wrappedLength + 12);
  const aesKey = privateDecrypt({ key: privateKeyPem, padding: constants.RSA_PKCS1_OAEP_PADDING, oaepHash: 'sha256' }, wrapped);
  const decipher = createDecipheriv('aes-256-gcm', aesKey, iv);
  decipher.setAuthTag(body.subarray(body.length - 16));
  return Buffer.concat([decipher.update(body.subarray(0, body.length - 16)), decipher.final()]).toString('utf8');
}

if (process.argv[1] && import.meta.url.endsWith(process.argv[1].split('/').pop())) {
  const [keyPath, box] = process.argv.slice(2);
  if (!keyPath || !box) {
    console.error('Usage: node decrypt.mjs <path-to-admin-private-key.pem> <base64-box>');
    process.exit(1);
  }
  console.log(openAdminBox(readFileSync(keyPath, 'utf8'), box));
}
