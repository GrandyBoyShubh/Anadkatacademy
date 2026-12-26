package com.example.notifications

import android.content.Context
import android.util.Log
import com.example.R
import com.example.data.AcademyBranch
import com.example.data.AcademicBoard
import com.example.data.UserProfile
import com.example.data.UserRole
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import java.util.Locale

object FcmTokenManager {
    private const val TAG = "FcmTokenManager"
    private const val PREFS_NAME = "academy_fcm_prefs"
    private const val KEY_TOPICS = "subscribed_topics"

    const val TOPIC_ALL_STUDENTS = "all_students"
    const val TOPIC_ALL_TEACHERS = "all_teachers"

    fun branchTopic(branch: AcademyBranch): String =
        "branch_${branch.name.lowercase(Locale.US)}"

    fun batchTopic(branch: AcademyBranch, board: AcademicBoard, grade: Int): String =
        "batch_${branch.name.lowercase(Locale.US)}_${board.name.lowercase(Locale.US)}_${grade.coerceIn(6, 12)}"

    fun desiredTopicsFor(profile: UserProfile): Set<String> {
        if (!profile.alertsEnabled) return emptySet()
        return if (profile.roleEnum == UserRole.TEACHER) {
            setOf(TOPIC_ALL_TEACHERS, branchTopic(profile.branchEnum))
        } else {
            setOf(
                TOPIC_ALL_STUDENTS,
                branchTopic(profile.branchEnum),
                batchTopic(profile.branchEnum, profile.boardEnum, profile.gradeInt)
            )
        }
    }

    suspend fun fetchToken(): Result<String> = try {
        val token = FirebaseMessaging.getInstance().token.await()
        Result.success(token)
    } catch (e: Exception) {
        Log.w(TAG, "Failed to fetch FCM token: ${e.message}")
        Result.failure(e)
    }

    suspend fun syncProfileAndTopics(
        context: Context,
        profile: UserProfile
    ): Result<String> {
        return try {
            val messaging = FirebaseMessaging.getInstance()
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val previousTopics = prefs.getStringSet(KEY_TOPICS, emptySet()).orEmpty().toSet()
            val targetTopics = desiredTopicsFor(profile)

            (previousTopics - targetTopics).forEach { oldTopic ->
                runCatching { messaging.unsubscribeFromTopic(oldTopic).await() }
            }
            targetTopics.forEach { newTopic ->
                runCatching { messaging.subscribeToTopic(newTopic).await() }
            }
            prefs.edit().putStringSet(KEY_TOPICS, targetTopics).apply()

            val token = messaging.token.await()
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            db.collection("notificationTokens").document(profile.uid).set(
                mapOf(
                    "uid" to profile.uid,
                    "token" to token,
                    "role" to profile.role,
                    "branch" to profile.branchEnum.name,
                    "board" to profile.boardEnum.name,
                    "grade" to profile.gradeInt,
                    "stream" to profile.streamEnum.name,
                    "alertsEnabled" to profile.alertsEnabled,
                    "platform" to "android",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
            Result.success(token)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to sync FCM token/topics: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun syncTokenOnly(
        context: Context,
        uid: String,
        token: String
    ) {
        try {
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            db.collection("notificationTokens").document(uid).set(
                mapOf(
                    "uid" to uid,
                    "token" to token,
                    "platform" to "android",
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            ).await()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to persist refreshed FCM token: ${e.message}")
        }
    }

    fun clearSubscriptionsOnSignOut(context: Context) {
        runCatching {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val previousTopics = prefs.getStringSet(KEY_TOPICS, emptySet()).orEmpty().toSet()
            prefs.edit().remove(KEY_TOPICS).apply()
            val messaging = FirebaseMessaging.getInstance()
            previousTopics.forEach { topic ->
                runCatching {
                    messaging.unsubscribeFromTopic(topic)
                }
            }
        }
    }
}
