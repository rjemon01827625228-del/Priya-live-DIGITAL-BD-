package com.example.ui.storage

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Pure data representation of a Party Room seat synced across devices.
 */
data class AtomicPartySeat(
  val seatNumber: Int,
  val isOccupied: Boolean = false,
  val isLocked: Boolean = false,
  val userId: String? = null,
  val userName: String? = null,
  val userAvatarUri: String? = null,
  val userFrameId: String? = null,
  val userFrameUrl: String? = null,
  val userLevel: Int = 1,
  val userGender: String = "Male",
  val userCountry: String = "Bangladesh",
  val userCountryFlag: String = "🇧🇩",
  val isMuted: Boolean = false,
  val isMutedByHost: Boolean = false,
  val isSpeaking: Boolean = false,
  val sessionId: String? = null,
  val updatedAtMs: Long = 0L
)

data class SeatOccupantProfile(
  val userId: String,
  val username: String,
  val avatarUri: String? = null,
  val frameId: String? = null,
  val frameUrl: String? = null,
  val level: Int = 1,
  val gender: String = "Male",
  val country: String = "Bangladesh",
  val countryFlag: String = "🇧🇩"
)

sealed class SeatActionResult {
  data class Joined(val seatNumber: Int, val sessionId: String) : SeatActionResult()
  data class Left(val seatNumber: Int) : SeatActionResult()
  data class AlreadySeated(val currentSeatNumber: Int) : SeatActionResult()
  data class SeatOccupiedByOther(val seatNumber: Int, val ownerUserId: String) : SeatActionResult()
  data class SeatLocked(val seatNumber: Int) : SeatActionResult()
  object RoomLocked : SeatActionResult()
  object Unauthorized : SeatActionResult()
  data class Failed(val reason: String) : SeatActionResult()
}

/**
 * Pure, deterministic atomic state machine enforcing Party Room business rules:
 * 1. One User ID can occupy AT MOST ONE seat per room.
 * 2. Attempting to join a second seat while already seated is strictly rejected (AlreadySeated)
 *    until the user explicitly leaves their current seat first.
 * 3. Concurrent joins by two users or two devices with the same UID are serialized cleanly.
 * 4. Locked seats and locked rooms block unauthorized entries.
 * 5. Host Mute (`isMutedByHost`) cannot be overridden by participant self-unmute.
 */
class PartySeatEngine(
  val roomId: String,
  val hostUid: String,
  seatCount: Int = 8,
  isRoomLocked: Boolean = false
) {
  var seatCount: Int = UserRoomStorage.normalizeSeatCount(seatCount)
    private set

  var isRoomLocked: Boolean = isRoomLocked
    private set

  private val seats = mutableMapOf<Int, AtomicPartySeat>()
  private val seatOwners = mutableMapOf<String, Pair<Int, String>>() // userId -> (seatNumber, sessionId)

  init {
    for (n in 1..MAX_PARTY_SEATS) {
      seats[n] = AtomicPartySeat(seatNumber = n)
    }
  }

  companion object {
    const val MAX_PARTY_SEATS = 32
  }

  @Synchronized
  fun snapshotSeats(): Map<Int, AtomicPartySeat> = seats.toMap()

  @Synchronized
  fun seatForUser(userId: String): Int? = seatOwners[userId]?.first

  @Synchronized
  fun updateRoomConfig(newSeatCount: Int, newLocked: Boolean) {
    val validCount = UserRoomStorage.normalizeSeatCount(newSeatCount)
    seatCount = validCount
    isRoomLocked = newLocked
    for (n in (validCount + 1)..MAX_PARTY_SEATS) {
      val existing = seats[n]
      if (existing != null && existing.isOccupied) {
        existing.userId?.let { seatOwners.remove(it) }
        seats[n] = AtomicPartySeat(seatNumber = n, isLocked = existing.isLocked)
      }
    }
  }

  @Synchronized
  fun applyRemoteSnapshot(
    remoteSeats: Map<Int, AtomicPartySeat>,
    preferredSeatForUser: Map<String, Int> = emptyMap()
  ) {
    seats.clear()
    seatOwners.clear()
    for (n in 1..MAX_PARTY_SEATS) {
      val incoming = remoteSeats[n] ?: AtomicPartySeat(seatNumber = n)
      if (incoming.isOccupied && !incoming.userId.isNullOrBlank()) {
        val uid = incoming.userId
        val existingOwner = seatOwners[uid]
        if (existingOwner == null) {
          seatOwners[uid] = n to (incoming.sessionId ?: "")
          seats[n] = incoming
        } else {
          val existingSeat = seats[existingOwner.first]
          val preferredSeat = preferredSeatForUser[uid]
          val incomingWins = when {
            preferredSeat != null && n == preferredSeat -> true
            preferredSeat != null && existingOwner.first == preferredSeat -> false
            incoming.updatedAtMs > (existingSeat?.updatedAtMs ?: 0L) -> true
            incoming.updatedAtMs < (existingSeat?.updatedAtMs ?: 0L) -> false
            else -> n < existingOwner.first
          }
          if (incomingWins) {
            seats[existingOwner.first] = AtomicPartySeat(
              seatNumber = existingOwner.first,
              isLocked = existingSeat?.isLocked ?: false
            )
            seatOwners[uid] = n to (incoming.sessionId ?: "")
            seats[n] = incoming
          } else {
            seats[n] = AtomicPartySeat(seatNumber = n, isLocked = incoming.isLocked)
          }
        }
      } else {
        seats[n] = AtomicPartySeat(seatNumber = n, isLocked = incoming.isLocked)
      }
    }
  }

  @Synchronized
  fun joinSeat(
    seatNumber: Int,
    profile: SeatOccupantProfile,
    sessionId: String,
    isOwner: Boolean = (profile.userId == hostUid)
  ): SeatActionResult {
    if (seatNumber !in 1..seatCount) {
      return SeatActionResult.Failed("Invalid seat number $seatNumber")
    }
    if (isRoomLocked && !isOwner) {
      return SeatActionResult.RoomLocked
    }

    val existingOwnerEntry = seatOwners[profile.userId]
    val scanSeatForUser = seats.values.firstOrNull { it.isOccupied && it.userId == profile.userId }?.seatNumber
    val currentSeatForUser = existingOwnerEntry?.first ?: scanSeatForUser
    if (currentSeatForUser != null) {
      return SeatActionResult.AlreadySeated(currentSeatForUser)
    }

    val target = seats[seatNumber] ?: AtomicPartySeat(seatNumber = seatNumber)
    if (target.isLocked) {
      return SeatActionResult.SeatLocked(seatNumber)
    }
    if (target.isOccupied && !target.userId.isNullOrBlank() && target.userId != profile.userId) {
      return SeatActionResult.SeatOccupiedByOther(seatNumber, target.userId)
    }

    val claimed = AtomicPartySeat(
      seatNumber = seatNumber,
      isOccupied = true,
      isLocked = false,
      userId = profile.userId,
      userName = profile.username.ifBlank { "User" },
      userAvatarUri = profile.avatarUri,
      userFrameId = profile.frameId,
      userFrameUrl = profile.frameUrl,
      userLevel = profile.level.coerceIn(1, 50),
      userGender = profile.gender.ifBlank { "Male" },
      userCountry = profile.country.ifBlank { "Bangladesh" },
      userCountryFlag = profile.countryFlag.ifBlank { "🇧🇩" },
      isMuted = false,
      isMutedByHost = false,
      isSpeaking = false,
      sessionId = sessionId
    )
    seats[seatNumber] = claimed
    seatOwners[profile.userId] = seatNumber to sessionId
    return SeatActionResult.Joined(seatNumber, sessionId)
  }

  @Synchronized
  fun leaveSeat(
    seatNumber: Int,
    actorUserId: String,
    isOwnerOrAdmin: Boolean = (actorUserId == hostUid)
  ): SeatActionResult {
    if (seatNumber !in 1..MAX_PARTY_SEATS) {
      return SeatActionResult.Failed("Invalid seat number $seatNumber")
    }
    val current = seats[seatNumber] ?: return SeatActionResult.Left(seatNumber)
    if (!current.isOccupied) {
      return SeatActionResult.Left(seatNumber)
    }
    if (current.userId != actorUserId && !isOwnerOrAdmin) {
      return SeatActionResult.Unauthorized
    }
    current.userId?.let { uid ->
      if (seatOwners[uid]?.first == seatNumber) {
        seatOwners.remove(uid)
      }
    }
    seats[seatNumber] = AtomicPartySeat(seatNumber = seatNumber, isLocked = current.isLocked)
    return SeatActionResult.Left(seatNumber)
  }

  @Synchronized
  fun leaveThenJoinSeat(
    fromSeatNumber: Int,
    toSeatNumber: Int,
    profile: SeatOccupantProfile,
    sessionId: String,
    isOwner: Boolean = (profile.userId == hostUid)
  ): SeatActionResult {
    val target = seats[toSeatNumber] ?: return SeatActionResult.Failed("Invalid target seat")
    if (target.isLocked) return SeatActionResult.SeatLocked(toSeatNumber)
    if (target.isOccupied && target.userId != profile.userId) {
      return SeatActionResult.SeatOccupiedByOther(toSeatNumber, target.userId ?: "")
    }
    if (isRoomLocked && !isOwner) return SeatActionResult.RoomLocked

    val left = leaveSeat(fromSeatNumber, profile.userId, isOwner)
    if (left !is SeatActionResult.Left) return left
    return joinSeat(toSeatNumber, profile, sessionId, isOwner)
  }

  @Synchronized
  fun setSeatLocked(seatNumber: Int, locked: Boolean, isOwner: Boolean): SeatActionResult {
    if (!isOwner) return SeatActionResult.Unauthorized
    if (seatNumber !in 1..seatCount) return SeatActionResult.Failed("Invalid seat $seatNumber")
    val cur = seats[seatNumber] ?: AtomicPartySeat(seatNumber = seatNumber)
    if (locked && cur.isOccupied) {
      cur.userId?.let { seatOwners.remove(it) }
    }
    seats[seatNumber] = AtomicPartySeat(
      seatNumber = seatNumber,
      isOccupied = if (locked) false else cur.isOccupied,
      isLocked = locked,
      userId = if (locked) null else cur.userId,
      userName = if (locked) null else cur.userName,
      userAvatarUri = if (locked) null else cur.userAvatarUri,
      userFrameId = if (locked) null else cur.userFrameId,
      userFrameUrl = if (locked) null else cur.userFrameUrl,
      userLevel = if (locked) 1 else cur.userLevel,
      userGender = if (locked) "Male" else cur.userGender,
      userCountry = if (locked) "Bangladesh" else cur.userCountry,
      userCountryFlag = if (locked) "🇧🇩" else cur.userCountryFlag,
      isMuted = if (locked) false else cur.isMuted,
      isMutedByHost = if (locked) false else cur.isMutedByHost,
      isSpeaking = false,
      sessionId = if (locked) null else cur.sessionId
    )
    return if (locked) SeatActionResult.SeatLocked(seatNumber) else SeatActionResult.Left(seatNumber)
  }

  @Synchronized
  fun setRoomLocked(locked: Boolean, isOwner: Boolean): Boolean {
    if (!isOwner) return false
    isRoomLocked = locked
    return true
  }

  @Synchronized
  fun toggleSelfMute(seatNumber: Int, userId: String, requestedMute: Boolean): Result<Boolean> {
    val cur = seats[seatNumber] ?: return Result.failure(IllegalStateException("Seat not found"))
    if (!cur.isOccupied || cur.userId != userId) {
      return Result.failure(IllegalStateException("User not seated here"))
    }
    if (!requestedMute && cur.isMutedByHost) {
      return Result.failure(IllegalStateException("Muted by room host"))
    }
    seats[seatNumber] = cur.copy(isMuted = requestedMute, isSpeaking = false)
    return Result.success(requestedMute)
  }

  @Synchronized
  fun setHostMute(seatNumber: Int, muted: Boolean, isOwner: Boolean): Boolean {
    if (!isOwner) return false
    val cur = seats[seatNumber] ?: return false
    if (!cur.isOccupied) return false
    seats[seatNumber] = cur.copy(
      isMuted = muted,
      isMutedByHost = muted,
      isSpeaking = false
    )
    return true
  }

  @Synchronized
  fun releaseAllForUser(userId: String, matchingSessionId: String? = null): List<Int> {
    val released = mutableListOf<Int>()
    for (n in 1..MAX_PARTY_SEATS) {
      val s = seats[n] ?: continue
      if (s.isOccupied && s.userId == userId) {
        if (matchingSessionId == null || s.sessionId.isNullOrBlank() || s.sessionId == matchingSessionId) {
          seats[n] = AtomicPartySeat(seatNumber = n, isLocked = s.isLocked)
          released.add(n)
        }
      }
    }
    val owner = seatOwners[userId]
    if (owner != null && (matchingSessionId == null || owner.second.isBlank() || owner.second == matchingSessionId)) {
      seatOwners.remove(userId)
    }
    return released
  }

  @Synchronized
  fun updateOccupantCosmetics(
    userId: String,
    username: String?,
    avatarUri: String?,
    frameId: String?,
    frameUrl: String?
  ): Int? {
    if (userId.isBlank()) return null
    val seatNum = seatOwners[userId]?.first
      ?: seats.values.firstOrNull { it.isOccupied && it.userId == userId }?.seatNumber
      ?: return null
    val cur = seats[seatNum] ?: return null
    if (!cur.isOccupied || cur.userId != userId) return null

    val resolvedName = username?.takeIf { it.isNotBlank() } ?: cur.userName
    if (
      cur.userName == resolvedName &&
      cur.userAvatarUri == avatarUri &&
      cur.userFrameId == frameId &&
      cur.userFrameUrl == frameUrl
    ) {
      return null
    }
    seats[seatNum] = cur.copy(
      userName = resolvedName,
      userAvatarUri = avatarUri,
      userFrameId = frameId,
      userFrameUrl = frameUrl
    )
    return seatNum
  }
}

/**
 * Firestore-backed Atomic Transaction Coordinator for Party Room seats, seat_owners,
 * room lock, seat lock, host mute, and exit/close cleanup.
 */
object PartySeatFirestoreSync {
  private const val TAG = "PartySeatFirestoreSync"

  @Volatile
  private var appContext: android.content.Context? = null

  fun init(context: android.content.Context) {
    appContext = context.applicationContext
  }

  private fun getDb(): FirebaseFirestore? {
    return com.example.admin.repository.AdminFirestoreHelper.resolveFirestore(appContext)
  }

  fun newSessionId(userId: String): String = "${userId}_${UUID.randomUUID().toString().take(8)}"

  suspend fun atomicJoinSeat(
    roomId: String,
    seatNumber: Int,
    profile: SeatOccupantProfile,
    sessionId: String,
    isOwner: Boolean
  ): SeatActionResult {
    val ctx = appContext
    if (ctx != null &&
      com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(ctx) != null &&
      com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(ctx)
    ) {
      val rtdbRes: SeatActionResult? = suspendCancellableCoroutine { cont ->
        com.example.firebase.FirebaseServiceBridge.atomicJoinPartySeatInRtdb(
          context = ctx,
          roomId = roomId,
          seatNumber = seatNumber,
          userId = profile.userId,
          userName = profile.username.ifBlank { "User" },
          userAvatarUri = profile.avatarUri,
          userLevel = profile.level.coerceIn(1, 50),
          frameStyle = profile.frameId,
          frameUrl = profile.frameUrl,
          bubbleStyle = null,
          sessionId = sessionId,
          isHostBypassLock = isOwner
        ) { success, errMsg ->
          if (!cont.isActive) return@atomicJoinPartySeatInRtdb
          if (success) {
            cont.resume(SeatActionResult.Joined(seatNumber, sessionId))
          } else if (errMsg == "RTDB_UNAVAILABLE") {
            cont.resume(null)
          } else {
            val lower = errMsg.orEmpty().lowercase()
            val mapped = when {
              lower.contains("lock") -> SeatActionResult.SeatLocked(seatNumber)
              else -> SeatActionResult.Failed(errMsg ?: "Seat transaction failed")
            }
            cont.resume(mapped)
          }
        }
      }
      if (rtdbRes != null) return rtdbRes
    }

    return try {
      val db = getDb() ?: return SeatActionResult.Failed("Firestore unavailable")
      val roomRef = db.collection("party_rooms").document(roomId)
      val seatRef = roomRef.collection("seats").document(seatNumber.toString())
      val ownerRef = roomRef.collection("seat_owners").document(profile.userId)

      suspendCancellableCoroutine { cont ->
        db.runTransaction { tx ->
          val roomSnap = tx.get(roomRef)
          val roomLocked = roomSnap.getBoolean("isLocked") ?: false
          val roomSeatCount = UserRoomStorage.normalizeSeatCount(roomSnap.getLong("seatCount")?.toInt() ?: 8)
          if (seatNumber !in 1..roomSeatCount) {
            return@runTransaction SeatActionResult.Failed("Invalid seat $seatNumber")
          }
          if (roomLocked && !isOwner) {
            return@runTransaction SeatActionResult.RoomLocked
          }

          val ownerSnap = tx.get(ownerRef)
          val existingSeatNum = if (ownerSnap.exists()) ownerSnap.getLong("seatNumber")?.toInt() else null
          if (existingSeatNum != null) {
            return@runTransaction SeatActionResult.AlreadySeated(existingSeatNum)
          }

          val seatSnap = tx.get(seatRef)
          val isSeatLocked = seatSnap.getBoolean("isLocked") ?: false
          val isSeatOccupied = seatSnap.getBoolean("isOccupied") ?: false
          val existingOccupant = seatSnap.getString("userId")
          if (isSeatLocked) {
            return@runTransaction SeatActionResult.SeatLocked(seatNumber)
          }
          if (isSeatOccupied && !existingOccupant.isNullOrBlank() && existingOccupant != profile.userId) {
            return@runTransaction SeatActionResult.SeatOccupiedByOther(seatNumber, existingOccupant)
          }

          val now = Timestamp.now()
          val seatPayload = hashMapOf<String, Any?>(
            "seatNumber" to seatNumber,
            "isOccupied" to true,
            "isLocked" to false,
            "userId" to profile.userId,
            "userName" to profile.username.ifBlank { "User" },
            "userAvatarUri" to profile.avatarUri,
            "userFrameId" to profile.frameId,
            "userFrameUrl" to profile.frameUrl,
            "userLevel" to profile.level.coerceIn(1, 50),
            "userGender" to profile.gender.ifBlank { "Male" },
            "userCountry" to profile.country.ifBlank { "Bangladesh" },
            "userCountryFlag" to profile.countryFlag.ifBlank { "🇧🇩" },
            "isMuted" to false,
            "isMutedByHost" to false,
            "isSpeaking" to false,
            "sessionId" to sessionId,
            "updatedAt" to now
          )
          val ownerPayload = hashMapOf<String, Any?>(
            "userId" to profile.userId,
            "seatNumber" to seatNumber,
            "sessionId" to sessionId,
            "updatedAt" to now
          )
          tx.set(seatRef, seatPayload)
          tx.set(ownerRef, ownerPayload)
          SeatActionResult.Joined(seatNumber, sessionId)
        }.addOnSuccessListener { res ->
          if (cont.isActive) cont.resume(res)
        }.addOnFailureListener { e ->
          Log.w(TAG, "atomicJoinSeat transaction failed: ${e.message}")
          if (cont.isActive) cont.resume(SeatActionResult.Failed(e.message ?: "Transaction failed"))
        }
      }
    } catch (e: Exception) {
      SeatActionResult.Failed(e.message ?: "Unavailable")
    }
  }

  suspend fun atomicLeaveSeat(
    roomId: String,
    seatNumber: Int,
    actorUserId: String,
    isOwnerOrAdmin: Boolean
  ): SeatActionResult {
    val ctx = appContext
    if (ctx != null &&
      com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(ctx) != null &&
      com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(ctx)
    ) {
      val ok: Boolean = suspendCancellableCoroutine { cont ->
        com.example.firebase.FirebaseServiceBridge.atomicLeavePartySeatInRtdb(
          context = ctx,
          roomId = roomId,
          seatNumber = seatNumber,
          userId = actorUserId,
          isHostKick = isOwnerOrAdmin
        ) { success ->
          if (cont.isActive) cont.resume(success)
        }
      }
      if (ok) return SeatActionResult.Left(seatNumber)
    }

    return try {
      val db = getDb() ?: return SeatActionResult.Failed("Firestore unavailable")
      val roomRef = db.collection("party_rooms").document(roomId)
      val seatRef = roomRef.collection("seats").document(seatNumber.toString())

      suspendCancellableCoroutine { cont ->
        db.runTransaction { tx ->
          val seatSnap = tx.get(seatRef)
          val isOcc = seatSnap.getBoolean("isOccupied") ?: false
          val occupantId = seatSnap.getString("userId")
          val seatLocked = seatSnap.getBoolean("isLocked") ?: false
          if (!isOcc) {
            return@runTransaction SeatActionResult.Left(seatNumber)
          }
          if (occupantId != actorUserId && !isOwnerOrAdmin) {
            return@runTransaction SeatActionResult.Unauthorized
          }

          if (!occupantId.isNullOrBlank()) {
            val ownerRef = roomRef.collection("seat_owners").document(occupantId)
            val ownerSnap = tx.get(ownerRef)
            if (ownerSnap.exists() && ownerSnap.getLong("seatNumber")?.toInt() == seatNumber) {
              tx.delete(ownerRef)
            }
          }

          val clearedPayload = hashMapOf<String, Any?>(
            "seatNumber" to seatNumber,
            "isOccupied" to false,
            "isLocked" to seatLocked,
            "userId" to null,
            "userName" to null,
            "userAvatarUri" to null,
            "userFrameId" to null,
            "userFrameUrl" to null,
            "userLevel" to 1,
            "userGender" to "Male",
            "userCountry" to "Bangladesh",
            "userCountryFlag" to "🇧🇩",
            "isMuted" to false,
            "isMutedByHost" to false,
            "isSpeaking" to false,
            "sessionId" to null,
            "updatedAt" to Timestamp.now()
          )
          tx.set(seatRef, clearedPayload)
          SeatActionResult.Left(seatNumber)
        }.addOnSuccessListener { res ->
          if (cont.isActive) cont.resume(res)
        }.addOnFailureListener { e ->
          Log.w(TAG, "atomicLeaveSeat failed: ${e.message}")
          if (cont.isActive) cont.resume(SeatActionResult.Failed(e.message ?: "Leave failed"))
        }
      }
    } catch (e: Exception) {
      SeatActionResult.Failed(e.message ?: "Unavailable")
    }
  }

  suspend fun atomicSwitchSeat(
    roomId: String,
    fromSeatNumber: Int,
    toSeatNumber: Int,
    profile: SeatOccupantProfile,
    sessionId: String,
    isOwner: Boolean,
    preserveMuted: Boolean = false
  ): SeatActionResult {
    val ctx = appContext
    if (ctx != null &&
      com.example.firebase.FirebaseServiceBridge.resolveRealtimeDatabase(ctx) != null &&
      com.example.firebase.FirebaseServiceBridge.hasSignedInFirebaseUser(ctx)
    ) {
      val rtdbRes: SeatActionResult? = suspendCancellableCoroutine { cont ->
        com.example.firebase.FirebaseServiceBridge.atomicSwitchPartySeatInRtdb(
          context = ctx,
          roomId = roomId,
          fromSeatNumber = fromSeatNumber,
          toSeatNumber = toSeatNumber,
          userId = profile.userId,
          userName = profile.username.ifBlank { "User" },
          userAvatarUri = profile.avatarUri,
          userLevel = profile.level.coerceIn(1, 50),
          frameStyle = profile.frameId,
          frameUrl = profile.frameUrl,
          bubbleStyle = null,
          sessionId = sessionId,
          isHostBypassLock = isOwner
        ) { success, errMsg ->
          if (!cont.isActive) return@atomicSwitchPartySeatInRtdb
          if (success) {
            cont.resume(SeatActionResult.Joined(toSeatNumber, sessionId))
          } else if (errMsg == "RTDB_UNAVAILABLE") {
            cont.resume(null)
          } else {
            cont.resume(SeatActionResult.Failed(errMsg ?: "Seat switch failed"))
          }
        }
      }
      if (rtdbRes != null) return rtdbRes
    }

    return try {
      val db = getDb() ?: return SeatActionResult.Failed("Firestore unavailable")
      val roomRef = db.collection("party_rooms").document(roomId)
      val fromSeatRef = roomRef.collection("seats").document(fromSeatNumber.toString())
      val toSeatRef = roomRef.collection("seats").document(toSeatNumber.toString())
      val ownerRef = roomRef.collection("seat_owners").document(profile.userId)

      suspendCancellableCoroutine { cont ->
        db.runTransaction { tx ->
          val roomSnap = tx.get(roomRef)
          val roomLocked = roomSnap.getBoolean("isLocked") ?: false
          val roomSeatCount = UserRoomStorage.normalizeSeatCount(roomSnap.getLong("seatCount")?.toInt() ?: 8)
          if (toSeatNumber !in 1..roomSeatCount) {
            return@runTransaction SeatActionResult.Failed("Invalid seat $toSeatNumber")
          }
          if (roomLocked && !isOwner) {
            return@runTransaction SeatActionResult.RoomLocked
          }

          val toSeatSnap = tx.get(toSeatRef)
          val isToLocked = toSeatSnap.getBoolean("isLocked") ?: false
          val isToOccupied = toSeatSnap.getBoolean("isOccupied") ?: false
          val existingToOccupant = toSeatSnap.getString("userId")
          if (isToLocked) {
            return@runTransaction SeatActionResult.SeatLocked(toSeatNumber)
          }
          if (isToOccupied && !existingToOccupant.isNullOrBlank() && existingToOccupant != profile.userId) {
            return@runTransaction SeatActionResult.SeatOccupiedByOther(toSeatNumber, existingToOccupant)
          }

          val fromSeatSnap = tx.get(fromSeatRef)
          val fromLocked = fromSeatSnap.getBoolean("isLocked") ?: false
          val now = Timestamp.now()

          if (fromSeatSnap.getBoolean("isOccupied") == true && fromSeatSnap.getString("userId") == profile.userId) {
            tx.set(
              fromSeatRef,
              hashMapOf<String, Any?>(
                "seatNumber" to fromSeatNumber,
                "isOccupied" to false,
                "isLocked" to fromLocked,
                "userId" to null,
                "userName" to null,
                "userAvatarUri" to null,
                "userFrameId" to null,
                "userFrameUrl" to null,
                "userLevel" to 1,
                "userGender" to "Male",
                "userCountry" to "Bangladesh",
                "userCountryFlag" to "🇧🇩",
                "isMuted" to false,
                "isMutedByHost" to false,
                "isSpeaking" to false,
                "sessionId" to null,
                "updatedAt" to now
              )
            )
          }

          val newSeatPayload = hashMapOf<String, Any?>(
            "seatNumber" to toSeatNumber,
            "isOccupied" to true,
            "isLocked" to false,
            "userId" to profile.userId,
            "userName" to profile.username.ifBlank { "User" },
            "userAvatarUri" to profile.avatarUri,
            "userFrameId" to profile.frameId,
            "userFrameUrl" to profile.frameUrl,
            "userLevel" to profile.level.coerceIn(1, 50),
            "userGender" to profile.gender.ifBlank { "Male" },
            "userCountry" to profile.country.ifBlank { "Bangladesh" },
            "userCountryFlag" to profile.countryFlag.ifBlank { "🇧🇩" },
            "isMuted" to preserveMuted,
            "isMutedByHost" to false,
            "isSpeaking" to false,
            "sessionId" to sessionId,
            "updatedAt" to now
          )
          val ownerPayload = hashMapOf<String, Any?>(
            "userId" to profile.userId,
            "seatNumber" to toSeatNumber,
            "sessionId" to sessionId,
            "updatedAt" to now
          )
          tx.set(toSeatRef, newSeatPayload)
          tx.set(ownerRef, ownerPayload)
          SeatActionResult.Joined(toSeatNumber, sessionId)
        }.addOnSuccessListener { res ->
          if (cont.isActive) cont.resume(res)
        }.addOnFailureListener { e ->
          Log.w(TAG, "atomicSwitchSeat transaction failed: ${e.message}")
          if (cont.isActive) cont.resume(SeatActionResult.Failed(e.message ?: "Switch failed"))
        }
      }
    } catch (e: Exception) {
      SeatActionResult.Failed(e.message ?: "Unavailable")
    }
  }

  fun setSeatLockedInFirestore(roomId: String, seatNumber: Int, locked: Boolean, previousOccupantUid: String?) {
    appContext?.let {
      com.example.firebase.FirebaseServiceBridge.setPartySeatLockedInRtdb(it, roomId, seatNumber, locked)
    }
    try {
      val db = getDb() ?: return
      val roomRef = db.collection("party_rooms").document(roomId)
      val seatRef = roomRef.collection("seats").document(seatNumber.toString())
      db.runTransaction { tx ->
        val snap = tx.get(seatRef)
        val curOccUid = snap.getString("userId") ?: previousOccupantUid
        if (locked) {
          if (!curOccUid.isNullOrBlank()) {
            val ownerRef = roomRef.collection("seat_owners").document(curOccUid)
            val ownerSnap = tx.get(ownerRef)
            if (ownerSnap.exists() && ownerSnap.getLong("seatNumber")?.toInt() == seatNumber) {
              tx.delete(ownerRef)
            }
          }
          tx.set(
            seatRef,
            hashMapOf<String, Any?>(
              "seatNumber" to seatNumber,
              "isOccupied" to false,
              "isLocked" to true,
              "userId" to null,
              "userName" to null,
              "userAvatarUri" to null,
              "userFrameId" to null,
              "userFrameUrl" to null,
              "isMuted" to false,
              "isMutedByHost" to false,
              "isSpeaking" to false,
              "sessionId" to null,
              "updatedAt" to Timestamp.now()
            )
          )
        } else {
          tx.set(
            seatRef,
            hashMapOf<String, Any?>(
              "seatNumber" to seatNumber,
              "isOccupied" to false,
              "isLocked" to false,
              "userId" to null,
              "userName" to null,
              "userAvatarUri" to null,
              "userFrameId" to null,
              "userFrameUrl" to null,
              "isMuted" to false,
              "isMutedByHost" to false,
              "isSpeaking" to false,
              "sessionId" to null,
              "updatedAt" to Timestamp.now()
            )
          )
        }
        null
      }
    } catch (e: Exception) {
      Log.w(TAG, "setSeatLockedInFirestore error: ${e.message}")
    }
  }

  fun syncSeatAudioState(roomId: String, seatNumber: Int, isMuted: Boolean, isSpeaking: Boolean) {
    appContext?.let { ctx ->
      com.example.firebase.FirebaseServiceBridge.syncPartySeatAudioToRtdb(
        context = ctx,
        roomId = roomId,
        seatNumber = seatNumber,
        userId = UserProfileStorage.getActiveUserId(ctx),
        isMuted = isMuted,
        isSpeaking = isSpeaking
      )
    }
    try {
      val db = getDb() ?: return
      db.collection("party_rooms").document(roomId)
        .collection("seats").document(seatNumber.toString())
        .update(
          mapOf(
            "isMuted" to isMuted,
            "isSpeaking" to isSpeaking,
            "updatedAt" to Timestamp.now()
          )
        )
    } catch (e: Exception) {
      Log.w(TAG, "syncSeatAudioState error: ${e.message}")
    }
  }

  fun syncSeatCosmetics(
    roomId: String,
    seatNumber: Int,
    userId: String,
    username: String?,
    avatarUri: String?,
    frameId: String?,
    frameUrl: String?
  ) {
    if (roomId.isBlank() || seatNumber !in 1..PartySeatEngine.MAX_PARTY_SEATS || userId.isBlank()) return
    appContext?.let { ctx ->
      com.example.firebase.FirebaseServiceBridge.syncPartySeatCosmeticsToRtdb(
        context = ctx,
        roomId = roomId,
        seatNumber = seatNumber,
        userId = userId,
        frameStyle = frameId,
        frameUrl = frameUrl,
        bubbleStyle = null
      )
    }
    try {
      val db = getDb() ?: return
      val updates = hashMapOf<String, Any?>(
        "userAvatarUri" to avatarUri,
        "userFrameId" to frameId,
        "userFrameUrl" to frameUrl,
        "updatedAt" to Timestamp.now()
      )
      if (!username.isNullOrBlank()) {
        updates["userName"] = username
      }
      db.collection("party_rooms").document(roomId)
        .collection("seats").document(seatNumber.toString())
        .update(updates)
    } catch (t: Throwable) {
      Log.w(TAG, "syncSeatCosmetics error: ${t.message}")
    }
  }

  fun setRoomLockedInFirestore(roomId: String, locked: Boolean) {
    appContext?.let { ctx ->
      com.example.firebase.FirebaseServiceBridge.syncPartyRoomLockToRtdb(ctx, roomId, locked)
    }
    try {
      val db = getDb() ?: return
      db.collection("party_rooms").document(roomId)
        .update(mapOf("isLocked" to locked, "updatedAt" to Timestamp.now()))
    } catch (e: Exception) {
      Log.w(TAG, "setRoomLockedInFirestore error: ${e.message}")
    }
  }

  fun updateKickListInFirestore(roomId: String, kickedUserIds: List<String>) {
    appContext?.let { ctx ->
      com.example.firebase.FirebaseServiceBridge.syncPartyRoomKicksToRtdb(ctx, roomId, kickedUserIds)
    }
    try {
      val db = getDb() ?: return
      db.collection("party_rooms").document(roomId)
        .update(mapOf("kickedUserIds" to kickedUserIds, "updatedAt" to Timestamp.now()))
    } catch (e: Exception) {
      Log.w(TAG, "updateKickListInFirestore error: ${e.message}")
    }
  }

  fun releaseSessionSeatsBestEffort(roomId: String, userId: String, sessionId: String) {
    try {
      val db = getDb() ?: return
      val roomRef = db.collection("party_rooms").document(roomId)
      val ownerRef = roomRef.collection("seat_owners").document(userId)
      ownerRef.get().addOnSuccessListener { snap ->
        if (!snap.exists()) return@addOnSuccessListener
        val ownerSession = snap.getString("sessionId")
        val seatNum = snap.getLong("seatNumber")?.toInt()
        if (seatNum != null && (ownerSession.isNullOrBlank() || ownerSession == sessionId)) {
          val seatRef = roomRef.collection("seats").document(seatNum.toString())
          db.runTransaction { tx ->
            val seatSnap = tx.get(seatRef)
            val seatLocked = seatSnap.getBoolean("isLocked") ?: false
            if (seatSnap.getString("userId") == userId) {
              tx.set(
                seatRef,
                hashMapOf<String, Any?>(
                  "seatNumber" to seatNum,
                  "isOccupied" to false,
                  "isLocked" to seatLocked,
                  "userId" to null,
                  "userName" to null,
                  "userAvatarUri" to null,
                  "userFrameId" to null,
                  "userFrameUrl" to null,
                  "isMuted" to false,
                  "isMutedByHost" to false,
                  "isSpeaking" to false,
                  "sessionId" to null,
                  "updatedAt" to Timestamp.now()
                )
              )
            }
            tx.delete(ownerRef)
            null
          }
        }
      }
    } catch (e: Exception) {
      Log.w(TAG, "releaseSessionSeatsBestEffort error: ${e.message}")
    }
  }

  fun cleanupRoomCollectionsBestEffort(roomId: String) {
    appContext?.let { ctx ->
      com.example.firebase.FirebaseServiceBridge.cleanupPartyRoomNodesInRtdb(ctx, roomId)
    }
    try {
      val db = getDb() ?: return
      val roomRef = db.collection("party_rooms").document(roomId)
      roomRef.collection("seats").get().addOnSuccessListener { snap ->
        snap.documents.forEach { it.reference.delete() }
      }
      roomRef.collection("seat_owners").get().addOnSuccessListener { snap ->
        snap.documents.forEach { it.reference.delete() }
      }
    } catch (e: Exception) {
      Log.w(TAG, "cleanupRoomCollectionsBestEffort error: ${e.message}")
    }
  }
}
