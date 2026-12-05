package com.example.othello

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

private val BookInk = Color(0xFF222922)
private val BookCream = Color(0xFFF1E9D6)
private val BookNight = Color(0xFF111616)
private val BookGold = Color(0xFFD6BA80)
private val BookCaption = Color(0xFF555C4D)
private val BookPhotoMat = Color(0xFF2A322D)

internal interface PhotobookCoverSource {
    fun cachedIndex(): Map<String, String>?
    fun cachedCover(url: String): Bitmap?
    suspend fun index(): Map<String, String>
    suspend fun cover(url: String): Bitmap?
}

internal object OpponentPhotobookMedia : PhotobookCoverSource {
    private const val root =
        "https://raw.githubusercontent.com/shinp-dev/chanriva-content/main/opponents/photobook/"
    private const val maxIndex = 32 * 1024
    private const val maxImage = 2 * 1024 * 1024
    private val idPattern = Regex("[a-z0-9]+(?:-[a-z0-9]+)*")
    private val pathPattern = Regex("covers/[a-z0-9]+(?:-[a-z0-9]+)*-v[1-9][0-9]{0,5}\\.webp")
    private val animalPathPattern = Regex("animals/([a-z0-9]+(?:-[a-z0-9]+)*)-v[1-9][0-9]{0,5}\\.webp")
    private data class Catalog<T>(val entries: Map<String, T>, val expiresAt: Long)
    @Volatile private var catalog: Catalog<String>? = null
    @Volatile private var animalCatalog: Catalog<List<String>>? = null
    private val catalogLock = Mutex()
    private val animalCatalogLock = Mutex()
    private val coverLock = Mutex()
    private val coversInMemory = object : LruCache<String, Bitmap>(20 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }
    private val client = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false)
        .callTimeout(7, TimeUnit.SECONDS).connectTimeout(3, TimeUnit.SECONDS)
        .readTimeout(4, TimeUnit.SECONDS).build()

    fun acceptsCover(url: String): Boolean =
        url.length <= 240 && url.startsWith(root) && pathPattern.matches(url.removePrefix(root))

    fun parseIndex(json: String): Map<String, String> {
        if (json.toByteArray(Charsets.UTF_8).size > maxIndex) return emptyMap()
        return runCatching {
            val doc = JSONObject(json)
            if (doc.opt("schemaVersion") != 1) return emptyMap()
            val covers = doc.optJSONObject("covers") ?: return emptyMap()
            if (covers.length() > 128) return emptyMap()
            buildMap {
                covers.keys().forEach { id ->
                    val url = covers.opt(id) as? String ?: return@forEach
                    if (id.length <= 80 && idPattern.matches(id) && acceptsCover(url)) put(id, url)
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun acceptsAnimalPhoto(url: String): Boolean =
        url.length <= 240 && url.startsWith(root) && animalPathPattern.matches(url.removePrefix(root))

    private fun animalPhotoOwner(url: String): String? {
        val path = url.removePrefix(root).removePrefix("animals/")
        return LegacyAnimalPlayerIds.sortedByDescending(String::length).firstOrNull { path.startsWith("$it-") }
    }

    fun parseAnimalIndex(json: String): Map<String, List<String>> {
        if (json.toByteArray(Charsets.UTF_8).size > maxIndex) return emptyMap()
        return runCatching {
            val doc = JSONObject(json)
            if (doc.opt("schemaVersion") != 1) return emptyMap()
            val players = doc.optJSONObject("players") ?: return emptyMap()
            if (players.length() > 32) return emptyMap()
            buildMap {
                players.keys().forEach { id ->
                    if (id !in LegacyAnimalPlayerIds) return@forEach
                    val photos = players.optJSONArray(id) ?: return@forEach
                    if (photos.length() > 8) return@forEach
                    val accepted = (0 until photos.length()).mapNotNull { slot ->
                        (photos.opt(slot) as? String)?.takeIf {
                            acceptsAnimalPhoto(it) && animalPhotoOwner(it) == id
                        }
                    }.distinct()
                    if (accepted.isNotEmpty()) put(id, accepted)
                }
            }
        }.getOrDefault(emptyMap())
    }

    suspend fun animalIndex(): Map<String, List<String>> = withContext(Dispatchers.IO) {
        animalCatalogLock.withLock {
            val now = android.os.SystemClock.elapsedRealtime()
            animalCatalog?.takeIf { now < it.expiresAt }?.let { return@withLock it.entries }
            val next = runCatching {
                download(root + "animals.json", maxIndex)?.decodeToString()?.let(::parseAnimalIndex)
            }.getOrNull().orEmpty()
            animalCatalog = Catalog(next, now + if (next.isEmpty()) 15_000L else 300_000L)
            next
        }
    }

    override suspend fun index(): Map<String, String> = withContext(Dispatchers.IO) {
        catalogLock.withLock {
            val now = android.os.SystemClock.elapsedRealtime()
            catalog?.takeIf { now < it.expiresAt }?.let { return@withLock it.entries }
            val next = runCatching {
                download(root + "index.json", maxIndex)?.decodeToString()?.let(::parseIndex)
            }.getOrNull().orEmpty()
            val ttlMs = if (next.isEmpty()) 15_000L else 300_000L
            catalog = Catalog(next, now + ttlMs)
            next
        }
    }

    override suspend fun cover(url: String): Bitmap? = withContext(Dispatchers.IO) {
        if (!acceptsCover(url) && !acceptsAnimalPhoto(url)) return@withContext null
        coverLock.withLock {
            coversInMemory.get(url)?.let { return@withLock it }
            val image = runCatching {
                val bytes = download(url, maxImage) ?: return@runCatching null
                if (bytes.size < 12 || bytes.decodeToString(0, 4) != "RIFF" ||
                    bytes.decodeToString(8, 12) != "WEBP"
                ) return@runCatching null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth !in 1..2400 || bounds.outHeight !in 1..3200 ||
                    bounds.outWidth.toLong() * bounds.outHeight > 5_000_000L
                ) return@runCatching null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
            if (image != null) coversInMemory.put(url, image)
            image
        }
    }

    override fun cachedIndex(): Map<String, String>? =
        catalog?.takeIf { android.os.SystemClock.elapsedRealtime() < it.expiresAt }?.entries

    override fun cachedCover(url: String): Bitmap? = coversInMemory.get(url)

    fun cachedFor(packId: String): Bitmap? =
        catalog?.entries?.get(packId)?.let(::cachedCover)

    private fun download(url: String, max: Int): ByteArray? {
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            if (!response.isSuccessful) return null
            val body = response.body ?: return null
            if (body.contentLength() > max) return null
            val source = body.source()
            if (source.request(max.toLong() + 1)) return null
            return source.readByteArray()
        }
    }
}

@Composable
private fun PhotobookHomeLayout(content: @Composable ColumnScope.(Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(BookNight).statusBarsPadding().navigationBarsPadding().testTag("photobook-home")) {
        val plateHeight = (maxHeight * 0.46f).coerceIn(235.dp, 460.dp)
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 21.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(appString(R.string.standard_home_heading), Modifier.semantics { heading() },
                    color = BookCream, fontFamily = FontFamily.Serif, style = MaterialTheme.typography.titleMedium)
                Text("PHOTOBOOK", color = BookGold, fontSize = 10.sp, letterSpacing = 2.sp)
            }
            content(plateHeight)
        }
    }
}

@Composable
internal fun StandardPhotobookEntryPlaceholder(
    state: StandardBootstrapState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    PhotobookHomeLayout { plateHeight ->
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(8.dp)).background(BookCream).testTag("photobook-entry-loading")) {
            Box(Modifier.fillMaxWidth().height(plateHeight).background(BookPhotoMat),
                contentAlignment = Alignment.Center) {
                if (state !is StandardBootstrapState.Failed) {
                    CircularProgressIndicator(color = BookGold, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                }
            }
            Text(
                appString(if (state is StandardBootstrapState.Failed) R.string.standard_bootstrap_failed
                     else R.string.standard_bootstrap_preparing),
                color = BookInk,
                modifier = Modifier.padding(horizontal = 19.dp, vertical = 13.dp),
            )
        }
        if (state is StandardBootstrapState.Failed) {
            TextButton(onClick = onRetry, colors = ButtonDefaults.textButtonColors(contentColor = BookGold)) {
                Text(appString(R.string.retry))
            }
        }
        TextButton(onClick = onBack, colors = ButtonDefaults.textButtonColors(contentColor = BookGold)) {
            Text(appString(R.string.back))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun StandardPhotobook(
    opponents: OpponentPackSnapshot,
    onPackSelected: (String) -> Unit,
    onWinningTips: () -> Unit,
    initialPackId: String?,
    loadRemoteCovers: Boolean,
    coverSource: PhotobookCoverSource,
) {
    val packs = opponents.visiblePacks()
    val covers by produceState<Map<String, String>?>(
        if (loadRemoteCovers) coverSource.cachedIndex() else emptyMap(), coverSource, loadRemoteCovers,
    ) {
        if (loadRemoteCovers) value = coverSource.index()
    }
    val start = packs.indexOfFirst { it.definition.id == initialPackId }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = start) { packs.size }
    val scope = rememberCoroutineScope()
    PhotobookHomeLayout { plateHeight ->
        if (packs.isNotEmpty()) {
            HorizontalPager(
                state = pager,
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().testTag("photobook-pager"),
                key = { packs[it].definition.id },
                beyondViewportPageCount = 1,
                verticalAlignment = Alignment.Top,
            ) { page ->
                val pack = packs[page]
                PhotobookLeaf(
                    pack, page + 1, covers?.get(pack.definition.id),
                    indexReady = covers != null, height = plateHeight, coverSource = coverSource,
                ) {
                    onPackSelected(pack.definition.id)
                }
            }
            if (packs.size > 1) {
                Row(
                    Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { scope.launch { pager.scrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } },
                        enabled = pager.currentPage > 0,
                        colors = ButtonDefaults.textButtonColors(contentColor = BookGold, disabledContentColor = BookGold.copy(alpha = 0.42f)),
                        modifier = Modifier.testTag("photobook-previous"),
                    ) { Text(appString(R.string.standard_photobook_previous)) }
                    Text(appString(R.string.standard_photobook_page, pager.currentPage + 1, packs.size),
                        color = BookCream, style = MaterialTheme.typography.labelMedium)
                    TextButton(
                        onClick = { scope.launch { pager.scrollToPage((pager.currentPage + 1).coerceAtMost(packs.lastIndex)) } },
                        enabled = pager.currentPage < packs.lastIndex,
                        colors = ButtonDefaults.textButtonColors(contentColor = BookGold, disabledContentColor = BookGold.copy(alpha = 0.42f)),
                        modifier = Modifier.testTag("photobook-next"),
                    ) { Text(appString(R.string.standard_photobook_next)) }
                }
            }
        } else {
            Text(appString(R.string.opponent_pack_unavailable), Modifier.padding(24.dp), color = BookCream)
        }
        TextButton(onClick = onWinningTips, modifier = Modifier.testTag("photobook-tips"),
            colors = ButtonDefaults.textButtonColors(contentColor = BookGold)) {
            Text(appString(R.string.standard_winning_tips_title))
        }
    }
}

@Composable
private fun PhotobookLeaf(
    pack: InstalledOpponentPack,
    number: Int,
    url: String?,
    indexReady: Boolean,
    height: Dp,
    coverSource: PhotobookCoverSource,
    open: () -> Unit,
) {
    val definition = pack.definition
    val (title, caption, backdrop) = when (definition.id) {
        "animal" -> Triple(
            appString(R.string.standard_home_animals_title),
            appString(R.string.standard_home_animals_supporting), R.drawable.card_animals_bg,
        )
        "lione-boss" -> Triple(
            appString(R.string.standard_home_king_title),
            appString(R.string.standard_home_king_supporting), R.drawable.card_lion_bg,
        )
        else -> Triple(
            opponentText(definition.title), opponentText(definition.description), R.drawable.standard_screen_bg,
        )
    }
    // Do not flash the legacy banner before the CMS has answered, or on warm entry.
    // Keep this plate in place and only use the offline illustration after a miss/failure.
    val (bitmap, coverReady) = key(coverSource, url) {
        val cached = remember { url?.let(coverSource::cachedCover) }
        produceState(cached to (cached != null || url == null)) {
            if (cached == null && url != null) value = coverSource.cover(url) to true
        }.value
    }
    val isLoading = !indexReady || !coverReady
    val label = appString(R.string.standard_photobook_open, title)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(8.dp)).background(BookCream)) {
        Box(
            Modifier.fillMaxWidth().height(height)
                .testTag("photobook-cover-${definition.id}")
                .clickable(role = Role.Button, onClick = open)
                .semantics { contentDescription = label },
        ) {
            if (bitmap != null) {
                Image(remember(bitmap) { bitmap.asImageBitmap() }, null,
                    Modifier.fillMaxSize().testTag("photobook-remote-${definition.id}"), contentScale = ContentScale.Crop)
            } else if (isLoading) {
                Spacer(Modifier.fillMaxSize().background(BookPhotoMat).testTag("photobook-loading-${definition.id}"))
            } else {
                Image(painterResource(backdrop), null,
                    Modifier.fillMaxSize().testTag("photobook-fallback-${definition.id}"), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Color(0x30101615)))
                AsyncImage(model = pack.image(definition.banner), contentDescription = null,
                    modifier = Modifier.fillMaxSize().padding(12.dp), contentScale = ContentScale.Fit)
            }
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0x10101210), Color.Transparent, Color(0x260C1110))),
            ))
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 13.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(appString(R.string.standard_photobook_edition), color = BookCaption,
                    style = MaterialTheme.typography.labelSmall, letterSpacing = 1.sp)
                Text(number.toString().padStart(2, '0'), color = BookCaption, style = MaterialTheme.typography.labelSmall)
            }
            Text(title, Modifier.padding(top = 5.dp).semantics { heading() }, color = BookInk,
                fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.headlineMedium)
            Text(caption, Modifier.padding(top = 5.dp, bottom = 8.dp),
                color = BookCaption, style = MaterialTheme.typography.bodyMedium)
            Button(open, modifier = Modifier.testTag("photobook-open-${definition.id}"),
                colors = ButtonDefaults.buttonColors(containerColor = BookInk, contentColor = BookCream)) {
                Text(appString(R.string.standard_photobook_enter))
            }
        }
    }
}

/** The local scene is ambient only; the original board and controls stay on top. */
@Composable
internal fun StandardPhotobookAtmosphere(pack: InstalledOpponentPack, foregroundAlpha: Float) {
    val id = pack.definition.id
    val photo by produceState(OpponentPhotobookMedia.cachedFor(id), id) {
        value = OpponentPhotobookMedia.index()[id]?.let { OpponentPhotobookMedia.cover(it) }
    }
    val bitmap = photo
    Box(Modifier.fillMaxSize().background(BookNight)) {
        if (bitmap == null) {
            AsyncImage(model = pack.image(pack.definition.banner), contentDescription = null,
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Image(remember(bitmap) { bitmap.asImageBitmap() }, null,
                Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Box(Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(BookNight.copy(alpha = foregroundAlpha),
                BookNight.copy(alpha = (foregroundAlpha + 0.12f).coerceAtMost(1f)), BookNight)),
        ))
    }
}
