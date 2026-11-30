package com.example.birchbark.model

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

/**
 * US 02.09.01: Reads lottery waitlist entries for the owner.
 * Resolves entrant display names while preserving their FIDs for notification recipients.
 */
class OwnerWaitlistRepository {

    private val db = FirebaseFirestore.getInstance()

    /**
     * Links an invited owner's waitlist read to the campsite checked by Firestore.
     **/
    fun prepareInvitedRead(
        lotteryId: String,
        campsite: Campsite,
        onReady: () -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection("lotteries").document(lotteryId)
            .collection("waitlistReaders").document(campsite.ownerId)
            .set(mapOf("campsiteId" to campsite.id))
            .addOnSuccessListener { onReady() }
            .addOnFailureListener { onFailure(it) }
    }

    /**
     *  Observes waitlist names keyed by entrant FID so notifications still use the correct IDs.
     *
     * @param lotteryId the lottery whose waitlist is observed.
     * @param onResult receives entrant FIDs mapped to stored display names.
     * @param onFailure receives Firestore listener errors.
     * @return the listener registration, which the caller removes when leaving the screen.
     **/
    fun observeWaitlist(
        lotteryId: String,
        onResult: (Map<String, String>) -> Unit,
        onFailure: (Exception) -> Unit
    ): ListenerRegistration {
        return db.collection("lotteries")
            .document(lotteryId)
            .collection("waitlist")
            .addSnapshotListener { snapshot, error ->
                when {
                    error != null -> onFailure(error)
                    snapshot != null -> {
                        val names = snapshot.documents.associate { entry ->
                            val fid = entry.getString("userId")
                                ?.takeIf { it.isNotBlank() } ?: entry.id
                            fid to entry.getString("entrantName").orEmpty()
                        }
                        onResult(names)
                    }
                }
            }
    }

    /**
     * Looks up the entrant display name from their profile, falling back to the username.
     *
     * @param userId the entrant FID used as the profile document ID.
     * @param onResult receives the name, or null when no name is available.
     * @param onFailure receives Firestore read errors.
     */
    fun loadEntrantName(
        userId: String,
        onResult: (String?) -> Unit,
        onFailure: (Exception) -> Unit
    ) {
        db.collection("users")
            .document(userId)
            .get()
            .addOnSuccessListener { document ->
                val first = document.getString("firstName").orEmpty().trim()
                val last = document.getString("lastName").orEmpty().trim()
                val username = document.getString("userName").orEmpty().trim()

                val fullName = listOf(first, last)
                    .filter { it.isNotBlank() }
                    .joinToString(" ")

                val displayName = fullName.ifBlank { username }
                onResult(displayName.takeIf { it.isNotBlank() })
            }
            .addOnFailureListener { error ->
                onFailure(error)
            }
    }
}
