package com.example.iotexpress.repository

import com.example.iotexpress.utils.Resource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.tasks.await

class AuthRepository {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    suspend fun login(email: String, password: String): Resource<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email, password).await()
            result.user?.let { Resource.Success(it) }
                ?: Resource.Error("Login failed. Please try again.")
        } catch (e: FirebaseAuthInvalidUserException) {
            Resource.Error("No account found with this email.")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Resource.Error("Incorrect password. Please try again.")
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Something went wrong.")
        }
    }

    suspend fun signup(name: String, email: String, password: String): Resource<FirebaseUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val user = result.user ?: return Resource.Error("Signup failed.")

            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build()
            user.updateProfile(profileUpdates).await()

            Resource.Success(user)
        } catch (e: FirebaseAuthUserCollisionException) {
            Resource.Error("An account with this email already exists.")
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Resource.Error("Invalid email format.")
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Something went wrong.")
        }
    }

    suspend fun sendPasswordResetEmail(email: String): Resource<Boolean> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Resource.Success(true)
        } catch (e: FirebaseAuthInvalidUserException) {
            Resource.Error("No account found with this email.")
        } catch (e: Exception) {
            Resource.Error(e.localizedMessage ?: "Failed to send reset email.")
        }
    }

    fun logout() = auth.signOut()
}