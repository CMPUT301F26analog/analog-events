package com.example.birchbark

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.installations.FirebaseInstallations
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit


// Created using [4] in LLM.md (references).
@RunWith(AndroidJUnit4::class)
class UserRepositoryTest {

    private lateinit var firestore: FirebaseFirestore
    private lateinit var userRepository: UserRepository

    @Before
    fun setUp() {
        // Points directly to your live cloud sandbox database
        firestore = FirebaseFirestore.getInstance()

        // Turn off caching so your tests always read the freshest network data
        val settings = FirebaseFirestoreSettings.Builder()
            .setPersistenceEnabled(false)
            .build()
        firestore.firestoreSettings = settings

        userRepository = UserRepository(firestore)
    }

    /**
     * US 01.09.01: a profile can be registered and loaded back using only the
     * device's installation ID (FID). Registers the same way the app does
     * (anonymous sign-in, then registerProfile writes the profile and its
     * authLinks doc in one batch, as the Firestore rules require), then
     * removes it so the live database isn't left with test data.
     * See #116 in LLM.md.
     *
     * Run this on a test emulator: it replaces, then deletes, the profile of
     * the device it runs on.
     */
    @Test
    fun testAddAndGetProfile_IdentifiedByDeviceFid_Synchronous() {
        val realDeviceFid = Tasks.await(FirebaseInstallations.getInstance().id, 15, TimeUnit.SECONDS)
        assertTrue("Device FID should not be blank", realDeviceFid.isNotBlank())

        //the rules only accept a profile whose authUid is the signed-in user
        val auth = FirebaseAuth.getInstance()
        val authUid = auth.currentUser?.uid
            ?: Tasks.await(auth.signInAnonymously(), 15, TimeUnit.SECONDS).user!!.uid

        val mockProfile = UserProfile(
            fid = realDeviceFid,
            firstName = "Alice",
            lastName = "Smith",
            userName = "alicesmith",
            email = "alice@example.com",
            phoneNumber = "5551234567",
            roles = listOf("entrant"),
            authUid = authUid
        )

        val addLatch = CountDownLatch(1)
        var addException: Exception? = null
        userRepository.registerProfile(
            profile = mockProfile,
            onResult = { addLatch.countDown() },
            onFailure = { error -> addException = error; addLatch.countDown() }
        )
        assertTrue("registerProfile timed out", addLatch.await(15, TimeUnit.SECONDS))
        assertNull("Profile registration failed with: ${addException?.message}", addException)

        val getLatch = CountDownLatch(1)
        var fetchedProfile: UserProfile? = null
        var getException: Exception? = null
        userRepository.getProfile(
            fid = realDeviceFid,
            onResult = { result -> fetchedProfile = result; getLatch.countDown() },
            onFailure = { error -> getException = error; getLatch.countDown() }
        )
        assertTrue("getProfile timed out", getLatch.await(15, TimeUnit.SECONDS))
        assertNull("Profile retrieval failed with: ${getException?.message}", getException)

        assertNotNull("Should find a profile bound to this device ID", fetchedProfile)
        assertEquals(realDeviceFid, fetchedProfile?.fid)
        assertEquals("alicesmith", fetchedProfile?.userName)
        assertEquals("alice@example.com", fetchedProfile?.email)

        //clean up: removes the profile and its authLinks doc together
        val removeLatch = CountDownLatch(1)
        userRepository.removeProfile(
            realDeviceFid, authUid,
            onSuccess = { removeLatch.countDown() },
            onFailure = { removeLatch.countDown() }
        )
        removeLatch.await(15, TimeUnit.SECONDS)
    }
}
