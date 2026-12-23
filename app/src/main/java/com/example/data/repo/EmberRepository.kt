package com.example.data.repo

import android.content.Context
import com.example.R
import com.example.data.engine.HonestyEngine
import com.example.data.local.LocalPrefsStore
import com.example.data.model.BuddyLink
import com.example.data.model.LeaderboardEntry
import com.example.data.model.MealLog
import com.example.data.model.UrgeSession
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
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
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import kotlin.random.Random

class EmberRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val localPrefs: LocalPrefsStore? = null
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth,
        LocalPrefsStore(context.applicationContext)
    )

    private fun isLocalUser(userId: String): Boolean = userId.startsWith("local_")

    private fun localUsername(userId: String): String = userId.removePrefix("local_")

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeProfile(userId: String): Flow<UserProfile?> {
        if (isLocalUser(userId)) {
            val prefs = localPrefs ?: return flowOf(null)
            return prefs.observeLocalProfile(localUsername(userId))
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val path = "users/$uid"
            emitAll(
                db.collection("users").document(uid)
                    .snapshots()
                    .map { snapshot ->
                        if (!snapshot.exists()) null
                        else snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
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
    }

    fun observeUrges(userId: String): Flow<List<UrgeSession>> {
        if (isLocalUser(userId)) {
            val prefs = localPrefs ?: return flowOf(emptyList())
            return prefs.observeLocalUrges(localUsername(userId))
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val path = "users/$uid/urges"
            emitAll(
                db.collection("users").document(uid).collection("urges")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            UrgeSession::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.startedAtMs }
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
    }

    fun observeMeals(userId: String): Flow<List<MealLog>> {
        if (isLocalUser(userId)) {
            val prefs = localPrefs ?: return flowOf(emptyList())
            return prefs.observeLocalMeals(localUsername(userId))
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val path = "users/$uid/meals"
            emitAll(
                db.collection("users").document(uid).collection("meals")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            MealLog::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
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
    }

    fun observeLeaderboard(userId: String): Flow<List<LeaderboardEntry>> {
        if (isLocalUser(userId)) {
            val prefs = localPrefs ?: return flowOf(emptyList())
            return prefs.observeLocalProfile(localUsername(userId)).map { profile ->
                if (profile == null) emptyList()
                else listOf(
                    LeaderboardEntry(
                        id = profile.userId,
                        userId = profile.userId,
                        nickname = profile.nickname,
                        rankTier = profile.currentRank().displayName,
                        weeklyXp = profile.weeklyXp,
                        streakDays = profile.streakDays,
                        leagueGroup = "${HonestyEngine.currentIsoWeekId()}-${profile.currentRank().displayName}",
                        visibleOnBoard = true
                    )
                )
            }
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val path = "leaderboard"
            emitAll(
                db.collection("leaderboard")
                    .whereEqualTo("visibleOnBoard", true)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            LeaderboardEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        ).sortedByDescending { it.weeklyXp }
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
    }

    fun observeBuddyLinks(userId: String): Flow<List<BuddyLink>> {
        if (isLocalUser(userId)) {
            return flowOf(emptyList())
        }
        return flow {
            val uid = requireUserId()
            check(uid == userId) { "User mismatch" }
            val path = "buddies"
            emitAll(
                db.collection("buddies")
                    .whereArrayContains("memberUids", uid)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            BuddyLink::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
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
    }

    suspend fun saveUserProfile(profile: UserProfile, isCreate: Boolean): Result<Unit> {
        if (isLocalUser(profile.userId)) {
            val prefs = localPrefs ?: return Result.failure(IllegalStateException("Local storage unavailable"))
            prefs.saveLocalProfile(localUsername(profile.userId), profile)
            return Result.success(Unit)
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val clean = profile.copy(
                userId = uid,
                nickname = profile.nickname.trim().take(24).ifBlank { "LasticFriend" },
                adultConfirmed = true
            )
            db.collection("users").document(uid).set(clean.toFirestoreMap(isCreate = isCreate)).await()
            syncLeaderboardEntry(clean)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboardEntry(profile: UserProfile): Result<Unit> {
        if (isLocalUser(profile.userId)) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "leaderboard/$uid"
        return try {
            val docRef = db.collection("leaderboard").document(uid)
            val existing = docRef.get().await()
            val rankTier = profile.currentRank().displayName
            val weekId = HonestyEngine.currentIsoWeekId()
            val leagueGroup = "$weekId-$rankTier"
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "nickname" to profile.nickname.trim().take(24).ifBlank { "LasticFriend" },
                    "rankTier" to rankTier,
                    "weeklyXp" to profile.weeklyXp.coerceAtLeast(0L),
                    "streakDays" to profile.streakDays.coerceAtLeast(0L),
                    "leagueGroup" to leagueGroup,
                    "visibleOnBoard" to profile.leaderboardOptIn,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "nickname" to profile.nickname.trim().take(24).ifBlank { "LasticFriend" },
                        "rankTier" to rankTier,
                        "weeklyXp" to profile.weeklyXp.coerceAtLeast(0L),
                        "streakDays" to profile.streakDays.coerceAtLeast(0L),
                        "leagueGroup" to leagueGroup,
                        "visibleOnBoard" to profile.leaderboardOptIn,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logUrgeSession(session: UrgeSession): Result<String> {
        if (isLocalUser(session.userId)) {
            val prefs = localPrefs ?: return Result.failure(IllegalStateException("Local storage unavailable"))
            val id = prefs.logLocalUrge(localUsername(session.userId), session)
            return Result.success(id)
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val colRef = db.collection("users").document(uid).collection("urges")
        val docRef = if (session.id.isNotBlank()) colRef.document(session.id) else colRef.document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "startedAtMs" to session.startedAtMs.coerceAtLeast(0L),
                "localDate" to session.localDate.ifBlank { LocalDate.now().toString() }.take(20),
                "hourOfDay" to session.hourOfDay.coerceIn(0L, 23L),
                "tileChosen" to session.tileChosen.take(20),
                "finishedActivity" to session.finishedActivity,
                "blockedPageOpened" to session.blockedPageOpened,
                "blockedSecondsAfterDecline" to session.blockedSecondsAfterDecline.coerceAtLeast(0L),
                "claim" to session.claim.take(20),
                "verdict" to session.verdict.take(20),
                "xpDelta" to session.xpDelta.coerceIn(-50L, 200L),
                "caloriesBurned" to session.caloriesBurned.coerceIn(0L, 5000L),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun appealCaughtLieSession(userId: String, sessionId: String): Result<Unit> {
        if (isLocalUser(userId)) {
            localPrefs?.appealLocalUrge(localUsername(userId), sessionId)
            return Result.success(Unit)
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        if (sessionId.isBlank()) return Result.success(Unit)
        val docRef = db.collection("users").document(uid).collection("urges").document(sessionId)
        return try {
            docRef.update(
                mapOf(
                    "verdict" to "appealed",
                    "xpDelta" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun logMeal(
        userId: String,
        label: String,
        calories: Long,
        localDate: String = LocalDate.now().toString()
    ): Result<Unit> {
        val cleanLabel = label.trim().take(60)
        val cleanDate = localDate.ifBlank { LocalDate.now().toString() }
        if (cleanLabel.isEmpty() || calories !in 1L..5000L) {
            return Result.failure(IllegalArgumentException("Enter a meal label and 1-5000 calories."))
        }
        if (isLocalUser(userId)) {
            val prefs = localPrefs ?: return Result.failure(IllegalStateException("Local storage unavailable"))
            prefs.logLocalMeal(
                localUsername(userId),
                MealLog(
                    userId = userId,
                    label = cleanLabel,
                    calories = calories,
                    localDate = cleanDate
                )
            )
            return Result.success(Unit)
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docRef = db.collection("users").document(uid).collection("meals").document()
        return try {
            val payload = mapOf(
                "userId" to uid,
                "label" to cleanLabel,
                "calories" to calories,
                "localDate" to cleanDate,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createBuddyInvite(userId: String, ownerNickname: String): Result<String> {
        if (isLocalUser(userId) || auth.currentUser == null) {
            return Result.failure(IllegalStateException("Link a Google account in Settings to invite an accountability buddy."))
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        var chosenCode = ""
        var chosenRef = db.collection("buddies").document("LST0000")
        return try {
            for (attempt in 0 until 5) {
                val candidate = "LST" + (1000..9999).random(Random(System.nanoTime() + attempt))
                val ref = db.collection("buddies").document(candidate)
                val existing = ref.get().await()
                if (!existing.exists()) {
                    chosenCode = candidate
                    chosenRef = ref
                    break
                }
            }
            if (chosenCode.isEmpty()) {
                chosenCode = "LST" + (10000..99999).random(Random(System.nanoTime()))
                chosenRef = db.collection("buddies").document(chosenCode)
            }
            val code = chosenCode
            val docRef = chosenRef
            val payload = mapOf(
                "ownerUid" to uid,
                "ownerNickname" to ownerNickname.trim().take(24).ifBlank { "LasticFriend" },
                "buddyUid" to "",
                "buddyNickname" to "",
                "inviteCode" to code,
                "status" to "pending",
                "notifySlip" to true,
                "notifyLag" to true,
                "notifyMilestones" to true,
                "notifyWeekly" to false,
                "lastEventType" to "none",
                "lastEventText" to "",
                "memberUids" to listOf(uid),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, chosenRef.path)
            Result.failure(e)
        }
    }

    suspend fun acceptBuddyInvite(userId: String, inviteCode: String, buddyNickname: String): Result<Unit> {
        if (isLocalUser(userId) || auth.currentUser == null) {
            return Result.failure(IllegalStateException("Link a Google account in Settings to accept a buddy invite."))
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanCode = inviteCode.trim().uppercase()
        if (cleanCode.length !in 4..20 || !cleanCode.matches(Regex("^[A-Za-z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Invalid invite code format."))
        }
        val docRef = db.collection("buddies").document(cleanCode)
        return try {
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("No buddy invite found for $cleanCode"))
            }
            val link = snap.toObject(BuddyLink::class.java)
                ?: return Result.failure(IllegalStateException("Malformed buddy invite"))
            if (link.ownerUid == uid) {
                return Result.failure(IllegalArgumentException("You cannot accept your own invite code."))
            }
            if (link.status != "pending") {
                return Result.failure(IllegalStateException("This invite code is already claimed."))
            }
            docRef.update(
                mapOf(
                    "buddyUid" to uid,
                    "buddyNickname" to buddyNickname.trim().take(24).ifBlank { "Buddy" },
                    "status" to "active",
                    "memberUids" to listOf(link.ownerUid, uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateBuddyToggles(
        linkId: String,
        notifySlip: Boolean,
        notifyLag: Boolean,
        notifyMilestones: Boolean,
        notifyWeekly: Boolean
    ): Result<Unit> {
        if (auth.currentUser == null) return Result.success(Unit)
        val docRef = db.collection("buddies").document(linkId)
        return try {
            docRef.update(
                mapOf(
                    "notifySlip" to notifySlip,
                    "notifyLag" to notifyLag,
                    "notifyMilestones" to notifyMilestones,
                    "notifyWeekly" to notifyWeekly,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun postBuddyEventIfEnabled(
        ownerUid: String,
        eventType: String,
        eventText: String
    ): Result<Unit> {
        if (isLocalUser(ownerUid)) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        if (uid != ownerUid) return Result.success(Unit)
        return try {
            val links = db.collection("buddies")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
                .toObjects(BuddyLink::class.java)
            for (link in links) {
                if (link.ownerUid != uid || link.status != "active") continue
                val allowed = when (eventType) {
                    "slip" -> link.notifySlip
                    "lag_on" -> link.notifyLag
                    "milestone" -> link.notifyMilestones
                    "weekly_summary" -> link.notifyWeekly
                    else -> false
                }
                if (allowed && link.id.isNotBlank()) {
                    db.collection("buddies").document(link.id).update(
                        mapOf(
                            "lastEventType" to eventType,
                            "lastEventText" to eventText.take(140),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "buddies")
            Result.failure(e)
        }
    }

    suspend fun disconnectBuddy(linkId: String): Result<Unit> {
        if (auth.currentUser == null) return Result.success(Unit)
        val docRef = db.collection("buddies").document(linkId)
        return try {
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun migrateLocalAccountToFirestore(
        localUsername: String,
        googleEmail: String
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Google Sign-In required"))
        val prefs = localPrefs ?: return Result.success(false)
        val snapshot = prefs.getLocalSnapshotForMigration(localUsername)
        val localProfile = snapshot.profile ?: run {
            prefs.markLocalAccountLinkedToGoogle(localUsername, uid, googleEmail)
            return Result.success(false)
        }

        return try {
            val userDoc = db.collection("users").document(uid).get().await()
            if (!userDoc.exists()) {
                val migrated = localProfile.copy(
                    id = uid,
                    userId = uid,
                    onboardingCompleted = true
                )
                saveUserProfile(migrated, isCreate = true).getOrThrow()
            } else {
                val existing = userDoc.toObject(UserProfile::class.java)
                if (existing != null) {
                    val merged = existing.copy(
                        streakDays = maxOf(existing.streakDays, localProfile.streakDays),
                        bestStreakDays = maxOf(existing.bestStreakDays, localProfile.bestStreakDays),
                        xp = maxOf(existing.xp, localProfile.xp),
                        level = maxOf(existing.level, localProfile.level),
                        weeklyXp = maxOf(existing.weeklyXp, localProfile.weeklyXp),
                        urgesBeaten = maxOf(existing.urgesBeaten, localProfile.urgesBeaten),
                        honestCheckInCount = maxOf(existing.honestCheckInCount, localProfile.honestCheckInCount),
                        workoutsCompleted = maxOf(existing.workoutsCompleted, localProfile.workoutsCompleted),
                        timeWonMinutes = maxOf(existing.timeWonMinutes, localProfile.timeWonMinutes),
                        proActive = existing.proActive || localProfile.proActive,
                        onboardingCompleted = true
                    )
                    saveUserProfile(merged, isCreate = false).getOrThrow()
                }
            }

            snapshot.urges.forEach { urge ->
                logUrgeSession(urge.copy(userId = uid))
            }
            snapshot.meals.forEach { meal ->
                if (meal.label.isNotBlank() && meal.calories in 1L..5000L) {
                    logMeal(
                        userId = uid,
                        label = meal.label,
                        calories = meal.calories,
                        localDate = meal.localDate.ifBlank { LocalDate.now().toString() }
                    )
                }
            }

            prefs.markLocalAccountLinkedToGoogle(localUsername, uid, googleEmail)
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(userId: String): Result<Unit> {
        if (isLocalUser(userId)) {
            localPrefs?.deleteLocalAccount(localUsername(userId))
            return Result.success(Unit)
        }
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val urges = db.collection("users").document(uid).collection("urges").get().await()
            for (doc in urges.documents) doc.reference.delete().await()

            val meals = db.collection("users").document(uid).collection("meals").get().await()
            for (doc in meals.documents) doc.reference.delete().await()

            db.collection("leaderboard").document(uid).delete().await()

            val buddies = db.collection("buddies").whereArrayContains("memberUids", uid).get().await()
            for (doc in buddies.documents) doc.reference.delete().await()

            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }
}
