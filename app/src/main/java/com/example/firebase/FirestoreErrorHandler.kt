package com.example.firebase

import android.util.Log
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

/**
 * Formats Firestore errors without leaking raw PII (emails, tokens, or full user IDs)
 * into logcat or crash telemetry. Verbose diagnostic JSON is emitted only in debug builds.
 */
fun handleFirestoreError(
    exception: Throwable,
    operationType: OperationType,
    path: String?
): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = try {
        FirebaseAuth.getInstance().currentUser
    } catch (_: Exception) {
        null
    }

    val providerIds = currentUser?.providerData?.map { it.providerId } ?: emptyList()
    val errorCode = (rootError as? FirebaseFirestoreException)?.code?.name ?: rootError::class.java.simpleName

    val sanitizedPath = path?.replace(Regex("users/[^/]+"), "users/[redacted]")
    val safeAuthInfo = JSONObject().apply {
        put("authenticated", currentUser != null)
        put("emailVerified", currentUser?.isEmailVerified ?: false)
        put("providers", JSONArray(providerIds))
    }

    val errorInfoJson = JSONObject().apply {
        put("code", errorCode)
        put("operationType", operationType.value)
        put("path", sanitizedPath)
        put("authInfo", safeAuthInfo)
        if (BuildConfig.DEBUG) {
            put("debugMessage", rootError.message ?: rootError::class.java.simpleName)
        }
    }

    val jsonString = errorInfoJson.toString()
    if (BuildConfig.DEBUG) {
        Log.e("FirestoreError", "Firestore Error: $jsonString")
    }
    return jsonString
}
