package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.util.TimeUtils
import groovy.transform.CompileStatic
import org.gradle.api.tasks.testing.TestResult

@CompileStatic
class TestResultWrapper {

    @Delegate
    private final TestResult testResult
    private final TestLoggerSettings testLoggerSettings

    TestResultWrapper(TestResult testResult, TestLoggerSettings testLoggerSettings) {
        this.testResult = testResult
        this.testLoggerSettings = testLoggerSettings
    }

    boolean isLoggable() {
        boolean showPassed = testLoggerSettings.showPassed && testResult.successfulTestCount
        boolean showSkipped = testLoggerSettings.showSkipped && (testResult.resultType == TestResult.ResultType.SKIPPED || testResult.skippedTestCount)
        boolean showFailed = testLoggerSettings.showFailed && testResult.failedTestCount
        if (showPassed || showSkipped || showFailed) {
            boolean showSlow = testLoggerSettings.showOnlySlow && (!isTooSlow() || !isMediumSlow())
            if (showSlow) {
                return false
            }
            return true
        }
        return false
    }

    boolean isStandardStreamLoggable() {
        loggable && testLoggerSettings.showStandardStreams &&
            (testLoggerSettings.showPassedStandardStreams && testResult.successfulTestCount ||
                testLoggerSettings.showSkippedStandardStreams && testResult.skippedTestCount ||
                testLoggerSettings.showFailedStandardStreams && testResult.failedTestCount)
    }

    boolean isTooSlow() {
        (testResult.endTime - testResult.startTime) >= testLoggerSettings.slowThreshold
    }

    boolean isMediumSlow() {
        (testResult.endTime - testResult.startTime) >= testLoggerSettings.slowThreshold / 2
    }

    String getDuration() {
        TimeUtils.humanDuration(testResult.endTime - testResult.startTime)
    }
    
    long getDurationMillis() {
        testResult.endTime - testResult.startTime
    }
}
