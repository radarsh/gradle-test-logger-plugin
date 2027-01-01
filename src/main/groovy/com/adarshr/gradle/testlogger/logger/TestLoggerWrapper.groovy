package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.ResolvedTestLoggerSettings
import com.adarshr.gradle.testlogger.theme.Theme
import com.adarshr.gradle.testlogger.theme.ThemeFactory
import groovy.transform.CompileStatic
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Provider

/**
 * Test listener registered on each test task (any {@code AbstractTestTask}).
 *
 * Only holds providers, which the configuration cache can store. The real logger is created on the first
 * callback during execution and is transient, so it is never serialized.
 */
@CompileStatic
class TestLoggerWrapper implements TestLogger {

    private final Provider<ResolvedTestLoggerSettings> settingsProvider
    private final Provider<TestLoggerSummaryService> summaryService

    private transient TestLogger testLoggerDelegate

    TestLoggerWrapper(Provider<ResolvedTestLoggerSettings> settingsProvider, Provider<TestLoggerSummaryService> summaryService = null) {
        this.settingsProvider = settingsProvider
        this.summaryService = summaryService
    }

    @Delegate
    TestLogger getTestLoggerDelegate() {
        if (testLoggerDelegate == null) {
            ResolvedTestLoggerSettings settings = settingsProvider.get()
            Logger logger = Logging.getLogger(TestLoggerWrapper)
            Theme theme = ThemeFactory.getTheme(settings)

            if (theme.type.parallel) {
                testLoggerDelegate = new ParallelTestLogger(logger, settings, theme, summaryService)
            } else {
                testLoggerDelegate = new SequentialTestLogger(logger, settings, theme, summaryService)
            }
        }

        testLoggerDelegate
    }
}
