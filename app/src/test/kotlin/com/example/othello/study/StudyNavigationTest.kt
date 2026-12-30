package com.example.othello.study

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class StudyNavigationTest {
    @Test
    fun deepHomeIsTheOnlyStudyTopLevelDestination() {
        assertNull(backDestination(StudyDestination.STUDY_HOME))
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.MORE))
    }

    @Test
    fun deepFeatureScreensReturnToTheMergedHome() {
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.TWO_PLAYER))
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.GAME_RECORDS))
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.POSITION_REVIEW_HOME))
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.THEORY_EXPLORATION))
        assertEquals(StudyDestination.POSITION_REVIEW_HOME, backDestination(StudyDestination.POSITION_REVIEW_INPUT))
        assertEquals(StudyDestination.POSITION_REVIEW_HOME, backDestination(StudyDestination.POSITION_REVIEW))
        assertEquals(
            StudyDestination.GAME_RECORDS,
            backDestination(StudyDestination.REVIEW),
        )
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.MATCH_SETTINGS))
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.REVIEW_SETTINGS))
        assertEquals(StudyDestination.STUDY_HOME, backDestination(StudyDestination.COMMON_SETTINGS))
        assertEquals(StudyDestination.MORE, backDestination(StudyDestination.ABOUT))
        assertEquals(StudyDestination.ABOUT, backDestination(StudyDestination.OSS_LICENSES))
    }

    @Test
    fun commonSettingsReturnsToTheScreenThatOpenedIt() {
        assertEquals(
            StudyDestination.REVIEW,
            backDestination(StudyDestination.COMMON_SETTINGS, commonSettingsParent = StudyDestination.REVIEW),
        )
        assertEquals(
            StudyDestination.POSITION_REVIEW,
            backDestination(
                StudyDestination.COMMON_SETTINGS,
                commonSettingsParent = StudyDestination.POSITION_REVIEW,
            ),
        )
        assertEquals(
            StudyDestination.THEORY_EXPLORATION,
            backDestination(
                StudyDestination.COMMON_SETTINGS,
                commonSettingsParent = StudyDestination.THEORY_EXPLORATION,
            ),
        )
    }
}
