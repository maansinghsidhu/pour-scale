package com.northfield.pourscale.data.sync

import android.app.Activity
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.northfield.pourscale.BuildConfig
import com.northfield.pourscale.domain.DrinkPreset
import com.northfield.pourscale.domain.EventScalerInput
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.Instant

data class CloudSyncState(
    val isFirebaseConfigured: Boolean = false,
    val signedInEmail: String? = null,
    val signedInUid: String? = null,
    val isSyncing: Boolean = false,
    val lastSyncLabel: String = "Not synced yet",
    val statusMessage: String? = null,
)

class CloudSyncRepository(context: Context) {
    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(CloudSyncState())
    val state: StateFlow<CloudSyncState> = _state.asStateFlow()

    init {
        refreshAuthSnapshot()
    }

    fun refreshAuthSnapshot() {
        val configured = isFirebaseReady()
        val user = if (configured) tenantAuth()?.currentUser else null
        _state.update {
            it.copy(
                isFirebaseConfigured = configured,
                signedInEmail = user?.email,
                signedInUid = user?.uid,
            )
        }
    }

    suspend fun signInWithGoogle(activity: Activity): Result<String> = withContext(Dispatchers.IO) {
        if (!isFirebaseReady()) {
            return@withContext Result.failure(
                IllegalStateException("Cloud Sync is offline in this preview build."),
            )
        }
        val webClientIdRes = appContext.resources.getIdentifier(
            "default_web_client_id",
            "string",
            appContext.packageName,
        )
        if (webClientIdRes == 0) {
            return@withContext Result.failure(
                IllegalStateException("Missing default_web_client_id for Google Sign-In."),
            )
        }
        val webClientId = appContext.getString(webClientIdRes)

        runCatching {
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            val credentialManager = CredentialManager.create(activity)
            val result = try {
                credentialManager.getCredential(activity, request)
            } catch (noCred: NoCredentialException) {
                throw IllegalStateException(
                    "No Google account available on this device. Add one in Android Settings to sync.",
                    noCred,
                )
            }
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleToken.idToken, null)
                val auth = requireNotNull(tenantAuth())
                val authResult = auth.signInWithCredential(firebaseCred).await()
                val email = authResult.user?.email ?: googleToken.id
                refreshAuthSnapshot()
                _state.update { it.copy(statusMessage = "Signed in as $email") }
                email
            } else {
                error("Unsupported credential type returned.")
            }
        }.onFailure { err ->
            _state.update { it.copy(statusMessage = "Sign-in paused: ${err.message}") }
        }
    }

    suspend fun signOut() = withContext(Dispatchers.IO) {
        tenantAuth()?.signOut()
        refreshAuthSnapshot()
        _state.update { it.copy(statusMessage = "Signed out of cloud sync.") }
    }

    suspend fun syncEventsAndPresets(
        events: List<EventScalerInput>,
        presets: List<DrinkPreset>,
        brandName: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        val auth = tenantAuth()
        val uid = auth?.currentUser?.uid
        val db = namedFirestore()
        if (auth == null || uid == null || db == null) {
            return@withContext Result.failure(
                IllegalStateException("Sign in with Google to sync events across devices."),
            )
        }

        _state.update { it.copy(isSyncing = true, statusMessage = null) }
        return@withContext runCatching {
            val userRoot = db.collection("users").document(uid)
            events.forEach { event ->
                val payload = mapOf(
                    "id" to event.id,
                    "eventName" to event.eventName,
                    "clientName" to event.clientName,
                    "guestCount" to event.guestCount,
                    "durationHours" to event.durationHours,
                    "weatherCondition" to event.weatherCondition.name,
                    "barServiceStyle" to event.barServiceStyle.name,
                    "chafingCourseStyle" to event.chafingCourseStyle.name,
                    "winePourOz" to event.winePourOz,
                    "spiritPourOz" to event.spiritPourOz,
                    "spillageBufferPercent" to event.spillageBufferPercent,
                    "glasswareBufferPercent" to event.glasswareBufferPercent,
                    "dietaryNotes" to event.dietaryNotes,
                    "updatedAtEpochMs" to event.updatedAtEpochMs,
                )
                userRoot.collection("records").document("event_proposals")
                    .collection("items").document(event.id)
                    .set(payload, SetOptions.merge())
                    .await()
            }
            presets.forEach { preset ->
                val payload = mapOf(
                    "id" to preset.id,
                    "name" to preset.name,
                    "barStyle" to preset.barStyle.name,
                    "notes" to preset.notes,
                )
                userRoot.collection("records").document("drink_recipes")
                    .collection("items").document(preset.id)
                    .set(payload, SetOptions.merge())
                    .await()
            }
            userRoot.collection("preferences").document("app_settings")
                .set(mapOf("brandName" to brandName, "syncedAt" to Instant.now().toString()), SetOptions.merge())
                .await()

            val stamp = "Synced ${events.size} event(s) at ${Instant.now().toString().take(16)}Z"
            _state.update { it.copy(isSyncing = false, lastSyncLabel = stamp, statusMessage = stamp) }
            stamp
        }.onFailure { err ->
            _state.update {
                it.copy(isSyncing = false, statusMessage = "Cloud sync failed: ${err.message}")
            }
        }
    }

    fun clearStatusMessage() {
        _state.update { it.copy(statusMessage = null) }
    }

    private fun isFirebaseReady(): Boolean = runCatching {
        FirebaseApp.getApps(appContext).isNotEmpty()
    }.getOrDefault(false)

    private fun tenantAuth(): FirebaseAuth? = if (!isFirebaseReady()) {
        null
    } else {
        runCatching {
            FirebaseAuth.getInstance().apply {
                setTenantId(BuildConfig.FIREBASE_TENANT_ID)
            }
        }.getOrNull()
    }

    private fun namedFirestore(): FirebaseFirestore? = if (!isFirebaseReady()) {
        null
    } else {
        runCatching {
            FirebaseFirestore.getInstance(FirebaseApp.getInstance(), BuildConfig.FIRESTORE_DATABASE_ID)
        }.getOrNull()
    }
}
