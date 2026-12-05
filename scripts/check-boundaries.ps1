$liveModules = @('feature/match')
foreach ($liveModule in $liveModules) {
    $liveSources = Get-ChildItem -Path "$liveModule/src" -Recurse -File -ErrorAction SilentlyContinue
    $violations = $liveSources | Select-String -Pattern 'analysis|edax|research' -CaseSensitive
    if ($violations) { $violations | ForEach-Object { Write-Error $_.ToString() }; exit 1 }
    $liveBuild = Get-Content "$liveModule/build.gradle.kts" -Raw
    if ($liveBuild -match 'analysis|edax|research') { Write-Error "$liveModule Gradle dependencies must not reference analysis/edax/research"; exit 1 }
}
$gameSources = Get-ChildItem -Path 'core/game/src' -Recurse -File -ErrorAction SilentlyContinue
$gameViolations = $gameSources | Select-String -Pattern 'androidx|android\.content|supabase|webrtc|com\.google\.android' -CaseSensitive
if ($gameViolations) { $gameViolations | ForEach-Object { Write-Error $_.ToString() }; exit 1 }
$gameBuild = Get-Content 'core/game/build.gradle.kts' -Raw
if ($gameBuild -match 'com\.android|analysis|edax|jni') { Write-Error 'core:game must remain pure Kotlin and independent of analysis/native code'; exit 1 }
$analysisApiSources = Get-ChildItem -Path 'analysis/api/src' -Recurse -File -ErrorAction SilentlyContinue
$analysisApiViolations = $analysisApiSources | Select-String -Pattern 'androidx|android\.|analysis\.edax|NativeEdax|jni' -CaseSensitive
if ($analysisApiViolations) { $analysisApiViolations | ForEach-Object { Write-Error "analysis:api leaked Android/Edax/JNI implementation: $_" }; exit 1 }
$reviewSources = Get-ChildItem -Path 'feature/review/src' -Recurse -File -ErrorAction SilentlyContinue
$reviewViolations = $reviewSources | Select-String -Pattern 'analysis\.edax|NativeEdax|org\.webrtc|io\.github\.jan\.supabase' -CaseSensitive
if ($reviewViolations) { $reviewViolations | ForEach-Object { Write-Error "feature:review leaked an implementation SDK: $_" }; exit 1 }
$reviewBuild = Get-Content 'feature/review/build.gradle.kts' -Raw
if ($reviewBuild -match 'analysis:edax' -or $reviewBuild -notmatch 'analysis:api') { Write-Error 'feature:review must depend on analysis:api, never analysis:edax'; exit 1 }
$theorySources = Get-ChildItem -Path 'feature/theory/src' -Recurse -File -ErrorAction SilentlyContinue
$theoryViolations = $theorySources | Select-String -Pattern 'analysis\.edax|NativeEdax|com\.example\.othello\.review|org\.webrtc|io\.github\.jan\.supabase' -CaseSensitive
if ($theoryViolations) { $theoryViolations | ForEach-Object { Write-Error "feature:theory crossed a review or implementation boundary: $_" }; exit 1 }
$theoryBuild = Get-Content 'feature/theory/build.gradle.kts' -Raw
if ($theoryBuild -match 'analysis:edax|feature:review' -or $theoryBuild -notmatch 'analysis:api') { Write-Error 'feature:theory must depend on analysis:api directly and remain independent from review/edax implementations'; exit 1 }
$allSources = Get-ChildItem -Path . -Recurse -File -Include *.kt,*.java -ErrorAction SilentlyContinue |
    Where-Object { $_.FullName -notmatch '[\\/]data[\\/]supabase[\\/]src[\\/]' -and $_.FullName -notmatch '[\\/]transport[\\/]webrtc[\\/]src[\\/]' -and $_.FullName -notmatch '[\\/]build[\\/]' }
$supabaseLeaks = $allSources | Select-String -Pattern 'io\.github\.jan\.supabase' -CaseSensitive
if ($supabaseLeaks) { $supabaseLeaks | ForEach-Object { Write-Error "Supabase SDK leaked outside data:supabase: $_" }; exit 1 }
$webrtcLeaks = $allSources | Select-String -Pattern 'org\.webrtc' -CaseSensitive
if ($webrtcLeaks) { $webrtcLeaks | ForEach-Object { Write-Error "Retired WebRTC SDK must not be imported: $_" }; exit 1 }
$supabaseBuild = Get-Content 'data/supabase/build.gradle.kts' -Raw
if ($supabaseBuild -match '(?m)^\s*api\((platform\(|"io\.github\.jan\.supabase|"io\.ktor)') {
    Write-Error 'Supabase SDK and Ktor dependencies must remain implementation-only'; exit 1
}
$supabaseSource = Get-Content 'data/supabase/src/main/kotlin/com/example/othello/data/supabase/SupabaseContracts.kt' -Raw
$retiredRpc = $supabaseSource | Select-String -Pattern '"(enqueue_or_match(?:_v2)?|claim_active_match_v2|publish_match_signal_v2|get_research_participation_status|set_research_participation|get_research_position|game_records)"'
if ($retiredRpc) {
    Write-Error 'Retired online game, online record, and research endpoints must not be called by Android'; exit 1
}
$designSystemBuild = Get-Content 'core/designsystem/build.gradle.kts' -Raw
if ($designSystemBuild -notmatch 'org\.jetbrains\.kotlin\.plugin\.compose') {
    Write-Error 'core:designsystem must apply the Compose compiler plugin to keep its composable ABI compatible'; exit 1
}
Write-Output 'dependency boundary check passed: live match is analysis/research-free; game/API/review/theory and SDK boundaries are intact'
