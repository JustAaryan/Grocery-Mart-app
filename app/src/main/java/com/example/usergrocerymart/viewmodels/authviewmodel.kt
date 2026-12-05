package com.example.usergrocerymart.viewmodels

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import com.example.usergrocerymart.mesg
import com.example.usergrocerymart.models.Users
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.concurrent.TimeUnit

class authviewmodel : ViewModel() {
    private val _verificationId = MutableStateFlow<String?>(null)
    private val _otpsend = MutableStateFlow(false)
    val otpsent = _otpsend
    private val _signindone = MutableStateFlow(false)
    val signindone = _signindone
    private val _currentuser = MutableStateFlow(false)
    val currentuser = _currentuser
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage

    private var pendingUserNumber: String = ""

    init {
        mesg.getAuthInstance().currentUser?.let {
            _currentuser.value = true
        }
    }

    fun clearError() {
        _errorMessage.value = null
    }

    fun sendotp(userNumber: String, activity: Activity) {
        pendingUserNumber = userNumber
        _otpsend.value = false
        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                signInWithCredential(credential, pendingUserNumber)
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e("AuthViewModel", "Verification failed: ${e.message}", e)
                _errorMessage.value = e.localizedMessage ?: "OTP verification failed. Please try again."
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken,
            ) {
                _verificationId.value = verificationId
                _otpsend.value = true
            }
        }
        val options = PhoneAuthOptions.newBuilder(mesg.getAuthInstance())
            .setPhoneNumber("+977$userNumber")
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    fun signInWithPhoneAuthCredential(otp: String, userNumber: String) {
        val verificationId = _verificationId.value
        if (verificationId.isNullOrBlank()) {
            _errorMessage.value = "Verification session expired. Please request a new OTP."
            return
        }
        val credential = PhoneAuthProvider.getCredential(verificationId, otp)
        signInWithCredential(credential, userNumber)
    }

    private fun signInWithCredential(credential: PhoneAuthCredential, userNumber: String) {
        mesg.getAuthInstance().signInWithCredential(credential)
            .addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val uid = task.result?.user?.uid
                    if (uid != null) {
                        val userRef = FirebaseDatabase.getInstance()
                            .getReference("All Users")
                            .child("Users")
                            .child(uid)

                        userRef.addListenerForSingleValueEvent(object : ValueEventListener {
                            override fun onDataChange(snapshot: DataSnapshot) {
                                if (snapshot.exists()) {
                                    userRef.updateChildren(
                                        mapOf(
                                            "uid" to uid,
                                            "userPhoneNumber" to userNumber
                                        )
                                    ).addOnCompleteListener {
                                        _signindone.value = true
                                    }
                                } else {
                                    val user = Users(uid = uid, userPhoneNumber = userNumber, userAddress = "")
                                    userRef.setValue(user).addOnCompleteListener {
                                        _signindone.value = true
                                    }
                                }
                            }

                            override fun onCancelled(error: DatabaseError) {
                                Log.e("AuthViewModel", "Failed reading user record: ${error.message}")
                                _signindone.value = true
                            }
                        })
                    } else {
                        _errorMessage.value = "Authentication failed: missing user ID."
                    }
                } else {
                    Log.e("AuthViewModel", "Sign-in failed: ${task.exception?.message}")
                    _errorMessage.value = task.exception?.localizedMessage ?: "Invalid OTP. Please try again."
                }
            }
    }
}