package com.org.debrebirhan.eventpulse.viewmodel

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import com.org.debrebirhan.eventpulse.BuildConfig
import com.org.debrebirhan.eventpulse.data.AppNotification
import com.org.debrebirhan.eventpulse.data.Booking
import com.org.debrebirhan.eventpulse.data.local.EventPulseDatabase
import com.org.debrebirhan.eventpulse.data.local.TicketDao
import com.org.debrebirhan.eventpulse.data.toDomain
import com.org.debrebirhan.eventpulse.data.toEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    private val client = OkHttpClient()

    private var ticketDao: TicketDao? = null

    private val _userData = MutableStateFlow<Map<String, Any>?>(null)
    val userData: StateFlow<Map<String, Any>?> = _userData.asStateFlow()

    private val _userTickets = MutableStateFlow<List<Booking>>(emptyList())
    val userTickets: StateFlow<List<Booking>> = _userTickets.asStateFlow()

    private val _notifications = MutableStateFlow<List<AppNotification>>(emptyList())
    val notifications: StateFlow<List<AppNotification>> = _notifications.asStateFlow()

    var loginError by mutableStateOf<String?>(null)
        private set

    init {
        if (isUserLoggedIn()) {
            fetchUserProfile()
            fetchUserTickets()
            fetchUserNotifications()
            syncFcmToken()
        }
    }

    fun initDatabase(context: Context) {
        if (ticketDao == null) {
            ticketDao = EventPulseDatabase.getDatabase(context.applicationContext).ticketDao()
        }
    }

    val currentUserId: String?
        get() = auth.currentUser?.uid

    val currentUserEmail: String?
        get() = auth.currentUser?.email

    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    fun clearErrors() {
        loginError = null
    }

    fun syncFcmToken() {
        val uid = auth.currentUser?.uid ?: return
        FirebaseMessaging.getInstance().token
            .addOnCompleteListener { task ->
                if (task.isSuccessful && task.result != null) {
                    saveFcmToken(uid, task.result)
                }
            }
    }

    fun saveFcmToken(uid: String, token: String) {
        val updates = mapOf(
            "fcmToken" to token,
            "fcmTokenUpdatedAt" to System.currentTimeMillis()
        )
        db.collection("users").document(uid).set(updates, SetOptions.merge())
    }

    fun fetchUserProfile() {
        val uid = auth.currentUser?.uid ?: return
        syncFcmToken()

        db.collection("users").document(uid)
            .addSnapshotListener { document, error ->
                if (error == null && document != null && document.exists()) {
                    val data = document.data
                    _userData.value = data
                    if (data != null) {
                        checkSubscriptionExpiration(data)
                    }
                } else if (error != null) {
                    _userData.value = null
                }
            }
    }

    private fun checkSubscriptionExpiration(data: Map<String, Any>) {
        val isSubscribed = data["isSubscribed"] as? Boolean ?: false
        val expiryDate = (data["subscriptionExpiryDate"] as? Long) ?: (data["subscriptionExpiryDate"] as? Double)?.toLong() ?: 0L

        if (isSubscribed && expiryDate > 0L && System.currentTimeMillis() > expiryDate) {
            val uid = auth.currentUser?.uid ?: return
            val updates = mapOf(
                "isSubscribed" to false,
                "subscriptionPlan" to "free",
                "subscriptionExpiryDate" to 0L
            )
            db.collection("users").document(uid).update(updates)
        }
    }

    fun fetchUserNotifications() {
        val uid = currentUserId ?: return
        db.collection("users")
            .document(uid)
            .collection("notifications")
            .orderBy("timestamp", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val list = snapshot.documents.mapNotNull { doc ->
                        doc.toObject(AppNotification::class.java)?.copy(id = doc.id)
                    }
                    _notifications.value = list
                }
            }
    }

    fun markNotificationAsRead(notificationId: String) {
        val uid = currentUserId ?: return
        if (notificationId.isBlank()) return
        db.collection("users")
            .document(uid)
            .collection("notifications")
            .document(notificationId)
            .update("isRead", true)
    }

    fun deleteNotification(notificationId: String) {
        val uid = currentUserId ?: return
        if (notificationId.isBlank()) return
        db.collection("users")
            .document(uid)
            .collection("notifications")
            .document(notificationId)
            .delete()
    }

    fun clearAllNotifications() {
        val uid = currentUserId ?: return
        db.collection("users")
            .document(uid)
            .collection("notifications")
            .get()
            .addOnSuccessListener { snapshot ->
                val batch = db.batch()
                snapshot.documents.forEach { doc ->
                    batch.delete(doc.reference)
                }
                batch.commit()
            }
    }

    fun fetchUserTickets(context: Context? = null) {
        val uid = auth.currentUser?.uid ?: return
        context?.let { initDatabase(it) }

        viewModelScope.launch(Dispatchers.IO) {
            val cached = ticketDao?.getTicketsByUserId(uid) ?: emptyList()
            if (cached.isNotEmpty()) {
                withContext(Dispatchers.Main) {
                    if (_userTickets.value.isEmpty()) {
                        _userTickets.value = cached.map { it.toDomain() }
                    }
                }
            }
        }

        db.collection("bookings")
            .whereEqualTo("userId", uid)
            .get()
            .addOnSuccessListener { result ->
                val tickets = result.mapNotNull { it.toObject(Booking::class.java)?.copy(isOfflineCached = false) }
                _userTickets.value = tickets

                viewModelScope.launch(Dispatchers.IO) {
                    ticketDao?.insertTickets(tickets.map { it.toEntity(isOfflineCached = true) })
                }
            }
            .addOnFailureListener {
                if (_userTickets.value.isEmpty()) {
                    viewModelScope.launch(Dispatchers.IO) {
                        val cached = ticketDao?.getTicketsByUserId(uid) ?: emptyList()
                        withContext(Dispatchers.Main) {
                            _userTickets.value = cached.map { it.toDomain() }
                        }
                    }
                }
            }
    }

    fun uploadImage(context: Context, imageUri: Uri, onResult: (String?) -> Unit) {
        val apiKey = BuildConfig.IMGBB_API_KEY
        val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
        try {
            val inputStream = context.contentResolver.openInputStream(imageUri)
            val bytes = inputStream?.readBytes()
            inputStream?.close()
            if (bytes == null) { 
                mainHandler.post { onResult(null) }
                return 
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("key", apiKey)
                .addFormDataPart("image", "event_image_${System.currentTimeMillis()}.jpg",
                    bytes.toRequestBody("image/*".toMediaTypeOrNull(), 0, bytes.size))
                .build()

            val request = Request.Builder().url("https://api.imgbb.com/1/upload").post(requestBody).build()
            client.newCall(request).enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    mainHandler.post { onResult(null) }
                }
                override fun onResponse(call: Call, response: Response) {
                    response.use {
                        val imageUrl = try {
                            if (response.isSuccessful) {
                                val json = JSONObject(response.body?.string() ?: "")
                                json.getJSONObject("data").getString("url")
                            } else null
                        } catch (e: Exception) { null }

                        mainHandler.post { onResult(imageUrl) }
                    }
                }
            })
        } catch (e: Exception) { 
            mainHandler.post { onResult(null) } 
        }
    }

    fun signUp(
        fullName: String,
        phoneNumber: String,
        email: String,
        password: String,
        role: String,
        orgName: String?,
        orgPhone: String?,
        onResult: (Boolean, String?) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = auth.currentUser?.uid ?: ""

                    val userMap = mutableMapOf<String, Any>(
                        "uid" to uid,
                        "fullName" to fullName,
                        "phoneNumber" to phoneNumber,
                        "email" to email,
                        "role" to role,
                        "isApproved" to (role == "Attendee"),
                        "approvalStatus" to (if (role == "Attendee") "approved" else "pending"),
                        "approvalDocumentUrl" to "",
                        "approvalNotes" to "",
                        "isSubscribed" to false,
                        "subscriptionPlan" to "free"
                    )

                    if (role == "Organizer") {
                        userMap["orgName"] = orgName ?: ""
                        userMap["orgPhone"] = orgPhone ?: ""
                    }

                    db.collection("users").document(uid).set(userMap)
                        .addOnSuccessListener {
                            fetchUserProfile()
                            onResult(true, null)
                        }
                        .addOnFailureListener {
                            onResult(false, "Failed to save user profile. Please try again.")
                        }
                } else {
                    val msg = task.exception?.message?.lowercase() ?: ""
                    val customError = when {
                        msg.contains("email-already-in-use") || msg.contains("already in use") ->
                            "An account with this email already exists. Please log in or use a different email."
                        msg.contains("invalid-email") || msg.contains("badly formatted") ->
                            "Please enter a valid and working email address."
                        msg.contains("weak-password") ->
                            "Password is too weak. Please choose a stronger password."
                        else ->
                            "Registration failed. Please check your details and try again."
                    }
                    onResult(false, customError)
                }
            }
    }

    fun signIn(email: String, password: String, onResult: (Boolean, String?) -> Unit) {
        loginError = null
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    fetchUserProfile()
                    fetchUserTickets()
                    syncFcmToken()
                    onResult(true, null)
                } else {
                    val customError = "Incorrect email or password. Please check your credentials and try again."
                    loginError = customError
                    onResult(false, customError)
                }
            }
    }

    fun signInWithGoogle(idToken: String, onResult: (Boolean, String?) -> Unit) {
        loginError = null
        val repository = com.org.debrebirhan.eventpulse.data.AuthRepository(auth, db)
        repository.signInWithGoogle(idToken) { success, error ->
            if (success) {
                fetchUserProfile()
                fetchUserTickets()
                syncFcmToken()
                onResult(true, null)
            } else {
                val customError = "Google Sign-In failed. Please try again."
                loginError = customError
                onResult(false, customError)
            }
        }
    }

    fun submitOrganizerApproval(
        documentUrl: String,
        notes: String,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrEmpty()) {
            onResult(false, "User not authenticated")
            return
        }

        val updates = mapOf(
            "approvalDocumentUrl" to documentUrl,
            "approvalNotes" to notes,
            "approvalStatus" to "pending",
            "isApproved" to false
        )

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                fetchUserProfile()
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to submit approval document")
            }
    }

    fun activateOrganizerSubscription(
        planKey: String = "monthly",
        durationDays: Int = 30,
        onResult: (Boolean, String?) -> Unit
    ) {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrEmpty()) {
            onResult(false, "User not authenticated")
            return
        }

        val expiryDate = System.currentTimeMillis() + (durationDays * 86400000L)
        val updates = mapOf(
            "isSubscribed" to true,
            "subscriptionPlan" to planKey,
            "subscriptionDate" to System.currentTimeMillis(),
            "subscriptionExpiryDate" to expiryDate
        )

        db.collection("users").document(uid).update(updates)
            .addOnSuccessListener {
                fetchUserProfile()
                onResult(true, null)
            }
            .addOnFailureListener { e ->
                onResult(false, e.localizedMessage ?: "Failed to activate subscription")
            }
    }

    fun updateUserProfile(fullName: String, phone: String, photoUrl: String, onResult: (Boolean, String?) -> Unit) {
        val repository = com.org.debrebirhan.eventpulse.data.AuthRepository(auth, db)
        repository.updateUserProfile(fullName, phone, photoUrl) { success, msg ->
            if (success) {
                fetchUserProfile()
            }
            onResult(success, msg)
        }
    }

    fun logout(context: Context? = null) {
        val uid = auth.currentUser?.uid
        if (uid != null && context != null) {
            initDatabase(context)
            viewModelScope.launch(Dispatchers.IO) {
                ticketDao?.clearTicketsForUser(uid)
            }
        }
        auth.signOut()
        _userData.value = null
        _userTickets.value = emptyList()
    }
}
