package com.example.othello.data.supabase

import com.example.othello.auth.AuthGateway
import com.example.othello.auth.AuthSessionStatus
import com.example.othello.auth.SignUpResult
import com.example.othello.auth.UserSession
import com.example.othello.profile.AccountDeletionRepository
import com.example.othello.profile.CurrentRatingRepository
import com.example.othello.profile.PlayDisplayName
import com.example.othello.profile.PlayProfileLookup
import com.example.othello.profile.PlayProfileRepository
import com.example.othello.profile.RatingSummary
import com.example.othello.profile.YesterdayRanking
import com.example.othello.profile.isTokyoYesterday
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.annotations.SupabaseExperimental
import io.github.jan.supabase.annotations.SupabaseInternal
import io.github.jan.supabase.auth.*
import io.github.jan.supabase.auth.status.RefreshFailureCause
import io.github.jan.supabase.auth.status.SessionStatus as SupabaseSessionStatus
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.*
import io.github.jan.supabase.postgrest.query.*
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.SupabaseClientBuilder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Clock
import java.util.concurrent.atomic.AtomicBoolean

private const val EMAIL_CONFIRMATION_REDIRECT_URL = "https://chanriva.shinp-studio.com/signup-complete"
private const val PASSWORD_RESET_REDIRECT_URL = "https://chanriva.shinp-studio.com/reset-password"
data class SupabaseConfig(val url: String, val anonKey: String) {
    fun validate(): Result<SupabaseConfig> = if (url.isBlank() || anonKey.isBlank()) {
        Result.failure(SupabaseConfigurationException("Supabase URL/anon key is not configured. Set supabase.url and supabase.anonKey in local.properties."))
    } else Result.success(this)
}

class SupabaseConfigurationException(message: String) : IllegalStateException(message)

@OptIn(SupabaseInternal::class)
internal object SupabaseClientFactory {
    fun config(): SupabaseConfig = SupabaseConfig(BuildConfig.SUPABASE_URL, BuildConfig.SUPABASE_ANON_KEY)

    internal fun create(config: SupabaseConfig = config()): Result<SupabaseClient> = runCatching {
        config.validate().getOrThrow()
        createSupabaseClient(config.url, config.anonKey) {
            installApplicationSupabasePlugins()
        }
    }
}

/**
 * Installs the single application Auth/PostgREST stack.
 *
 * All PostgREST access in this application is authenticated. Requiring a valid
 * session prevents the SDK from falling back to the publishable key while Auth
 * is temporarily initializing during process lifecycle restore or recovering
 * from a token refresh failure.
 */
@OptIn(SupabaseExperimental::class)
internal fun SupabaseClientBuilder.installApplicationSupabasePlugins(
    configureAuth: io.github.jan.supabase.auth.AuthConfig.() -> Unit = {},
) {
    install(Auth, configureAuth)
    install(Postgrest) {
        requireValidSession = true
    }
}

internal class SupabaseAuthGateway(private val client: SupabaseClient) : AuthGateway {
    override val sessionStatus = client.auth.sessionStatus
        .map(::toDomainSessionStatus)
        .distinctUntilChanged()

    override suspend fun currentSession(): UserSession? {
        client.auth.awaitInitialization()
        return when (val status = client.auth.sessionStatus.value) {
            is SupabaseSessionStatus.Authenticated -> UserSession(
                requireNotNull(status.session.user?.id) { "Authenticated Supabase session has no user" },
            )
            is SupabaseSessionStatus.NotAuthenticated -> null
            is SupabaseSessionStatus.RefreshFailure -> throw sessionRestoreFailure(status)
            SupabaseSessionStatus.Initializing -> error("Supabase Auth initialization did not complete")
        }
    }

    override suspend fun currentAccessToken(): String? {
        client.auth.awaitInitialization()
        return when (val status = client.auth.sessionStatus.value) {
            is SupabaseSessionStatus.Authenticated -> status.session.accessToken
            is SupabaseSessionStatus.NotAuthenticated -> null
            is SupabaseSessionStatus.RefreshFailure -> throw sessionRestoreFailure(status)
            SupabaseSessionStatus.Initializing -> error("Supabase Auth initialization did not complete")
        }
    }

    override suspend fun signIn(email: String, password: String): UserSession {
        require(email.isNotBlank()) { "email is required" }
        require(password.isNotBlank()) { "password is required" }
        client.auth.signInWith(Email) {
            this.email = email
            this.password = password
        }
        return requireNotNull(currentSession())
    }

    override suspend fun signUp(email: String, password: String): SignUpResult {
        require(email.isNotBlank()) { "email is required" }
        require(password.length >= 8) { "password must be at least 8 characters" }
        client.auth.signUpWith(Email, redirectUrl = EMAIL_CONFIRMATION_REDIRECT_URL) {
            this.email = email
            this.password = password
        }
        return currentSession()?.let(SignUpResult::SignedIn)
            ?: SignUpResult.EmailConfirmationRequired
    }

    override suspend fun requestPasswordReset(email: String) {
        require(email.isNotBlank()) { "email is required" }
        client.auth.resetPasswordForEmail(email, redirectUrl = PASSWORD_RESET_REDIRECT_URL)
    }

    override suspend fun touchLastActive() {
        client.postgrest.rpc("touch_last_active")
    }

    override suspend fun signIn(): UserSession = currentSession()
        ?: throw IllegalStateException("Sign-in UI must establish a Supabase Auth session before matchmaking")

    override suspend fun signOut() { client.auth.signOut() }
    override suspend fun clearLocalSession() { client.auth.clearSession() }

    private fun toDomainSessionStatus(status: SupabaseSessionStatus): AuthSessionStatus = when (status) {
        is SupabaseSessionStatus.Authenticated -> status.session.user?.id
            ?.let { AuthSessionStatus.Authenticated(UserSession(it)) }
            ?: AuthSessionStatus.Recovering
        is SupabaseSessionStatus.NotAuthenticated -> AuthSessionStatus.Unauthenticated
        is SupabaseSessionStatus.RefreshFailure -> AuthSessionStatus.Recovering
        SupabaseSessionStatus.Initializing -> AuthSessionStatus.Initializing
    }

    @Suppress("DEPRECATION")
    private fun sessionRestoreFailure(status: SupabaseSessionStatus.RefreshFailure): Throwable {
        val cause = when (val failure = status.cause) {
            is RefreshFailureCause.NetworkError -> failure.exception
            is RefreshFailureCause.InternalServerError -> failure.exception
        }
        return IllegalStateException("Supabase session refresh failed during restore", cause)
    }
}

@Serializable
private data class RatingRow(
    @SerialName("user_id") val userId: String,
    @SerialName("current_rating") val currentRating: Int,
    @SerialName("peak_rating") val peakRating: Int,
)

@Serializable
internal data class YesterdayRankingRow(
    @SerialName("snapshot_date") val snapshotDate: String,
    val rank: Int,
    @SerialName("active_user_count") val activeUserCount: Int,
    @SerialName("top_percentile") val topPercentile: Double,
) {
    fun toDomainOrNull(clock: Clock = Clock.systemUTC()): YesterdayRanking? = runCatching {
        YesterdayRanking(snapshotDate, rank, activeUserCount, topPercentile)
    }.getOrNull()?.takeIf { it.isTokyoYesterday(clock) }
}

internal class SupabaseAccountDeletionRepository(private val client: SupabaseClient) : AccountDeletionRepository {
    override suspend fun requestDeletion(): String = client.postgrest.rpc("request_account_deletion").decodeAs()
}

internal class SupabaseCurrentRatingRepository(private val client: SupabaseClient) : CurrentRatingRepository {
    override suspend fun getCurrentRating(): Int = client.from("ratings").select().decodeSingle<RatingRow>().currentRating

    override suspend fun getRatingSummary(): RatingSummary {
        val current = client.from("ratings").select().decodeSingle<RatingRow>().currentRating
        val yesterday = try {
            client.from("rating_daily_snapshot").select().decodeSingle<YesterdayRankingRow>().toDomainOrNull()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // The snapshot is additive and may not exist until the first server run.
            // A missing or unavailable snapshot must not hide the independently read current rating.
            null
        }
        return RatingSummary(current, yesterday)
    }
}

@Serializable
private data class PlayDisplayNameRow(
    val id: Long,
    @SerialName("display_name") val displayName: String,
    @SerialName("is_rare") val isRare: Boolean,
    @SerialName("sort_order") val sortOrder: Int,
) {
    fun toDomain() = PlayDisplayName(id, displayName, isRare, sortOrder)
}

@Serializable
private data class PlayProfileRow(
    @SerialName("display_name_id") val displayNameId: Long,
)

@Serializable
private data class PlayProfileInsertRow(
    @SerialName("user_id") val userId: String,
    @SerialName("display_name_id") val displayNameId: Long,
)

private const val PLAY_PROFILE_NETWORK_TIMEOUT_MILLIS = 10_000L

private suspend fun <T> boundedPlayProfileNetwork(block: suspend () -> T): T = try {
    withTimeout(PLAY_PROFILE_NETWORK_TIMEOUT_MILLIS) { block() }
} catch (timeout: TimeoutCancellationException) {
    throw IllegalStateException("Play-profile network request timed out", timeout)
}

/** All reads and inserts are scoped to the current Supabase Auth identity. */
internal class SupabasePlayProfileRepository(
    private val client: SupabaseClient,
) : PlayProfileRepository {
    override suspend fun currentAuthenticatedUserId(): String =
        client.auth.currentUserOrNull()?.id?.takeIf(String::isNotBlank)
            ?: throw IllegalStateException("Authenticated Supabase user is required for play profiles")

    override suspend fun findCurrentUserProfile(): PlayProfileLookup = try {
        val userId = currentAuthenticatedUserId()
        val rows = boundedPlayProfileNetwork {
            client.from("play_profiles")
                .select(columns = Columns.list("display_name_id")) {
                    filter { eq("user_id", userId) }
                    limit(2)
                }
                .decodeList<PlayProfileRow>()
        }
        when (rows.size) {
            0 -> PlayProfileLookup.Missing
            1 -> PlayProfileLookup.Exists(rows.single().displayNameId)
            else -> error("More than one play profile was returned for the current user")
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        PlayProfileLookup.Failed(error)
    }

    override suspend fun getActiveDisplayNames(): List<PlayDisplayName> = boundedPlayProfileNetwork {
        client.from("play_display_names")
            .select(columns = Columns.list("id", "display_name", "is_rare", "sort_order")) {
                filter { eq("is_active", true) }
                order("sort_order", Order.ASCENDING)
            }
            .decodeList<PlayDisplayNameRow>()
            .map(PlayDisplayNameRow::toDomain)
    }

    override suspend fun insertCurrentUserProfile(displayNameId: Long) {
        require(displayNameId > 0) { "displayNameId must be positive" }
        val authenticatedUserId = currentAuthenticatedUserId()
        boundedPlayProfileNetwork {
            client.from("play_profiles").insert(
                PlayProfileInsertRow(
                    userId = authenticatedUserId,
                    displayNameId = displayNameId,
                ),
            )
        }
    }
}

/** Composition root for Supabase infrastructure. SDK types never cross this boundary. */
class SupabaseComponent private constructor(
    private val client: SupabaseClient,
    val authGateway: AuthGateway,
    val accountDeletionRepository: AccountDeletionRepository,
    val currentRatingRepository: CurrentRatingRepository,
    val playProfileRepository: PlayProfileRepository,
    private val scope: CoroutineScope,
) : AutoCloseable {
    private val closed = AtomicBoolean(false)
    private val closeScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        scope.cancel()
        closeScope.launch {
            try {
                client.close()
            } finally {
                closeScope.cancel()
            }
        }
    }

    internal companion object {
        fun create(client: SupabaseClient, scope: CoroutineScope): SupabaseComponent = SupabaseComponent(
            client = client,
            authGateway = SupabaseAuthGateway(client),
            accountDeletionRepository = SupabaseAccountDeletionRepository(client),
            currentRatingRepository = SupabaseCurrentRatingRepository(client),
            playProfileRepository = SupabasePlayProfileRepository(client),
            scope = scope,
        )
    }
}

/** Android composition root; callers receive only application-owned ports. */
object SupabaseModule {
    fun create(config: SupabaseConfig? = null, scope: CoroutineScope): Result<SupabaseComponent> =
        SupabaseClientFactory.create(config ?: SupabaseClientFactory.config()).map { client ->
            SupabaseComponent.create(client, scope)
        }
}
