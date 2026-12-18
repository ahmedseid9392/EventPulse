package com.org.debrebirhan.eventpulse.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

class AuthRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getCurrentUser(): FirebaseUser? = auth.currentUser

    fun signInWithGoogle(
        idToken: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val firebaseUser = auth.currentUser
                    if (firebaseUser != null) {
                        val uid = firebaseUser.uid
                        val userRef = db.collection("users").document(uid)

                        userRef.get().addOnSuccessListener { document ->
                            val photoUrlStr = firebaseUser.photoUrl?.toString() ?: ""
                            val displayName = firebaseUser.displayName ?: "Attendee"

                            if (document.exists()) {
                                val updates = mutableMapOf<String, Any>()
                                val existingImg = document.getString("profileImageUrl")
                                val existingName = document.getString("fullName")

                                if (existingImg.isNullOrEmpty() && photoUrlStr.isNotEmpty()) {
                                    updates["profileImageUrl"] = photoUrlStr
                                }
                                if (existingName.isNullOrEmpty() && displayName.isNotEmpty()) {
                                    updates["fullName"] = displayName
                                }

                                if (updates.isNotEmpty()) {
                                    userRef.update(updates)
                                }
                                onResult(true, null)
                            } else {
                                val userMap = mutableMapOf<String, Any>(
                                    "uid" to uid,
                                    "fullName" to displayName,
                                    "email" to (firebaseUser.email ?: ""),
                                    "phone" to (firebaseUser.phoneNumber ?: ""),
                                    "phoneNumber" to (firebaseUser.phoneNumber ?: ""),
                                    "profileImageUrl" to photoUrlStr,
                                    "role" to "Attendee",
                                    "isApproved" to true,
                                    "createdAt" to System.currentTimeMillis()
                                )
                                userRef.set(userMap)
                                    .addOnSuccessListener { onResult(true, null) }
                                    .addOnFailureListener { e -> onResult(false, e.message) }
                            }
                        }.addOnFailureListener { e ->
                            onResult(false, e.message)
                        }
                    } else {
                        onResult(false, "User verification failed")
                    }
                } else {
                    onResult(false, task.exception?.localizedMessage ?: "Google Sign In failed")
                }
            }
    }

    fun signUp(
        name: String,
        phone: String,
        email: String,
        pass: String,
        role: String,
        orgName: String? = null,
        orgPhone: String? = null,
        onResult: (Boolean, String?) -> Unit
    ) {

        auth.createUserWithEmailAndPassword(email, pass)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    val userId = auth.currentUser?.uid

                    val userMap = mutableMapOf<String, Any>(
                        "uid" to (userId ?: ""),
                        "fullName" to name,
                        "phone" to phone,
                        "email" to email,
                        "role" to role,
                        "isApproved" to (role == "Attendee"),
                        "approvalStatus" to (if (role == "Attendee") "approved" else "pending"),
                        "approvalDocumentUrl" to "",
                        "approvalNotes" to "",
                        "isSubscribed" to false,
                        "subscriptionPlan" to "free",
                        "createdAt" to System.currentTimeMillis()
                    )

                    if (role == "Organizer") {
                        userMap["orgName"] = orgName ?: ""
                        userMap["orgPhone"] = orgPhone ?: ""
                    }

                    userId?.let { id ->

                        db.collection("users")
                            .document(id)
                            .set(userMap)
                            .addOnSuccessListener {

                                onResult(true, null)
                            }
                            .addOnFailureListener { e ->

                                onResult(false, e.message)
                            }
                    }

                } else {

                    onResult(false, task.exception?.message)
                }
            }
    }

    fun signIn(
        email: String,
        password: String,
        onResult: (Boolean, String?) -> Unit
    ) {

        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->

                if (task.isSuccessful) {

                    onResult(true, null)

                } else {

                    onResult(false, task.exception?.message)
                }
            }
    }

    fun signOut() {
        auth.signOut()
    }

    fun updateUserProfile(
        fullName: String,
        phone: String,
        photoUrl: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrEmpty()) {
            onResult(false, "User not authenticated")
            return
        }

        val updates = mutableMapOf<String, Any>(
            "fullName" to fullName,
            "phoneNumber" to phone
        )
        if (photoUrl.isNotEmpty()) {
            updates["profileImageUrl"] = photoUrl
            updates["photoUrl"] = photoUrl
        }

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to update profile")
            }
    }
}