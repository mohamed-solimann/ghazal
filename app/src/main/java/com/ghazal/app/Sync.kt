package com.ghazal.app

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.MetadataChanges
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

/**
 * Progress sync. The phone is the source of truth: everything is saved locally first and the
 * app never waits on the network. Signing in is optional and only adds a copy in the cloud.
 * Merging is a union (see Store.mergeFrom), so two devices can never delete each other's work.
 */
class Syncer(private val ctx: Context, private val store: Store) {

    private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }

    var user by mutableStateOf<FirebaseUser?>(null)
        private set
    var phase by mutableStateOf(Phase.OFF)
        private set
    var lastSync by mutableStateOf(0L)
        private set
    var note by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set

    enum class Phase { OFF, SYNCING, SYNCED, OFFLINE, ERROR }

    private var listener: ListenerRegistration? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var pushJob: Job? = null

    fun start() {
        user = auth.currentUser
        auth.addAuthStateListener { a ->
            val u = a.currentUser
            val changed = u?.uid != user?.uid
            user = u
            if (u == null) {
                listener?.remove()
                listener = null
                phase = Phase.OFF
                note = ""
            } else if (changed || listener == null) {
                listen()
            }
        }
        store.onLocalChange = { if (auth.currentUser != null) pushSoon() }
        if (auth.currentUser != null) listen()
    }

    fun signInClient(): GoogleSignInClient {
        val web = try {
            ctx.getString(R.string.default_web_client_id)
        } catch (e: Exception) {
            ""
        }
        val b = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN).requestEmail()
        if (web.isNotBlank()) b.requestIdToken(web)
        return GoogleSignIn.getClient(ctx, b.build())
    }

    fun signInIntent(): Intent = signInClient().signInIntent

    /** Called with the result of the Google account picker. */
    fun completeSignIn(data: Intent?) {
        if (data == null) return
        busy = true
        note = ""
        try {
            val acct = GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
            val token = acct.idToken
            if (token.isNullOrBlank()) {
                busy = false
                note = "جوجل مبعتش بيانات الدخول. جرّب تاني."
                return
            }
            auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null))
                .addOnCompleteListener { t ->
                    busy = false
                    if (!t.isSuccessful) {
                        phase = Phase.ERROR
                        note = "تسجيل الدخول ما كملش." + why(t.exception) + " جرّب تاني."
                    } else {
                        note = ""
                        pushSoon(0)
                    }
                }
        } catch (e: ApiException) {
            busy = false
            note = if (e.statusCode == 12501) "" else "تسجيل الدخول ما كملش (${e.statusCode})."
        } catch (e: Exception) {
            busy = false
            note = "تسجيل الدخول ما كملش."
        }
    }

    fun signOut() {
        pushNow()
        signInClient().signOut()
        auth.signOut()
        note = ""
    }

    /** a short arabic reason, so a failure can be reported instead of guessed */
    private fun why(e: Exception?): String = when (e) {
        is com.google.firebase.FirebaseNetworkException -> " مفيش اتصال بالنت."
        is com.google.firebase.auth.FirebaseAuthInvalidCredentialsException -> " بيانات الحساب مرفوضة من السيرفر."
        is com.google.firebase.auth.FirebaseAuthInvalidUserException -> " الحساب مش متاح."
        null -> ""
        else -> " (" + e.javaClass.simpleName + ")"
    }

    private fun doc(uid: String): DocumentReference = db.collection("users").document(uid)

    private fun listen() {
        val u = user ?: return
        listener?.remove()
        phase = Phase.SYNCING
        listener = doc(u.uid).addSnapshotListener(MetadataChanges.INCLUDE) { snap, err ->
            if (err != null) {
                phase = Phase.OFFLINE
                note = ""
                return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                pushSoon(0)
                return@addSnapshotListener
            }
            val remote = readBlob(snap.data)
            if (remote == null) return@addSnapshotListener
            val merged = store.mergeFrom(remote)
            if (merged != remote) pushSoon(1200)
            if (!snap.metadata.isFromCache) {
                phase = Phase.SYNCED
                lastSync = System.currentTimeMillis()
                note = ""
            }
        }
    }

    fun pushSoon(delayMs: Long = 1500) {
        if (auth.currentUser == null) return
        pushJob?.cancel()
        pushJob = scope.launch {
            if (delayMs > 0) delay(delayMs)
            pushNow()
        }
    }

    /** Merge with whatever is in the cloud right now, then write the union back. */
    fun pushNow() {
        val uid = auth.currentUser?.uid ?: return
        scope.launch {
            try {
                val ref = doc(uid)
                db.runTransaction { t ->
                    val snap = t.get(ref)
                    val remote = if (snap.exists()) readBlob(snap.data) else null
                    val merged = if (remote == null) store.buildJson() else store.mergeFrom(remote)
                    val data = packBlob(merged)
                    t.set(ref, data)
                    null
                }.await()
                phase = Phase.SYNCED
                lastSync = System.currentTimeMillis()
                note = ""
            } catch (e: Exception) {
                phase = Phase.OFFLINE
            }
        }
    }

    private fun packBlob(json: JSONObject): Map<String, Any> {
        val s = json.toString()
        val parts = if (s.isEmpty()) listOf("") else s.chunked(600_000)
        val map = HashMap<String, Any>()
        map["chunks"] = parts.size
        map["updatedAt"] = System.currentTimeMillis()
        parts.forEachIndexed { i, p -> map["c$i"] = p }
        return map
    }

    private fun readBlob(data: Map<String, Any>?): JSONObject? {
        if (data == null) return null
        val n = (data["chunks"] as? Number)?.toInt() ?: 0
        if (n <= 0) return null
        val sb = StringBuilder()
        for (i in 0 until n) sb.append(data["c$i"] as? String ?: "")
        if (sb.isEmpty()) return null
        return try {
            JSONObject(sb.toString())
        } catch (e: Exception) {
            null
        }
    }
}
