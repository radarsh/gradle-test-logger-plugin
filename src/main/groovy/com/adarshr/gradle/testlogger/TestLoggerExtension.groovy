package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.theme.ThemeType
import com.adarshr.gradle.testlogger.util.UnicodeSymbols
import groovy.transform.CompileStatic
import groovy.transform.PackageScope
import org.gradle.api.Project
import org.gradle.api.logging.LogLevel
import org.gradle.api.provider.Property
import org.gradle.api.provider.Provider
import org.gradle.api.provider.ProviderFactory
import org.gradle.api.provider.SetProperty
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.logging.TestLogEvent

import static com.adarshr.gradle.testlogger.theme.ThemeType.STANDARD
import static org.gradle.api.logging.LogLevel.LIFECYCLE
import static org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
import static org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_ERROR
import static org.gradle.api.tasks.testing.logging.TestLogEvent.STANDARD_OUT

@CompileStatic
@SuppressWarnings('unused')
class TestLoggerExtension implements TestLoggerSettings {

    private final Property<ThemeType> theme
    private final Property<LogLevel> logLevel
    private final Property<Boolean> showExceptions
    private final Property<Boolean> showCauses
    private final Property<Boolean> showStackTraces
    private final Property<Boolean> showFullStackTraces
    private final Property<Long> slowThreshold
    private final Property<Boolean> showSummary
    private final Property<Boolean> showStatistics
    private final Property<Boolean> showAggregateSummary
    private final Property<Boolean> showStandardStreams
    private final Property<Boolean> showPassedStandardStreams
    private final Property<Boolean> showSkippedStandardStreams
    private final Property<Boolean> showFailedStandardStreams
    private final Property<Boolean> showPassed
    private final Property<Boolean> showSkipped
    private final Property<Boolean> showFailed
    private final Property<Boolean> showSimpleNames
    private final Property<Boolean> showOnlySlow
    private final Property<Boolean> supportIntelliJConsole
    private final SetProperty<TestLogEvent> originalTestLoggingEvents
    private final TestLoggerExtension projectExtension
    private final ProviderFactory providers
    private final AbstractTestTask test

    TestLoggerExtension(Project project, AbstractTestTask test = null) {
        this.theme = project.objects.property(ThemeType)
        this.logLevel = project.objects.property(LogLevel)
        this.showExceptions = project.objects.property(Boolean)
        this.showCauses = project.objects.property(Boolean)
        this.showStackTraces = project.objects.property(Boolean)
        this.showFullStackTraces = project.objects.property(Boolean)
        this.slowThreshold = project.objects.property(Long)
        this.showSummary = project.objects.property(Boolean)
        this.showStatistics = project.objects.property(Boolean)
        this.showAggregateSummary = project.objects.property(Boolean)
        this.showStandardStreams = project.objects.property(Boolean)
        this.showPassedStandardStreams = project.objects.property(Boolean)
        this.showSkippedStandardStreams = project.objects.property(Boolean)
        this.showFailedStandardStreams = project.objects.property(Boolean)
        this.showPassed = project.objects.property(Boolean)
        this.showSkipped = project.objects.property(Boolean)
        this.showFailed = project.objects.property(Boolean)
        this.showSimpleNames = project.objects.property(Boolean)
        this.showOnlySlow = project.objects.property(Boolean)
        this.supportIntelliJConsole = project.objects.property(Boolean)
        this.originalTestLoggingEvents = project.objects.setProperty(TestLogEvent)
        this.projectExtension = project.extensions.findByType(TestLoggerExtension)
        this.providers = project.providers
        this.test = test
    }

    ThemeType getTheme() {
        providers.systemProperty('testlogger.theme')
            .map { ThemeType.fromName(it) }
            .orElse(theme)
            .orElse(projectExtension.@theme)
            .getOrElse(STANDARD)
    }

    LogLevel getLogLevel() {
        providers.systemProperty('testlogger.logLevel')
            .map { LogLevel.valueOf(it.toUpperCase()) }
            .orElse(logLevel)
            .orElse(projectExtension.@logLevel)
            .getOrElse(LIFECYCLE)
    }

    Boolean getShowExceptions() {
        providers.systemProperty('testlogger.showExceptions')
            .map { Boolean.valueOf(it) }
            .orElse(showExceptions)
            .orElse(projectExtension.@showExceptions)
            .orElse(providers.provider {
                test.testLogging.showExceptions
            })
            .getOrElse(true)
    }

    Boolean getShowCauses() {
        providers.systemProperty('testlogger.showCauses')
            .map { Boolean.valueOf(it) }
            .orElse(showCauses)
            .orElse(projectExtension.@showCauses)
            .orElse(providers.provider {
                test.testLogging.showCauses
            })
            .getOrElse(true)
    }

    Boolean getShowStackTraces() {
        providers.systemProperty('testlogger.showStackTraces')
            .map { Boolean.valueOf(it) }
            .orElse(showStackTraces)
            .orElse(projectExtension.@showStackTraces)
            .orElse(providers.provider {
                test.testLogging.showStackTraces
            })
            .getOrElse(true)
    }

    Boolean getShowFullStackTraces() {
        providers.systemProperty('testlogger.showFullStackTraces')
            .map { Boolean.valueOf(it) }
            .orElse(showFullStackTraces)
            .orElse(projectExtension.@showFullStackTraces)
            .orElse(providers.provider {
                test.testLogging.showStackTraces && test.testLogging.exceptionFormat == FULL ?: null
            })
            .getOrElse(false)
    }

    Long getSlowThreshold() {
        providers.systemProperty('testlogger.slowThreshold')
            .map { Long.valueOf(it) }
            .orElse(slowThreshold)
            .orElse(projectExtension.@slowThreshold)
            .getOrElse(2000L)
    }

    Boolean getShowSummary() {
        providers.systemProperty('testlogger.showSummary')
            .map { Boolean.valueOf(it) }
            .orElse(showSummary)
            .orElse(projectExtension.@showSummary)
            .getOrElse(true)
    }

    Boolean getShowStatistics() {
        providers.systemProperty('testlogger.showStatistics')
            .map { Boolean.valueOf(it) }
            .orElse(showStatistics)
            .orElse(projectExtension.@showStatistics)
            .getOrElse(true)
    }

    Boolean getShowAggregateSummary() {
        providers.systemProperty('testlogger.showAggregateSummary')
            .map { Boolean.valueOf(it) }
            .orElse(showAggregateSummary)
            .orElse(projectExtension.@showAggregateSummary)
            .getOrElse(true)
    }

    Boolean getShowStandardStreams() {
        providers.systemProperty('testlogger.showStandardStreams')
            .map { Boolean.valueOf(it) }
            .orElse(showStandardStreams)
            .orElse(projectExtension.@showStandardStreams)
            .orElse(providers.provider {
                originalTestLoggingEvents.get().contains(STANDARD_OUT) &&
                    originalTestLoggingEvents.get().contains(STANDARD_ERROR)
            })
            .getOrElse(false)
    }

    Boolean getShowPassedStandardStreams() {
        providers.systemProperty('testlogger.showPassedStandardStreams')
            .map { Boolean.valueOf(it) }
            .orElse(showPassedStandardStreams)
            .orElse(projectExtension.@showPassedStandardStreams)
            .getOrElse(true)
    }

    Boolean getShowSkippedStandardStreams() {
        providers.systemProperty('testlogger.showSkippedStandardStreams')
            .map { Boolean.valueOf(it) }
            .orElse(showSkippedStandardStreams)
            .orElse(projectExtension.@showSkippedStandardStreams)
            .getOrElse(true)
    }

    Boolean getShowFailedStandardStreams() {
        providers.systemProperty('testlogger.showFailedStandardStreams')
            .map { Boolean.valueOf(it) }
            .orElse(showFailedStandardStreams)
            .orElse(projectExtension.@showFailedStandardStreams)
            .getOrElse(true)
    }

    Boolean getShowPassed() {
        providers.systemProperty('testlogger.showPassed')
            .map { Boolean.valueOf(it) }
            .orElse(showPassed)
            .orElse(projectExtension.@showPassed)
            .getOrElse(true)
    }

    Boolean getShowSkipped() {
        providers.systemProperty('testlogger.showSkipped')
            .map { Boolean.valueOf(it) }
            .orElse(showSkipped)
            .orElse(projectExtension.@showSkipped)
            .getOrElse(true)
    }

    Boolean getShowFailed() {
        providers.systemProperty('testlogger.showFailed')
            .map { Boolean.valueOf(it) }
            .orElse(showFailed)
            .orElse(projectExtension.@showFailed)
            .getOrElse(true)
    }

    Boolean getShowSimpleNames() {
        providers.systemProperty('testlogger.showSimpleNames')
            .map { Boolean.valueOf(it) }
            .orElse(showSimpleNames)
            .orElse(projectExtension.@showSimpleNames)
            .getOrElse(false)
    }

    Boolean getShowOnlySlow() {
        providers.systemProperty('testlogger.showOnlySlow')
            .map { Boolean.valueOf(it) }
            .orElse(showOnlySlow)
            .orElse(projectExtension.@showOnlySlow)
            .getOrElse(false)
    }

    Boolean getSupportIntelliJConsole() {
        providers.systemProperty('testlogger.supportIntelliJConsole')
            .map { Boolean.valueOf(it) }
            .orElse(supportIntelliJConsole)
            .orElse(projectExtension.@supportIntelliJConsole)
            .getOrElse(true)
    }

    /**
     * Not configurable: detected from the operating system and terminal, see {@link UnicodeSymbols}.
     */
    Boolean getUnicodeSymbols() {
        UnicodeSymbols.isSupported(providers)
    }

    @PackageScope
    Provider<ThemeType> projectThemeProvider() {
        providers.systemProperty('testlogger.theme')
            .map { ThemeType.fromName(it) }
            .orElse(theme)
            .orElse(STANDARD)
    }

    @PackageScope
    Provider<LogLevel> projectLogLevelProvider() {
        providers.systemProperty('testlogger.logLevel')
            .map { LogLevel.valueOf(it.toUpperCase()) }
            .orElse(logLevel)
            .orElse(LIFECYCLE)
    }

    @PackageScope
    Provider<Boolean> projectShowAggregateSummaryProvider() {
        providers.systemProperty('testlogger.showAggregateSummary')
            .map { Boolean.valueOf(it) }
            .orElse(showAggregateSummary)
            .orElse(true)
    }

    @PackageScope
    void setOriginalTestLoggingEvents(Set<TestLogEvent> events) {
        this.originalTestLoggingEvents.value(events).finalizeValue()
    }

    /**
     * Test logger theme. Defaults to {@code 'standard'}.
     *
     * @param theme the theme name, e.g. {@code 'mocha'}
     */
    void setTheme(String theme) {
        this.theme.set(ThemeType.fromName(theme))
    }

    /**
     * Test logger theme. Defaults to {@link ThemeType#STANDARD}.
     *
     * @param theme the theme
     */
    void setTheme(ThemeType theme) {
        this.theme.set(theme)
    }

    /**
     * Log level used to print the messages. Defaults to {@code 'lifecycle'}.
     *
     * @param logLevel the log level name, e.g. {@code 'quiet'}
     */
    void setLogLevel(String logLevel) {
        this.logLevel.set(LogLevel.valueOf(logLevel.toUpperCase()))
    }

    /**
     * Log level used to print the messages. Defaults to {@link LogLevel#LIFECYCLE}.
     *
     * @param logLevel the log level
     */
    void setLogLevel(LogLevel logLevel) {
        this.logLevel.set(logLevel)
    }

    /**
     * Whether exception information is to be shown. Defaults to true.
     */
    void setShowExceptions(Boolean showExceptions) {
        this.showExceptions.set(showExceptions)
    }

    /**
     * Whether causes of exceptions are to be shown. Defaults to true.
     */
    void setShowCauses(Boolean showCauses) {
        this.showCauses.set(showCauses)
    }

    /**
     * Whether exception stack traces are to be shown. Defaults to true.
     */
    void setShowStackTraces(Boolean showStackTraces) {
        this.showStackTraces.set(showStackTraces)
    }

    /**
     * Whether full (unfiltered) stack traces are to be shown. Defaults to false.
     */
    void setShowFullStackTraces(Boolean showFullStackTraces) {
        this.showFullStackTraces.set(showFullStackTraces)
    }

    /**
     * Threshold in milliseconds to highlight slow tests. Defaults to 2000 milliseconds.
     */
    void setSlowThreshold(Long slowThreshold) {
        this.slowThreshold.set(slowThreshold)
    }

    /**
     * Whether a summary of tests is shown in the end. Defaults to true.
     */
    void setShowSummary(Boolean showSummary) {
        this.showSummary.set(showSummary)
    }

    /**
     * Whether test statistics are shown in the end. Defaults to true.
     */
    void setShowStatistics(Boolean showStatistics) {
        this.showStatistics.set(showStatistics)
    }

    /**
     * Whether a combined summary of all test tasks is shown at the end of the build. Only printed when two or more
     * test tasks ran. Takes effect when set on the root project or as a system property. Defaults to true.
     */
    void setShowAggregateSummary(Boolean showAggregateSummary) {
        this.showAggregateSummary.set(showAggregateSummary)
    }

    /**
     * Whether standard streams are to be shown. Defaults to false.
     */
    void setShowStandardStreams(Boolean showStandardStreams) {
        this.showStandardStreams.set(showStandardStreams)
    }

    /**
     * Whether standard streams for passed tests are to be shown. Defaults to true.
     */
    void setShowPassedStandardStreams(Boolean showPassedStandardStreams) {
        this.showPassedStandardStreams.set(showPassedStandardStreams)
    }

    /**
     * Whether standard streams for skipped tests are to be shown. Defaults to true.
     */
    void setShowSkippedStandardStreams(Boolean showSkippedStandardStreams) {
        this.showSkippedStandardStreams.set(showSkippedStandardStreams)
    }

    /**
     * Whether standard streams for failed tests are to be shown. Defaults to true.
     */
    void setShowFailedStandardStreams(Boolean showFailedStandardStreams) {
        this.showFailedStandardStreams.set(showFailedStandardStreams)
    }

    /**
     * Whether passed tests should be shown. Defaults to true.
     */
    void setShowPassed(Boolean showPassed) {
        this.showPassed.set(showPassed)
    }

    /**
     * Whether skipped tests should be shown. Defaults to true.
     */
    void setShowSkipped(Boolean showSkipped) {
        this.showSkipped.set(showSkipped)
    }

    /**
     * Whether failed tests should be shown. Defaults to true.
     */
    void setShowFailed(Boolean showFailed) {
        this.showFailed.set(showFailed)
    }

    /**
     * Whether simple class names should be used for displaying test suites. Defaults to false.
     */
    void setShowSimpleNames(Boolean showSimpleNames) {
        this.showSimpleNames.set(showSimpleNames)
    }

    /**
     * Whether only slow tests should be shown. Defaults to false.
     */
    void setShowOnlySlow(Boolean showOnlySlow) {
        this.showOnlySlow.set(showOnlySlow)
    }

    /**
     * Whether to make IntelliJ IDEA's test console render colours, when IntelliJ runs a test task. Defaults to true.
     */
    void setSupportIntelliJConsole(Boolean supportIntelliJConsole) {
        this.supportIntelliJConsole.set(supportIntelliJConsole)
    }
}
