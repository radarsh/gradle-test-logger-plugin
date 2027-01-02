package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.theme.ThemeType
import groovy.transform.CompileStatic
import groovy.transform.Immutable
import org.gradle.api.logging.LogLevel

/**
 * Immutable snapshot of {@link TestLoggerSettings}, serializable by the configuration cache.
 *
 * Holds only plain values: no Gradle model objects, closures or class loader references.
 */
@CompileStatic
@Immutable
class ResolvedTestLoggerSettings implements TestLoggerSettings {

    ThemeType theme
    LogLevel logLevel
    Boolean showExceptions
    Boolean showCauses
    Boolean showStackTraces
    Boolean showFullStackTraces
    Long slowThreshold
    Boolean showSummary
    Boolean showStatistics
    Boolean showStandardStreams
    Boolean showPassedStandardStreams
    Boolean showSkippedStandardStreams
    Boolean showFailedStandardStreams
    Boolean showPassed
    Boolean showSkipped
    Boolean showFailed
    Boolean showSimpleNames
    Boolean showOnlySlow
    Boolean unicodeSymbols
    String taskPath
    Boolean intellijTestConsole

    /**
     * Copies every value from {@code testLoggerSettings}, using {@code resolvedTheme} in place of the configured theme
     * (which may have been overridden for plain console output or parallel execution).
     */
    static ResolvedTestLoggerSettings from(TestLoggerSettings testLoggerSettings, ThemeType resolvedTheme, String taskPath, boolean intellijTestConsole = false) {
        new ResolvedTestLoggerSettings(
            theme: resolvedTheme,
            logLevel: testLoggerSettings.logLevel,
            showExceptions: testLoggerSettings.showExceptions,
            showCauses: testLoggerSettings.showCauses,
            showStackTraces: testLoggerSettings.showStackTraces,
            showFullStackTraces: testLoggerSettings.showFullStackTraces,
            slowThreshold: testLoggerSettings.slowThreshold,
            showSummary: testLoggerSettings.showSummary,
            showStatistics: testLoggerSettings.showStatistics,
            showStandardStreams: testLoggerSettings.showStandardStreams,
            showPassedStandardStreams: testLoggerSettings.showPassedStandardStreams,
            showSkippedStandardStreams: testLoggerSettings.showSkippedStandardStreams,
            showFailedStandardStreams: testLoggerSettings.showFailedStandardStreams,
            showPassed: testLoggerSettings.showPassed,
            showSkipped: testLoggerSettings.showSkipped,
            showFailed: testLoggerSettings.showFailed,
            showSimpleNames: testLoggerSettings.showSimpleNames,
            showOnlySlow: testLoggerSettings.showOnlySlow,
            unicodeSymbols: testLoggerSettings.unicodeSymbols,
            taskPath: taskPath,
            intellijTestConsole: intellijTestConsole
        )
    }
}
