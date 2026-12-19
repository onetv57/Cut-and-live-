package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.CloudAccountRepository
import com.example.data.remote.CloudProjectMeta
import com.example.data.remote.CloudUiState
import com.example.data.remote.UserProfile
import com.example.model.VideoProject
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CloudAccountViewModel(
    private val repository: CloudAccountRepository,
    private val currentUserId: String
) : ViewModel() {

    val userProfile: StateFlow<CloudUiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, CloudUiState<UserProfile?>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user profile", rootError)
            emit(CloudUiState.Error(rootError.localizedMessage ?: "تعذر تحميل الحساب"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    val cloudProjects: StateFlow<CloudUiState<List<CloudProjectMeta>>> = repository.observeCloudProjects(currentUserId)
        .map<List<CloudProjectMeta>, CloudUiState<List<CloudProjectMeta>>> { CloudUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing cloud projects", rootError)
            emit(CloudUiState.Error(rootError.localizedMessage ?: "تعذر مزامنة المشاريع السحابية"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudUiState.Loading
        )

    private val _isSyncing = MutableStateFlow(false)
    val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    fun syncUserAndProjects(
        user: FirebaseUser,
        projects: List<VideoProject>,
        onResult: (String) -> Unit = {}
    ) {
        if (_isSyncing.value) return
        viewModelScope.launch {
            _isSyncing.value = true
            val profileRes = repository.ensureUserProfile(user, projects.size.toLong())
            var syncedCount = 0
            var failureMsg: String? = profileRes.exceptionOrNull()?.localizedMessage
            for (proj in projects.take(20)) {
                val res = repository.syncProjectToCloud(proj)
                if (res.isSuccess) syncedCount++
                else if (failureMsg == null) failureMsg = res.exceptionOrNull()?.localizedMessage
            }
            _isSyncing.value = false
            onResult(
                if (failureMsg == null) "تمت مزامنة الحساب و $syncedCount مشاريع مع Google"
                else "تم التحديث مع تنبيه: $failureMsg"
            )
        }
    }

    private companion object {
        const val TAG = "CloudAccountVM"
    }
}
