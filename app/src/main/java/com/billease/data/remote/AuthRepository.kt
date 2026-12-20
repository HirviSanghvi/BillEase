package com.billease.data.remote

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class AuthUserSession(
    val uid: String,
    val email: String,
    val shopName: String
)

/**
 * Handles Firebase Authentication + shop_lookup mapping so users can
 * sign in using their Shop Name + Password.
 *
 * Gracefully reports a clear message if google-services.json has not
 * been added yet.
 */
class AuthRepository(private val context: Context) {

    val isFirebaseReady: Boolean
        get() = try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }

    private val auth: FirebaseAuth?
        get() = if (isFirebaseReady) FirebaseAuth.getInstance() else null

    private val firestore: FirebaseFirestore?
        get() = if (isFirebaseReady) FirebaseFirestore.getInstance() else null

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    private fun normalizeShopKey(shopName: String): String =
        shopName.trim().lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_")

    /**
     * Creates a new Firebase Auth account, stores the shop profile in
     * `shops/{uid}`, and registers `shop_lookup/{normalizedShopName}`.
     */
    suspend fun createAccount(
        ownerName: String,
        mobile: String,
        email: String,
        shopName: String,
        password: String
    ): Result<AuthUserSession> {
        val firebaseAuth = auth ?: return Result.failure(
            IllegalStateException("Firebase is not configured yet. Please add app/google-services.json and rebuild.")
        )
        val db = firestore ?: return Result.failure(
            IllegalStateException("Firestore is not configured yet.")
        )

        return runCatching {
            val cleanShopName = shopName.trim()
            val cleanEmail = email.trim().lowercase(Locale.ROOT)
            val shopKey = normalizeShopKey(cleanShopName)

            // Ensure shop name isn't already taken
            val existingLookup = db.collection("shop_lookup").document(shopKey).get().await()
            if (existingLookup.exists()) {
                throw IllegalArgumentException("This shop name is already registered. Please choose another or sign in.")
            }

            // Create Firebase Auth user
            val authResult = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val uid = authResult.user?.uid ?: throw IllegalStateException("Failed to create user account.")

            val now = System.currentTimeMillis()
            val shopData = mapOf(
                "shopId" to uid,
                "ownerId" to uid,
                "ownerName" to ownerName.trim(),
                "phoneNumber" to mobile.trim(),
                "email" to cleanEmail,
                "shopName" to cleanShopName,
                "address" to "",
                "businessType" to "Retail",
                "isGstRegistered" to false,
                "gstin" to "",
                "createdAt" to now,
                "updatedAt" to now
            )

            // Write shop profile and lookup mapping
            db.collection("shops").document(uid).set(shopData).await()
            db.collection("shop_lookup").document(shopKey).set(
                mapOf(
                    "email" to cleanEmail,
                    "ownerUid" to uid,
                    "shopName" to cleanShopName
                )
            ).await()

            AuthUserSession(uid = uid, email = cleanEmail, shopName = cleanShopName)
        }
    }

    /**
     * Signs in using Shop Name + Password by resolving the linked email
     * from Firestore `shop_lookup/{normalizedShopName}`.
     */
    suspend fun signInWithShopName(
        shopName: String,
        password: String
    ): Result<AuthUserSession> {
        val firebaseAuth = auth ?: return Result.failure(
            IllegalStateException("Firebase is not configured yet. Please add app/google-services.json and rebuild.")
        )
        val db = firestore ?: return Result.failure(
            IllegalStateException("Firestore is not configured yet.")
        )

        return runCatching {
            val cleanShopName = shopName.trim()
            val shopKey = normalizeShopKey(cleanShopName)

            val lookupDoc = db.collection("shop_lookup").document(shopKey).get().await()
            if (!lookupDoc.exists()) {
                throw IllegalArgumentException("No account found for shop \"$cleanShopName\".")
            }

            val email = lookupDoc.getString("email")
                ?: throw IllegalStateException("Shop lookup record is missing email.")
            val storedShopName = lookupDoc.getString("shopName") ?: cleanShopName

            val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid ?: throw IllegalStateException("Sign-in failed.")

            AuthUserSession(uid = uid, email = email, shopName = storedShopName)
        }
    }

    /**
     * Sends a Firebase password-reset link to the user's registered email/Gmail ID.
     */
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        val firebaseAuth = auth ?: return Result.failure(
            IllegalStateException("Firebase is not configured yet. Please add app/google-services.json and rebuild.")
        )

        return runCatching {
            firebaseAuth.sendPasswordResetEmail(email.trim()).await()
            Unit
        }
    }

    fun signOut() {
        auth?.signOut()
    }
}
