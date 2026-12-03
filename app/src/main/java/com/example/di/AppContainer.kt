package com.example.di

import android.content.Context
import com.example.R
import com.example.data.preferences.StudyVersePreferences
import com.example.data.repository.AiTutorRepository
import com.example.data.repository.AuthRepository
import com.example.data.repository.FirebaseAuthRepository
import com.example.data.repository.FirestoreFriendsChatRepository
import com.example.data.repository.FirestoreFriendsStatusRepository
import com.example.data.repository.FirestoreStudyCatalogRepository
import com.example.data.repository.FirestoreUserProfileRepository
import com.example.data.repository.FriendsAndChatRepository
import com.example.data.repository.FriendsRepository
import com.example.data.repository.FirebaseAiTutorRepository
import com.example.data.repository.FirestoreReelsRepository
import com.example.data.repository.ReelsRepository
import com.example.data.repository.StudyCatalogRepository
import com.example.data.repository.UserProfileRepository
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val firebaseAuth: FirebaseAuth by lazy {
        Firebase.auth
    }

    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            appContext.getString(R.string.firestore_database_id)
        )
    }

    val preferences: StudyVersePreferences by lazy {
        StudyVersePreferences(appContext)
    }

    val studyCatalogRepository: StudyCatalogRepository by lazy {
        FirestoreStudyCatalogRepository(
            db = firestore,
            auth = firebaseAuth
        )
    }

    val userProfileRepository: UserProfileRepository by lazy {
        FirestoreUserProfileRepository(
            db = firestore,
            auth = firebaseAuth
        )
    }

    val friendsChatRepository: FriendsAndChatRepository by lazy {
        FirestoreFriendsChatRepository(
            db = firestore,
            auth = firebaseAuth
        )
    }

    val authRepository: AuthRepository by lazy {
        FirebaseAuthRepository(
            appContext = appContext,
            auth = firebaseAuth,
            userProfileRepository = userProfileRepository
        )
    }

    val aiTutorRepository: AiTutorRepository by lazy {
        FirebaseAiTutorRepository(
            appContext = appContext,
            db = firestore,
            auth = firebaseAuth
        )
    }

    val friendsRepository: FriendsRepository by lazy {
        FirestoreFriendsStatusRepository()
    }

    val reelsRepository: ReelsRepository by lazy {
        FirestoreReelsRepository(
            db = firestore,
            auth = firebaseAuth
        )
    }
}
