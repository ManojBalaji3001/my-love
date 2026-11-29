package com.mb.mylove.data.remote

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.mb.mylove.BuildConfig
import com.mb.mylove.R
import com.mb.mylove.crypto.ADMIN_PUBLIC_KEY
import com.mb.mylove.crypto.Crypto
import com.mb.mylove.crypto.KeyVault
import java.util.Base64
import java.util.concurrent.ConcurrentHashMap
import org.json.JSONObject
import com.mb.mylove.domain.LoveId
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await

/** What happened when a link request was sent. */
enum class SendResult { SENT, INVALID_CODE, NOT_FOUND, OWN_CODE, FAILED }

/** A step in phone sign-in, reported back to the screen. */
sealed interface PhoneStep {
    /** The SMS is on its way; the user now types the code. */
    data class CodeSent(val verificationId: String) : PhoneStep

    /** The phone confirmed the number by itself, with no code to type. */
    data object SignedIn : PhoneStep

    data class Failed(val reason: String?) : PhoneStep
}

/**
 * The account, and linking with a partner. This is the only class that talks to Firebase
 * Authentication and to the users, loveIds, linkRequests and couples collections.
 *
 * The server holds very little: a name, an age band, the Love ID and who the user is linked to.
 * Journals, people, dates and check-in answers are never sent from here.
 *
 * Everything a person wrote is encrypted on the phone before it is sent (see [Crypto]):
 *  - the account profile (name) for the admin key, so support staff can read it and nobody else;
 *  - a link request for the receiver's key, so only they can read who is asking;
 *  - the couple's shared data under the couple's key, which only the two partners' phones hold.
 * Identifiers, the age band and timestamps are not encrypted: the server needs them to apply
 * the rules.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class AccountRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val vault: KeyVault,
) {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(FIRESTORE_DATABASE)

    init {
        // Test builds talk to the emulators on the development machine, never to the real project.
        if (BuildConfig.DEBUG && BuildConfig.USE_FIREBASE_EMULATOR) {
            auth.useEmulator(EMULATOR_HOST, 9099)
            db.useEmulator(EMULATOR_HOST, 8080)
        }
    }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private fun userRef(uid: String) = db.collection(USERS).document(uid)
    private fun requestRef(fromUid: String) = db.collection(REQUESTS).document(fromUid)

    val uid: String? get() = auth.currentUser?.uid

    /** Set while an account is being deleted, so nothing recreates the record half-way through. */
    @Volatile private var deleting = false

    private val authUid: Flow<String?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { trySend(it.currentUser?.uid) }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }.distinctUntilChanged()

    val session: StateFlow<Session> = authUid.flatMapLatest { uid ->
        if (uid == null) {
            flowOf(Session.Local)
        } else {
            userRef(uid).observe().map { it?.toUser() }.distinctUntilChanged().flatMapLatest { me ->
                when {
                    me == null -> flowOf(Session.SettingUp)
                    me.coupleId == null -> combine(observeOutgoing(uid), observeIncoming(uid)) { outgoing, incoming ->
                        Session.SignedIn(me, outgoing, incoming)
                    }
                    else -> observeCouple(me.coupleId, uid).flatMapLatest { couple ->
                        val partnerUid = couple?.members?.firstOrNull { it != uid }
                        if (partnerUid == null) {
                            flowOf(Session.Linked(me, couple, null))
                        } else {
                            userRef(partnerUid).observe().map { Session.Linked(me, couple, it?.toUser()) }.distinctUntilChanged()
                        }
                    }
                }
            }
        }
    }.stateIn(scope, SharingStarted.Eagerly, Session.Loading)

    // ---- Signing in ----

    /** Shows Google's account sheet and signs in with the chosen account. Throws if it fails or is cancelled. */
    suspend fun signInWithGoogle(activity: Activity) {
        val option = GetSignInWithGoogleOption.Builder(context.getString(R.string.default_web_client_id)).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val credential = CredentialManager.create(activity).getCredential(activity, request).credential
        check(credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            "Unexpected credential type"
        }
        val idToken = GoogleIdTokenCredential.createFrom(credential.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
    }

    /** Starts phone sign-in. [number] must be in international form, such as +919876543210. */
    fun startPhoneSignIn(activity: Activity, number: String, onStep: (PhoneStep) -> Unit) {
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                auth.signInWithCredential(credential)
                    .addOnSuccessListener { onStep(PhoneStep.SignedIn) }
                    .addOnFailureListener { onStep(PhoneStep.Failed(it.localizedMessage)) }
            }

            override fun onVerificationFailed(e: FirebaseException) = onStep(PhoneStep.Failed(e.localizedMessage))

            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) =
                onStep(PhoneStep.CodeSent(verificationId))
        }
        val options = PhoneAuthOptions.newBuilder(auth)
            .setPhoneNumber(number)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    suspend fun confirmPhoneCode(verificationId: String, code: String) {
        auth.signInWithCredential(PhoneAuthProvider.getCredential(verificationId, code)).await()
    }

    /**
     * Makes sure the signed-in user has a server record, a Love ID and a key pair on this phone.
     * Safe to call again. Returns false when it could not be done, for example with no connection.
     */
    suspend fun ensureProfile(name: String, ageBand: String): Boolean {
        val uid = uid ?: return false
        if (deleting) return false
        return runCatching {
            val publicKey = vault.ensure(uid)
            val existing = userRef(uid).get().await()
            if (existing.exists()) {
                // A reinstall or a new phone has a new key: publish it so data can reach this phone.
                val loveId = existing.getString("loveId")
                if (existing.getString("publicKey") != publicKey && loveId != null) publishKey(uid, loveId, publicKey)
                return@runCatching true
            }
            val profile = sealProfile(name)
            // A Love ID that is already taken makes the write fail; try a few different ones.
            repeat(LOVE_ID_ATTEMPTS) {
                val code = LoveId.generate()
                val now = System.currentTimeMillis()
                val created = runCatching {
                    db.batch()
                        .set(
                            userRef(uid),
                            mapOf(
                                "profile" to profile,
                                "publicKey" to publicKey,
                                "ageBand" to ageBand,
                                "loveId" to code,
                                "coupleId" to null,
                                "createdAt" to now,
                                "updatedAt" to now,
                            ),
                        )
                        .set(db.collection(LOVE_IDS).document(code), mapOf("uid" to uid, "publicKey" to publicKey))
                        .commit()
                        .await()
                }.isSuccess
                if (created) return@runCatching true
            }
            false
        }.getOrDefault(false)
    }

    private fun sealProfile(name: String): String =
        Crypto.sealForAdmin(ADMIN_PUBLIC_KEY, JSONObject().put("name", cleanName(name)).toString())

    private fun cleanName(name: String) = name.trim().take(MAX_NAME).ifEmpty { "My Love user" }

    private suspend fun publishKey(uid: String, loveId: String, publicKey: String) {
        db.batch()
            .update(userRef(uid), mapOf("publicKey" to publicKey, "updatedAt" to System.currentTimeMillis()))
            .update(db.collection(LOVE_IDS).document(loveId), mapOf("publicKey" to publicKey))
            .commit()
            .await()
    }

    /**
     * Brings the server's copy of this account in step with the phone: the public key, the
     * encrypted name and the age band. [changed] says whether the name or band differ from what
     * was last sent, since the phone cannot read back what it encrypted for the admin key.
     * Returns true when the server is now up to date.
     */
    suspend fun syncProfile(me: RemoteUser, name: String, ageBand: String, changed: Boolean): Boolean = runCatching {
        val publicKey = vault.ensure(me.uid)
        if (me.publicKey != publicKey) publishKey(me.uid, me.loveId, publicKey)
        if (changed || me.ageBand != ageBand) {
            userRef(me.uid).update(
                mapOf("profile" to sealProfile(name), "ageBand" to ageBand, "updatedAt" to System.currentTimeMillis()),
            ).await()
        }
        true
    }.getOrDefault(false)

    /**
     * Keeps the couple's encrypted data in step: this user's name for the partner to read, and the
     * couple's key wrapped for the partner's current public key (it changes if they reinstall).
     */
    suspend fun syncCouple(session: Session.Linked, name: String) {
        val couple = session.couple ?: return
        val key = coupleKeys[couple.id] ?: return
        val updates = mutableMapOf<String, Any>()
        if (couple.myName != cleanName(name)) updates["profiles.${session.me.uid}"] = Crypto.encrypt(key, cleanName(name))
        val partner = session.partner
        if (partner != null && couple.partnerKeyFor != Crypto.fingerprint(partner.publicKey)) {
            updates["keys.${partner.uid}"] = wrapped(partner.publicKey, key)
        }
        if (updates.isNotEmpty()) runCatching { db.collection(COUPLES).document(couple.id).update(updates).await() }
    }

    private fun wrapped(publicKey: String, key: ByteArray): Map<String, String> =
        mapOf("key" to Crypto.wrapKeyForUser(publicKey, key), "for" to Crypto.fingerprint(publicKey))

    suspend fun signOut(activity: Activity?) {
        auth.signOut()
        if (activity != null) {
            runCatching { CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest()) }
        }
    }

    /** True when the user signed in recently enough for the server to allow deleting the account. */
    fun canDeleteAccountNow(): Boolean {
        val lastSignIn = auth.currentUser?.metadata?.lastSignInTimestamp ?: return false
        return System.currentTimeMillis() - lastSignIn < RECENT_SIGN_IN_MS
    }

    /**
     * Deletes the account and everything the server holds for it. A linked user is unlinked first.
     * Nothing on the phone is touched. Returns false if any step failed.
     */
    suspend fun deleteAccount(session: Session): Boolean {
        val user = auth.currentUser ?: return false
        deleting = true
        return runCatching {
            if (session is Session.Linked && !unlink(session)) return@runCatching false
            val me = (session as? Session.Linked)?.me ?: (session as? Session.SignedIn)?.me
            runCatching { requestRef(user.uid).delete().await() }
            runCatching {
                db.collection(REQUESTS).whereEqualTo("to", user.uid).get().await().documents.forEach { it.reference.delete().await() }
            }
            if (me != null) {
                db.collection(LOVE_IDS).document(me.loveId).delete().await()
                userRef(user.uid).delete().await()
            }
            user.delete().await()
            vault.delete(user.uid)
            true
        }.getOrDefault(false).also { deleting = false }
    }

    // ---- Linking ----

    suspend fun sendRequest(rawCode: String, myName: String, myStartEpochDay: Long?): SendResult {
        val uid = uid ?: return SendResult.FAILED
        val code = LoveId.normalize(rawCode)
        if (!LoveId.isValid(code)) return SendResult.INVALID_CODE
        return runCatching {
            val owner = db.collection(LOVE_IDS).document(code).get().await()
            val ownerUid = owner.getString("uid") ?: return@runCatching SendResult.NOT_FOUND
            val ownerKey = owner.getString("publicKey") ?: return@runCatching SendResult.NOT_FOUND
            if (ownerUid == uid) return@runCatching SendResult.OWN_CODE
            // Who is asking, and their start date, readable only on the receiver's phone.
            val payload = JSONObject().put("name", cleanName(myName))
            if (myStartEpochDay != null) payload.put("start", myStartEpochDay)
            requestRef(uid).set(
                mapOf(
                    "from" to uid,
                    "fromPublicKey" to vault.ensure(uid),
                    "to" to ownerUid,
                    "toLoveId" to code,
                    "sealed" to Crypto.sealForUser(ownerKey, payload.toString()),
                    "createdAt" to System.currentTimeMillis(),
                ),
            ).await()
            SendResult.SENT
        }.getOrDefault(SendResult.FAILED)
    }

    /** The sender takes their request back, or the receiver declines it. */
    suspend fun removeRequest(request: LinkRequest): Boolean =
        runCatching { requestRef(request.from).delete().await() }.isSuccess

    /**
     * Accepts a request: creates the couple and points both users at it in one write, so the two
     * are either both linked or neither. Fails if either of them is already linked.
     */
    suspend fun accept(request: LinkRequest, myName: String, startEpochDay: Long?): Boolean {
        val uid = uid ?: return false
        if (request.to != uid) return false
        val couple = db.collection(COUPLES).document()
        val now = System.currentTimeMillis()
        return runCatching {
            // The couple's key is made here and handed to each partner wrapped for their own key.
            val key = Crypto.newKey()
            val keys = mapOf(uid to wrapped(vault.ensure(uid), key), request.from to wrapped(request.fromPublicKey, key))
            db.batch()
                .set(
                    couple,
                    mapOf(
                        // The rules expect the sender first and the one who accepts second.
                        "members" to listOf(request.from, uid),
                        "status" to "active",
                        "keys" to keys,
                        "profiles" to mapOf(uid to Crypto.encrypt(key, cleanName(myName))),
                        "startDate" to startEpochDay?.let { Crypto.encrypt(key, it.toString()) },
                        "createdAt" to now,
                        "createdBy" to uid,
                    ),
                )
                .update(userRef(request.from), mapOf("coupleId" to couple.id, "updatedAt" to now))
                .update(userRef(uid), mapOf("coupleId" to couple.id, "updatedAt" to now))
                .delete(requestRef(request.from))
                .commit()
                .await()
        }.isSuccess
    }

    /** Disconnects the two accounts. Either partner can do this alone. */
    suspend fun unlink(session: Session.Linked): Boolean {
        val uid = uid ?: return false
        val couple = session.couple ?: return false
        val now = System.currentTimeMillis()
        return runCatching {
            val batch = db.batch()
                .update(db.collection(COUPLES).document(couple.id), mapOf("status" to "unlinked", "unlinkedAt" to now, "unlinkedBy" to uid))
            couple.members.forEach { member -> batch.update(userRef(member), mapOf("coupleId" to null, "updatedAt" to now)) }
            batch.commit().await()
        }.isSuccess
    }

    // ---- Listening ----

    private fun observeOutgoing(uid: String): Flow<LinkRequest?> = requestRef(uid).observe().map { it?.toRequest(uid) }

    private fun observeIncoming(uid: String): Flow<List<LinkRequest>> =
        db.collection(REQUESTS).whereEqualTo("to", uid).observe().map { docs -> docs.mapNotNull { it.toRequest(uid) } }

    /** Couple keys this phone has unwrapped, by couple. Kept in memory only. */
    private val coupleKeys = ConcurrentHashMap<String, ByteArray>()

    private fun observeCouple(id: String, uid: String): Flow<Couple?> = db.collection(COUPLES).document(id).observe().map { snap ->
        if (snap == null) return@map null
        @Suppress("UNCHECKED_CAST")
        val members = (snap.get("members") as? List<String>) ?: return@map null
        val partnerUid = members.firstOrNull { it != uid }
        val key = coupleKeys[id] ?: (snap.get("keys.$uid.key") as? String)?.let { wrappedKey ->
            runCatching { vault.unwrap(uid, Base64.getDecoder().decode(wrappedKey)) }.getOrNull()?.also { coupleKeys[id] = it }
        }
        fun read(field: String): String? = (snap.get(field) as? String)?.let { box -> key?.let { Crypto.decrypt(it, box) } }
        Couple(
            id = snap.id,
            members = members,
            canDecrypt = key != null,
            startEpochDay = read("startDate")?.toLongOrNull(),
            partnerName = partnerUid?.let { read("profiles.$it") },
            myName = read("profiles.$uid"),
            partnerKeyFor = partnerUid?.let { snap.get("keys.$it.for") as? String },
        )
    }.distinctUntilChanged()

    private fun DocumentSnapshot.toUser(): RemoteUser? {
        return RemoteUser(
            uid = id,
            ageBand = getString("ageBand") ?: "",
            loveId = getString("loveId") ?: return null,
            coupleId = getString("coupleId"),
            publicKey = getString("publicKey") ?: return null,
        )
    }

    private fun DocumentSnapshot.toRequest(myUid: String): LinkRequest? {
        val to = getString("to") ?: return null
        // Only the receiver's phone can open the sealed part.
        val payload = getString("sealed")?.takeIf { to == myUid }
            ?.let { box -> Crypto.open(Crypto.KIND_USER_BOX, box) { vault.unwrap(myUid, it) } }
            ?.let { runCatching { JSONObject(it) }.getOrNull() }
        return LinkRequest(
            from = getString("from") ?: return null,
            to = to,
            toLoveId = getString("toLoveId") ?: "",
            fromPublicKey = getString("fromPublicKey") ?: return null,
            fromName = payload?.optString("name").orEmpty(),
            startEpochDay = payload?.takeIf { it.has("start") }?.optLong("start"),
        )
    }

    /** A document as a stream: null while it does not exist or cannot be read. */
    private fun DocumentReference.observe(): Flow<DocumentSnapshot?> = callbackFlow {
        val registration = addSnapshotListener { snap, error ->
            trySend(if (error != null) null else snap?.takeIf { it.exists() })
        }
        awaitClose { registration.remove() }
    }

    private fun Query.observe(): Flow<List<DocumentSnapshot>> = callbackFlow {
        val registration = addSnapshotListener { snap, error ->
            trySend(if (error != null) emptyList() else snap?.documents.orEmpty())
        }
        awaitClose { registration.remove() }
    }

    private companion object {
        const val USERS = "users"
        const val LOVE_IDS = "loveIds"
        const val REQUESTS = "linkRequests"
        const val COUPLES = "couples"
        const val MAX_NAME = 40
        const val EMULATOR_HOST = "10.0.2.2"

        /** The project's Firestore database (Mumbai). It is a named database, not "(default)". */
        const val FIRESTORE_DATABASE = "main-db-mumbai"
        const val LOVE_ID_ATTEMPTS = 5
        const val RECENT_SIGN_IN_MS = 4 * 60 * 1000L
    }
}
