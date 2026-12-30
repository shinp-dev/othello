package com.example.othello.study

internal enum class StudyDestination {
    STUDY_HOME,
    TWO_PLAYER,
    MORE,
    GAME_RECORDS,
    POSITION_REVIEW_HOME,
    POSITION_REVIEW_INPUT,
    POSITION_REVIEW,
    THEORY_EXPLORATION,
    REVIEW,
    MATCH_SETTINGS,
    REVIEW_SETTINGS,
    COMMON_SETTINGS,
    ABOUT,
    OSS_LICENSES,
    EDAX_LICENSE,
    OTHER_OSS_LICENSES,
}

internal fun backDestination(
    current: StudyDestination,
    commonSettingsParent: StudyDestination = StudyDestination.STUDY_HOME,
): StudyDestination? = when (current) {
    StudyDestination.STUDY_HOME -> null
    StudyDestination.TWO_PLAYER,
    StudyDestination.MORE,
    StudyDestination.GAME_RECORDS,
    StudyDestination.THEORY_EXPLORATION,
    StudyDestination.MATCH_SETTINGS,
    StudyDestination.REVIEW_SETTINGS,
    StudyDestination.POSITION_REVIEW_HOME -> StudyDestination.STUDY_HOME
    StudyDestination.POSITION_REVIEW_INPUT,
    StudyDestination.POSITION_REVIEW -> StudyDestination.POSITION_REVIEW_HOME
    StudyDestination.REVIEW -> StudyDestination.GAME_RECORDS
    StudyDestination.ABOUT -> StudyDestination.MORE
    StudyDestination.COMMON_SETTINGS -> commonSettingsParent
    StudyDestination.OSS_LICENSES -> StudyDestination.ABOUT
    StudyDestination.EDAX_LICENSE,
    StudyDestination.OTHER_OSS_LICENSES -> StudyDestination.OSS_LICENSES
}
