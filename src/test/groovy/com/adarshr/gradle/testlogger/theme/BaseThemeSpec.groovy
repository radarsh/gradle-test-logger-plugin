package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestLoggerSettings
import com.adarshr.gradle.testlogger.TestResultWrapper
import spock.lang.Specification

import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.FAILURE
import static org.gradle.api.tasks.testing.TestResult.ResultType.SUCCESS

abstract class BaseThemeSpec extends Specification {

    protected def testLoggerSettingsMock = Mock(TestLoggerSettings)
    protected def testDescriptorMock = Mock(TestDescriptorWrapper)
    protected def testResultMock = Mock(TestResultWrapper)
    protected def streamLines = "Hello${lineSeparator()}World [brackets] \u001B[0mANSI"

    protected static final List<TaskTestSummary> MIXED_SUMMARIES = [
        new TaskTestSummary(':api:test', FAILURE, 140, 3, 3, 1000, 39900, [
            new TaskTestSummary.FailedTest('com.acme.OrderSpec', 'rejects empty basket'),
            new TaskTestSummary.FailedTest('com.acme.AuthSpec', 'expired token')
        ]),
        new TaskTestSummary(':core:test', SUCCESS, 250, 0, 2, 0, 41200)
    ]

    protected static final List<TaskTestSummary> PASSING_SUMMARIES = [
        new TaskTestSummary(':api:test', SUCCESS, 10, 0, 0, 0, 500),
        new TaskTestSummary(':core:test', SUCCESS, 20, 0, 0, 100, 1500)
    ]

    def setup() {
        testResultMock.loggable >> true
        testResultMock.standardStreamLoggable >> true
        testLoggerSettingsMock.slowThreshold >> 2000
        testLoggerSettingsMock.unicodeSymbols >> true
    }

    /**
     * Settings for a console that cannot render Unicode symbols, to exercise the fallback symbols of the mocha themes.
     */
    protected TestLoggerSettings settingsWithoutUnicodeSymbols() {
        Stub(TestLoggerSettings) {
            getUnicodeSymbols() >> false
            getSlowThreshold() >> 2000L
            getShowStatistics() >> true
        }
    }

    protected DescribableResult suiteResult(String displayName, String trail, long millis, String duration,
                                            boolean tooSlow = false, boolean mediumSlow = false) {
        def descriptor = Mock(TestDescriptorWrapper) {
            getDisplayName() >> displayName
            getTrail() >> trail
        }
        def result = Mock(TestResultWrapper) {
            getDurationMillis() >> millis
            getDuration() >> duration
            isTooSlow() >> tooSlow
            isMediumSlow() >> mediumSlow
        }

        new DescribableResult(descriptor, result)
    }

    protected List<DescribableResult> getSlowestSuites() {
        [
            suiteResult('com.acme.FastSpec', '', 300, '300ms'),
            suiteResult('com.acme.SlowSpec', '', 5000, '5s', true, true),
            suiteResult('Inner', 'com.acme.OuterSpec', 1200, '1.2s', false, true)
        ]
    }

    protected List<DescribableResult> manySuites(int count) {
        (1..count).collect { suiteResult("com.acme.Spec${it}", '', it * 100L, "${it * 100}ms") }
    }
}
