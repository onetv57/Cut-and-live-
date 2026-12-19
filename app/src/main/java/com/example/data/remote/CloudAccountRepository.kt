package com.example.data.remote

import com.example.model.VideoProject
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CloudAccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCloudProjects(userId: String): Flow<List<CloudProjectMeta>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/cloudProjects"
        emitAll(
            db.collection("users").document(uid).collection("cloudProjects")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CloudProjectMeta::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(user: FirebaseUser, projectCount: Long): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("User not signed in"))
        val path = "users/$uid"
        return try {
            require(uid == user.uid) { "UID mismatch" }
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "مبدع Cut And Live")
                .trim()
                .take(80)
                .ifEmpty { "مبدع Cut And Live" }
            val safeEmail = user.email.orEmpty().trim().take(160)
            val safePhoto = user.photoUrl?.toString()?.trim()?.take(500)?.takeIf { it.isNotEmpty() }

            if (!existing.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("email", safeEmail)
                    if (safePhoto != null) put("photoUrl", safePhoto)
                    put("accountTier", "CREATOR")
                    put("projectCount", projectCount.coerceIn(0L, 10000L))
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "projectCount" to projectCount.coerceIn(0L, 10000L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safePhoto != null) {
                    updates["photoUrl"] = safePhoto
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncProjectToCloud(project: VideoProject): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/cloudProjects"
        return try {
            val uid = requireUserId()
            val docId = "proj_${project.id.coerceAtLeast(1L)}"
            val docRef = db.collection("users").document(uid).collection("cloudProjects").document(docId)
            docPath = docRef.path

            val safeTitle = project.title.trim().take(120).ifEmpty { "مشروع Cut And Live" }
            val safeScene = project.linkedPrismScene.trim().take(120).ifEmpty { "PRISM Main Live" }
            val safeRatio = project.aspectRatio.id.let {
                if (it in setOf("16:9", "9:16", "1:1", "4:5")) it else "16:9"
            }
            val safeFilter = project.filterPreset.id.trim().take(40).ifEmpty { "original" }
            val safeClips = project.clips.size.toLong().coerceIn(0L, 500L)
            val safeDuration = project.totalDurationMs.coerceIn(0L, 86400000L)

            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "localProjectId" to project.id.coerceAtLeast(0L),
                    "title" to safeTitle,
                    "aspectRatioId" to safeRatio,
                    "filterPresetId" to safeFilter,
                    "clipCount" to safeClips,
                    "totalDurationMs" to safeDuration,
                    "linkedPrismScene" to safeScene,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "localProjectId" to project.id.coerceAtLeast(0L),
                        "title" to safeTitle,
                        "aspectRatioId" to safeRatio,
                        "filterPresetId" to safeFilter,
                        "clipCount" to safeClips,
                        "totalDurationMs" to safeDuration,
                        "linkedPrismScene" to safeScene,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}
