package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.TestLoggerExtension
import com.adarshr.gradle.testlogger.theme.Theme
import com.adarshr.gradle.testlogger.theme.ThemeFactory
import groovy.transform.CompileStatic
import org.gradle.StartParameter
import org.gradle.api.provider.Provider
import org.gradle.api.tasks.testing.Test

@CompileStatic
class TestLoggerWrapper implements TestLogger {

    private final StartParameter startParameter
    private final Test test
    private final TestLoggerExtension testLoggerExtension
    private final Provider<TestLoggerSummaryService> summaryService

    private TestLogger testLoggerDelegate

    TestLoggerWrapper(StartParameter startParameter, Test test, TestLoggerExtension testLoggerExtension,
                      Provider<TestLoggerSummaryService> summaryService = null) {
        this.startParameter = startParameter
        this.test = test
        this.testLoggerExtension = testLoggerExtension
        this.summaryService = summaryService
    }

    @Delegate
    TestLogger getTestLoggerDelegate() {
        if (testLoggerDelegate) {
            return testLoggerDelegate
        }

        Theme theme = ThemeFactory.getTheme(startParameter, test, testLoggerExtension)

        if (theme.type.parallel) {
            testLoggerDelegate = new ParallelTestLogger(test.logger, testLoggerExtension, theme, test.path, summaryService)
        } else {
            testLoggerDelegate = new SequentialTestLogger(test.logger, testLoggerExtension, theme, test.path, summaryService)
        }

        return testLoggerDelegate
    }
}
