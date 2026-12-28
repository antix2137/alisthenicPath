const { initializeTestEnvironment, assertFails, assertSucceeds } = require('@firebase/rules-unit-testing')
const { doc, collection, getDocs, getDoc, setDoc, deleteDoc, serverTimestamp, Bytes, runTransaction, setLogLevel } = require('firebase/firestore')
const assert = require('node:assert/strict')
const fs = require('node:fs')

async function test() {
  assert.match(process.env.FIRESTORE_EMULATOR_HOST || '', /^(127\.0\.0\.1|localhost):\d+$/)
  setLogLevel('silent')
  const env = await initializeTestEnvironment({
    projectId: 'demo-calisthenics-path',
    firestore: { rules: fs.readFileSync('firestore.rules', 'utf8') }
  })
  try {
    await env.clearFirestore()
    const user = (uid, provider = 'google.com') =>
      env.authenticatedContext(uid, { firebase: { sign_in_provider: provider } }).firestore()
    const owner = user('first')
    const ref = db => doc(db, 'trainingSaves', 'first')
    const data = (size = 10) => ({
      payload: Bytes.fromUint8Array(new Uint8Array(size)),
      schema: 1,
      updated: serverTimestamp()
    })
    await assertSucceeds(setDoc(ref(owner), data()))
    await assertSucceeds(runTransaction(owner, async tx => {
      const current = await tx.get(ref(owner))
      assert.equal(current.get('schema'), 1)
      tx.set(ref(owner), data(900000))
    }))
    console.log('PASS owner create and transactional update at size limit')
    for (const [label, client] of [
      ['guest', env.unauthenticatedContext().firestore()],
      ['different UID', user('second')],
      ['non-Google provider', user('first', 'password')]
    ]) {
      await assertFails(getDoc(ref(client)))
      await assertFails(setDoc(ref(client), data()))
      await assertFails(deleteDoc(ref(client)))
      console.log('PASS denied read, write and delete for ' + label)
    }
    await assertFails(getDocs(collection(owner, 'trainingSaves')))
    await assertFails(setDoc(doc(owner, 'other', 'first'), data()))
    for (const invalid of [
      { ...data(), schema: 2 }, data(900001), { ...data(), extra: true },
      { ...data(), payload: 'not bytes' }, { ...data(), updated: new Date(0) },
      { schema: 1, updated: serverTimestamp() }
    ]) await assertFails(setDoc(ref(owner), invalid))
    assert.equal((await getDoc(ref(owner))).get('payload').toUint8Array().length, 900000)
    console.log('PASS rejected collection listing, unrelated paths and six invalid writes')
    await assertSucceeds(deleteDoc(ref(owner)))
    assert.equal((await getDoc(ref(owner))).exists(), false)
    console.log('PASS owner delete and read missing save')
  } finally {
    await env.cleanup()
  }
}
test().catch(error => { console.error(error); process.exitCode = 1 })
