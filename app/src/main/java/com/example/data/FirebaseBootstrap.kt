package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.firestore.FirebaseFirestore

object FirebaseBootstrap {
    private const val TAG = "FirebaseBootstrap"

    @Volatile
    private var cachedFirestore: FirebaseFirestore? = null

    @Volatile
    var lastInitError: String? = null
        private set

    @Synchronized
    fun ensureFirebaseApp(context: Context): FirebaseApp? {
        val appContext = context.applicationContext
        val existingApps = runCatching { FirebaseApp.getApps(appContext) }.getOrDefault(emptyList())
        if (existingApps.isNotEmpty()) {
            return runCatching { FirebaseApp.getInstance() }.getOrElse { existingApps.firstOrNull() }
        }

        // 1. Standard Google Services resource initialization
        val defaultApp = runCatching { FirebaseApp.initializeApp(appContext) }
            .onFailure { Log.w(TAG, "Standard FirebaseApp.initializeApp failed", it) }
            .getOrNull()
        if (defaultApp != null) {
            return defaultApp
        }

        // 2. Fallback: explicitly read Google Services generated string resources across both
        // applicationId (appContext.packageName) and library namespace (com.example)
        val options = buildOptionsFromResources(appContext)
        if (options != null) {
            return runCatching {
                FirebaseApp.initializeApp(appContext, options)
            }.onFailure { err ->
                lastInitError = err.localizedMessage ?: err.toString()
                Log.e(TAG, "Explicit FirebaseApp.initializeApp(context, options) failed", err)
            }.getOrNull()
        }

        lastInitError = "Firebase configuration resources (google_app_id / google_api_key / project_id) were not found in this APK. Ensure app/google-services.json is included before building."
        Log.e(TAG, lastInitError!!)
        return null
    }

    @Synchronized
    fun getFirestore(context: Context): FirebaseFirestore? {
        cachedFirestore?.let { return it }

        val appContext = context.applicationContext
        val firebaseApp = ensureFirebaseApp(appContext) ?: return null

        val databaseId = runCatching {
            appContext.getString(R.string.firestore_database_id).trim()
        }.getOrDefault("")

        if (databaseId.isBlank()) {
            lastInitError = "Missing firestore_database_id in firebase_applet_config.xml."
            Log.e(TAG, lastInitError!!)
            return null
        }

        return try {
            val instance = FirebaseFirestore.getInstance(firebaseApp, databaseId)
            cachedFirestore = instance
            lastInitError = null
            Log.i(TAG, "Initialized FirebaseFirestore for database=$databaseId project=${firebaseApp.options.projectId}")
            instance
        } catch (e: Exception) {
            lastInitError = e.localizedMessage ?: e.toString()
            Log.e(TAG, "Failed to obtain FirebaseFirestore for database=$databaseId", e)
            null
        }
    }

    fun ensureInitialized(context: Context): Boolean = getFirestore(context) != null

    private fun buildOptionsFromResources(context: Context): FirebaseOptions? {
        val appId = resolveStringResource(context, "google_app_id")
        val apiKey = resolveStringResource(context, "google_api_key")
        val projectId = resolveStringResource(context, "project_id")
        if (appId.isNullOrBlank() || apiKey.isNullOrBlank() || projectId.isNullOrBlank()) {
            return null
        }

        val senderId = resolveStringResource(context, "gcm_defaultSenderId")
        val storageBucket = resolveStringResource(context, "google_storage_bucket")
        val databaseUrl = resolveStringResource(context, "firebase_database_url")

        val builder = FirebaseOptions.Builder()
            .setApplicationId(appId)
            .setApiKey(apiKey)
            .setProjectId(projectId)

        if (!senderId.isNullOrBlank()) builder.setGcmSenderId(senderId)
        if (!storageBucket.isNullOrBlank()) builder.setStorageBucket(storageBucket)
        if (!databaseUrl.isNullOrBlank()) builder.setDatabaseUrl(databaseUrl)

        return builder.build()
    }

    private fun resolveStringResource(context: Context, name: String): String? {
        val res = context.resources
        val packagesToTry = listOfNotNull(
            context.packageName,
            R::class.java.`package`?.name,
            "com.example"
        ).distinct()

        for (pkg in packagesToTry) {
            val id = res.getIdentifier(name, "string", pkg)
            if (id != 0) {
                val value = runCatching { res.getString(id) }.getOrNull()?.trim()
                if (!value.isNullOrEmpty()) return value
            }
        }
        return null
    }
}
