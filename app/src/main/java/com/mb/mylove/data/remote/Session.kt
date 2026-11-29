package com.mb.mylove.data.remote

/**
 * A signed-in user's record on the server. The name is not here: it is stored encrypted, and
 * only the couple (and, for account support, the admin key) can read it.
 */
data class RemoteUser(
    val uid: String,
    val ageBand: String,
    val loveId: String,
    val coupleId: String?,
    val publicKey: String,
)

/** A request to link, sent by [from] to the owner of a Love ID. */
data class LinkRequest(
    val from: String,
    val to: String,
    val toLoveId: String,
    val fromPublicKey: String,
    /** Decrypted on the receiver's phone; blank on the sender's own copy, or if it cannot be read. */
    val fromName: String,
    /** The sender's "together since" date, so the two can settle on one when they differ. */
    val startEpochDay: Long?,
)

/** A couple, with the encrypted fields already decrypted when this phone holds the couple's key. */
data class Couple(
    val id: String,
    val members: List<String>,
    /** False until this phone has been given the couple's key, for example just after a reinstall. */
    val canDecrypt: Boolean,
    val startEpochDay: Long?,
    val partnerName: String?,
    /** What this user's own encrypted profile in the couple currently says. */
    val myName: String?,
    /** The fingerprint of the public key the partner's copy of the couple key was wrapped for. */
    val partnerKeyFor: String?,
)

/** Which of the three states the app is in, with what each state knows. */
sealed interface Session {
    /** Not yet known: the saved sign-in is still being read. */
    data object Loading : Session

    /** No account. Nothing leaves the phone. */
    data object Local : Session

    /** Signed in, but the server record has not arrived or been created yet. */
    data object SettingUp : Session

    data class SignedIn(
        val me: RemoteUser,
        /** The request this user sent and is waiting on, if any. */
        val outgoing: LinkRequest?,
        /** Requests other people sent to this user's Love ID. */
        val incoming: List<LinkRequest>,
    ) : Session

    data class Linked(
        val me: RemoteUser,
        val couple: Couple?,
        val partner: RemoteUser?,
    ) : Session {
        val partnerName: String? get() = couple?.partnerName
    }

    val isSignedIn: Boolean get() = this is SignedIn || this is Linked || this is SettingUp
}
