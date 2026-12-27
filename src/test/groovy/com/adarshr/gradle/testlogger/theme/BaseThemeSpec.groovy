package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestLoggerExtension
import com.adarshr.gradle.testlogger.TestResultWrapper
import spock.lang.Specification

import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.FAILURE
import static org.gradle.api.tasks.testing.TestResult.ResultType.SUCCESS

abstract class BaseThemeSpec extends Specification {

    protected def testLoggerExtensionMock = Mock(TestLoggerExtension)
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
        testLoggerExtensionMock.slowThreshold >> 2000
    }
}
