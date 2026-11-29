// Tests for firebase/firestore.rules. Run with `npm test` in this folder (needs the Firebase CLI and Java).
import { test, before, after, beforeEach } from 'node:test';
import { readFileSync } from 'node:fs';
import {
  initializeTestEnvironment, assertFails, assertSucceeds,
} from '@firebase/rules-unit-testing';
import {
  doc, getDoc, getDocs, setDoc, updateDoc, deleteDoc, writeBatch, collection, query, where,
} from 'firebase/firestore';

let env;
const A = 'alice', B = 'bob', C = 'carol';
const ID_A = 'AAAAAA', ID_B = 'BBBBBB', ID_C = 'CCCCCC';
// Stand-ins for ciphertext and public keys: the rules only check their type and size.
const CIPHER = 'c'.repeat(64), PUB = 'k'.repeat(392);
const user = (code, extra = {}) => ({ profile: CIPHER, publicKey: PUB, ageBand: 'ADULT', loveId: code, coupleId: null, createdAt: 1, updatedAt: 1, ...extra });
const couple = (members, by) => ({ members, status: 'active', keys: {}, profiles: {}, startDate: null, createdAt: 1, createdBy: by });

before(async () => {
  env = await initializeTestEnvironment({
    projectId: 'demo-mylove',
    firestore: { rules: readFileSync(new URL('../firestore.rules', import.meta.url), 'utf8'), host: '127.0.0.1', port: 8080 },
  });
});
after(async () => { await env.cleanup(); });
beforeEach(async () => { await env.clearFirestore(); });

const db = (uid) => env.authenticatedContext(uid).firestore();
const anon = () => env.unauthenticatedContext().firestore();

function signUp(uid, code) {
  const d = db(uid);
  const batch = writeBatch(d);
  batch.set(doc(d, 'users', uid), user(code));
  batch.set(doc(d, 'loveIds', code), { uid, publicKey: PUB });
  return batch.commit();
}
function request(from, to, toCode, extra = {}) {
  return setDoc(doc(db(from), 'linkRequests', from), {
    from, fromPublicKey: PUB, to, toLoveId: toCode, sealed: CIPHER, createdAt: 1, ...extra,
  });
}
function accept(acceptor, from, coupleId = 'couple1', members = [from, acceptor]) {
  const d = db(acceptor);
  const batch = writeBatch(d);
  batch.set(doc(d, 'couples', coupleId), couple(members, acceptor));
  batch.update(doc(d, 'users', from), { coupleId, updatedAt: 2 });
  batch.update(doc(d, 'users', acceptor), { coupleId, updatedAt: 2 });
  batch.delete(doc(d, 'linkRequests', from));
  return batch.commit();
}
function unlink(by, other, coupleId = 'couple1') {
  const d = db(by);
  const batch = writeBatch(d);
  batch.update(doc(d, 'couples', coupleId), { status: 'unlinked', unlinkedAt: 3, unlinkedBy: by });
  batch.update(doc(d, 'users', by), { coupleId: null, updatedAt: 3 });
  batch.update(doc(d, 'users', other), { coupleId: null, updatedAt: 3 });
  return batch.commit();
}
async function linked() {
  await signUp(A, ID_A); await signUp(B, ID_B);
  await request(B, A, ID_A);
  await accept(A, B);
}

test('signed-out users can do nothing', async () => {
  await signUp(A, ID_A);
  await assertFails(getDoc(doc(anon(), 'users', A)));
  await assertFails(getDoc(doc(anon(), 'loveIds', ID_A)));
  await assertFails(setDoc(doc(anon(), 'users', 'x'), user('XXXXXX')));
});

test('sign-up creates the user and Love ID together', async () => {
  await assertSucceeds(signUp(A, ID_A));
  await assertSucceeds(getDoc(doc(db(A), 'users', A)));
});

test('a user record without its Love ID is refused, and so is a Love ID alone', async () => {
  await assertFails(setDoc(doc(db(A), 'users', A), user(ID_A)));
  await assertFails(setDoc(doc(db(A), 'loveIds', ID_A), { uid: A, publicKey: PUB }));
});

test('cannot sign up already linked, as someone else, or with a bad ID or age band', async () => {
  const d = db(A);
  let b = writeBatch(d);
  b.set(doc(d, 'users', A), user(ID_A, { coupleId: 'x' }));
  b.set(doc(d, 'loveIds', ID_A), { uid: A, publicKey: PUB });
  await assertFails(b.commit());
  b = writeBatch(d);
  b.set(doc(d, 'users', B), user(ID_A));
  b.set(doc(d, 'loveIds', ID_A), { uid: B, publicKey: PUB });
  await assertFails(b.commit());
  await assertFails(signUp(A, 'abc'));
  await assertFails(signUp(A, 'AAAA0O'));
  b = writeBatch(d);
  b.set(doc(d, 'users', A), user(ID_A, { ageBand: 'UNDER_13' }));
  b.set(doc(d, 'loveIds', ID_A), { uid: A, publicKey: PUB });
  await assertFails(b.commit());
});

test("a taken Love ID cannot be claimed by someone else", async () => {
  await signUp(A, ID_A);
  await assertFails(signUp(B, ID_A));
});

test('strangers cannot read a user record or list Love IDs, but can look one up', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B);
  await assertFails(getDoc(doc(db(B), 'users', A)));
  await assertFails(getDocs(collection(db(B), 'loveIds')));
  await assertSucceeds(getDoc(doc(db(B), 'loveIds', ID_A)));
});

test('a plain-text name is refused: personal fields must be ciphertext', async () => {
  const d = db(A);
  let b = writeBatch(d);
  b.set(doc(d, 'users', A), { ...user(ID_A), name: 'Alice' });
  b.set(doc(d, 'loveIds', ID_A), { uid: A, publicKey: PUB });
  await assertFails(b.commit());
  b = writeBatch(d);
  b.set(doc(d, 'users', A), user(ID_A, { profile: 'Alice' }));
  b.set(doc(d, 'loveIds', ID_A), { uid: A, publicKey: PUB });
  await assertFails(b.commit());
  b = writeBatch(d);
  b.set(doc(d, 'users', A), user(ID_A));
  b.set(doc(d, 'loveIds', ID_A), { uid: A, publicKey: PUB, name: 'Alice' });
  await assertFails(b.commit());
  await signUp(A, ID_A); await signUp(B, ID_B);
  await assertFails(request(B, A, ID_A, { fromName: 'Bob' }));
  await assertFails(request(B, A, ID_A, { sealed: 'hi' }));
});

test('owner can edit profile and key but not Love ID or coupleId', async () => {
  await signUp(A, ID_A);
  await assertSucceeds(updateDoc(doc(db(A), 'users', A), { profile: 'd'.repeat(64), updatedAt: 2 }));
  await assertFails(updateDoc(doc(db(A), 'users', A), { loveId: 'ZZZZZZ' }));
  await assertFails(updateDoc(doc(db(A), 'users', A), { coupleId: 'made-up' }));
  await assertFails(updateDoc(doc(db(B), 'users', A), { profile: 'e'.repeat(64) }));
  await assertSucceeds(updateDoc(doc(db(A), 'loveIds', ID_A), { publicKey: 'n'.repeat(392) }));
  await assertFails(updateDoc(doc(db(B), 'loveIds', ID_A), { publicKey: 'n'.repeat(392) }));
  await assertFails(updateDoc(doc(db(A), 'loveIds', ID_A), { uid: B }));
});

test('link request: only as yourself, only to the real owner of the ID, never to yourself', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B); await signUp(C, ID_C);
  await assertFails(request(B, A, ID_C));
  await assertFails(request(B, B, ID_B));
  await assertFails(setDoc(doc(db(B), 'linkRequests', C), { from: C, fromPublicKey: PUB, to: A, toLoveId: ID_A, sealed: CIPHER, createdAt: 1 }));
  await assertSucceeds(request(B, A, ID_A));
  await assertSucceeds(getDoc(doc(db(A), 'linkRequests', B)));
  await assertSucceeds(getDocs(query(collection(db(A), 'linkRequests'), where('to', '==', A))));
  await assertFails(getDoc(doc(db(C), 'linkRequests', B)));
  await assertFails(updateDoc(doc(db(A), 'linkRequests', B), { to: C }));
});

test('the sender can read their own request slot while it is empty; others cannot', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B);
  await assertSucceeds(getDoc(doc(db(B), 'linkRequests', B)));
  await assertFails(getDoc(doc(db(A), 'linkRequests', B)));
  await assertSucceeds(getDoc(doc(db(A), 'users', A)));
  await assertSucceeds(getDoc(doc(db(C), 'users', C)));
});

test('accepting links both, and each can then read the other and the couple', async () => {
  await linked();
  await assertSucceeds(getDoc(doc(db(A), 'users', B)));
  await assertSucceeds(getDoc(doc(db(B), 'users', A)));
  await assertSucceeds(getDoc(doc(db(B), 'couples', 'couple1')));
  await signUp(C, ID_C);
  await assertFails(getDoc(doc(db(C), 'couples', 'couple1')));
  await assertFails(getDoc(doc(db(C), 'users', A)));
});

test('the sender cannot accept their own request, and nobody can link without a request', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B);
  await assertFails(accept(A, B));
  await request(B, A, ID_A);
  await assertFails(accept(B, B, 'couple1', [B, A]));
  await assertFails(accept(B, A, 'couple1', [A, B]));
});

test('a third person cannot accept a request sent to someone else', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B); await signUp(C, ID_C);
  await request(B, A, ID_A);
  await assertFails(accept(C, B));
});

test('a couple cannot be created without pointing both users at it', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B);
  await request(B, A, ID_A);
  await assertFails(setDoc(doc(db(A), 'couples', 'couple1'), couple([B, A], A)));
  const d = db(A);
  const batch = writeBatch(d);
  batch.set(doc(d, 'couples', 'couple1'), couple([B, A], A));
  batch.update(doc(d, 'users', A), { coupleId: 'couple1', updatedAt: 2 });
  await assertFails(batch.commit());
});

test('one partner at a time', async () => {
  await linked();
  await signUp(C, ID_C);
  // Carol asks Alice, who is already linked: Alice cannot accept.
  await request(C, A, ID_A);
  await assertFails(accept(A, C, 'couple2'));
  // Bob, already linked, cannot send a new request.
  await assertFails(request(B, C, ID_C));
});

test('a linked user cannot be pulled into another couple by a stranger', async () => {
  await signUp(A, ID_A); await signUp(B, ID_B); await signUp(C, ID_C);
  // Carol tries to point Alice at a couple without any request from Alice.
  const d = db(C);
  const batch = writeBatch(d);
  batch.set(doc(d, 'couples', 'evil'), couple([A, C], C));
  batch.update(doc(d, 'users', A), { coupleId: 'evil', updatedAt: 2 });
  batch.update(doc(d, 'users', C), { coupleId: 'evil', updatedAt: 2 });
  await assertFails(batch.commit());
});

test('either partner can unlink; afterwards they cannot read each other', async () => {
  await linked();
  await assertSucceeds(unlink(B, A));
  await assertFails(getDoc(doc(db(A), 'users', B)));
  const snap = await getDoc(doc(db(A), 'users', A));
  if (snap.data().coupleId !== null) throw new Error('still linked');
});

test('unlink must clear both users, and outsiders cannot unlink a couple', async () => {
  await linked();
  await signUp(C, ID_C);
  await assertFails(updateDoc(doc(db(A), 'couples', 'couple1'), { status: 'unlinked', unlinkedAt: 3, unlinkedBy: A }));
  await assertFails(updateDoc(doc(db(A), 'users', A), { coupleId: null, updatedAt: 3 }));
  const d = db(C);
  const batch = writeBatch(d);
  batch.update(doc(d, 'couples', 'couple1'), { status: 'unlinked', unlinkedAt: 3, unlinkedBy: C });
  batch.update(doc(d, 'users', A), { coupleId: null, updatedAt: 3 });
  batch.update(doc(d, 'users', B), { coupleId: null, updatedAt: 3 });
  await assertFails(batch.commit());
});

test('after unlinking, each can link again', async () => {
  await linked();
  await unlink(A, B);
  await signUp(C, ID_C);
  await request(C, A, ID_A);
  await assertSucceeds(accept(A, C, 'couple2'));
});

test('couple members cannot be changed, and couples cannot be deleted', async () => {
  await linked();
  await assertFails(updateDoc(doc(db(A), 'couples', 'couple1'), { members: [A, C] }));
  await assertFails(deleteDoc(doc(db(A), 'couples', 'couple1')));
  await assertSucceeds(updateDoc(doc(db(A), 'couples', 'couple1'), { startDate: CIPHER, [`keys.${B}`]: { key: CIPHER, for: 'abcd' }, [`profiles.${A}`]: CIPHER }));
  await assertFails(updateDoc(doc(db(A), 'couples', 'couple1'), { startDate: '2020-01-01' }));
  await assertFails(updateDoc(doc(db(A), 'couples', 'couple1'), { [`keys.${C}`]: { key: CIPHER, for: 'abcd' } }));
});

test('account deletion: only your own, and only when not linked', async () => {
  await linked();
  await assertFails(deleteDoc(doc(db(A), 'users', A)));
  await unlink(A, B);
  await assertFails(deleteDoc(doc(db(B), 'users', A)));
  await assertFails(deleteDoc(doc(db(B), 'loveIds', ID_A)));
  await assertSucceeds(deleteDoc(doc(db(A), 'loveIds', ID_A)));
  await assertSucceeds(deleteDoc(doc(db(A), 'users', A)));
});
