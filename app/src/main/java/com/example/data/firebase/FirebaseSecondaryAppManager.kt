package com.example.data.firebase

import android.content.Context
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Provides a completely isolated Secondary FirebaseApp instance for Main Admin authentication
 * and Firestore operations so logging into, using, or logging out of the Admin Dashboard
 * never overwrites or logs out the active normal User session.
 */
object FirebaseSecondaryAppManager {
    private const val ADMIN_APP_NAME = "saidia_sn_admin_secondary"

    @Synchronized
    fun getAdminApp(context: Context): FirebaseApp {
        val appContext = context.applicationContext
        val existing = FirebaseApp.getApps(appContext).firstOrNull { it.name == ADMIN_APP_NAME }
        if (existing != null) return existing

        val defaultOptions = FirebaseOptions.fromResource(appContext)
            ?: FirebaseApp.getInstance().options
        return FirebaseApp.initializeApp(appContext, defaultOptions, ADMIN_APP_NAME)
    }

    fun getAdminAuth(context: Context): FirebaseAuth {
        return FirebaseAuth.getInstance(getAdminApp(context))
    }

    fun getAdminFirestore(context: Context): FirebaseFirestore {
        val databaseId = context.applicationContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(getAdminApp(context), databaseId)
    }
}
