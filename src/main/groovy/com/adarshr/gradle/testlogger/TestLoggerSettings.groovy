package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.theme.ThemeType
import org.gradle.api.logging.LogLevel

/**
 * Read-only view of the resolved test logger settings used while tests run.
 *
 * Implemented by {@link TestLoggerExtension} at configuration time and by {@link ResolvedTestLoggerSettings} at
 * execution time, so that nothing holding a reference to the settings needs to keep Gradle model objects alive.
 */
interface TestLoggerSettings {

    ThemeType getTheme()

    LogLevel getLogLevel()

    Boolean getShowExceptions()

    Boolean getShowCauses()

    Boolean getShowStackTraces()

    Boolean getShowFullStackTraces()

    Long getSlowThreshold()

    Boolean getShowSummary()

    Boolean getShowStatistics()

    Boolean getShowStandardStreams()

    Boolean getShowPassedStandardStreams()

    Boolean getShowSkippedStandardStreams()

    Boolean getShowFailedStandardStreams()

    Boolean getShowPassed()

    Boolean getShowSkipped()

    Boolean getShowFailed()

    Boolean getShowSimpleNames()

    Boolean getShowOnlySlow()

    /**
     * Whether the {@code mocha} themes print Unicode symbols such as {@code ✔} and {@code ✘}, as opposed to the
     * {@code √} and {@code X} fallbacks.
     */
    Boolean getUnicodeSymbols()
}
