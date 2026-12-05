package com.example.othello

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.othello.data.supabase.SupabaseComponent
import com.example.othello.data.supabase.SupabaseModule
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Retains the SDK component and the People Play session across Activity recreation. */
class OnlineSessionViewModel(application: Application) : AndroidViewModel(application) {
    val componentResult: Result<SupabaseComponent> = SupabaseModule.create(scope = viewModelScope)
    val component: SupabaseComponent? = componentResult.getOrNull()
    internal val peoplePlaySession: PeoplePlaySessionOwner? = component?.let { supabase ->
        val app = getApplication<OthelloApplication>()
        val repository = runCatching { OkHttpPeoplePlayRepository(BuildConfig.PEOPLE_PLAY_API_BASE_URL) }
            .getOrElse { UnconfiguredPeoplePlayRepository() }
        PeoplePlaySessionOwner(
            scope = viewModelScope,
            repository = repository,
            accessToken = supabase.authGateway::currentAccessToken,
            persistence = app.localGameRecordPersistence.coordinator,
        )
    }
    internal val peopleSocialAvailability: PeopleSocialAvailabilityController? = component?.let { supabase ->
        val repository = runCatching { OkHttpPeopleSocialAvailabilityRepository(BuildConfig.PEOPLE_PLAY_API_BASE_URL) }
            .getOrElse { UnconfiguredPeopleSocialAvailabilityRepository() }
        PeopleSocialAvailabilityController(viewModelScope, repository, supabase.authGateway::currentAccessToken)
    }
    private val authController = AuthSessionController(
        gatewayResult = componentResult.map { it.authGateway },
        context = getApplication(),
        onAuthenticatedSessionEnding = {
            peoplePlaySession?.closeForSignOut()
            peopleSocialAvailability?.reset()
        },
    )
    internal val authState: StateFlow<AuthState> = authController.state

    init {
        viewModelScope.launch { authController.runSessionLifecycle() }
    }

    fun retrySessionRestore() {
        viewModelScope.launch { authController.restoreSession() }
    }

    suspend fun signIn(email: String, password: String) = authController.signIn(email, password)
    suspend fun signUp(email: String, password: String) = authController.signUp(email, password)
    suspend fun requestPasswordReset(email: String) = authController.requestPasswordReset(email)
    suspend fun signOut() = authController.signOut()
    suspend fun finishAccountDeletionSession() = authController.finishAccountDeletionSession()

    override fun onCleared() {
        peoplePlaySession?.closeForSignOut()
        peopleSocialAvailability?.reset()
        component?.close()
        super.onCleared()
    }
}
