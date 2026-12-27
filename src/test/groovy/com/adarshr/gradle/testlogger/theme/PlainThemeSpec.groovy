package com.adarshr.gradle.testlogger.theme


import spock.lang.Unroll

import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

class PlainThemeSpec extends BaseThemeSpec {

    // right at the top to minimise line number changes
    private static AssertionError getException() {
        new AssertionError('This is wrong')
    }

    private static final int LINE_NUMBER = exception.stackTrace.find { it.className == owner.name }.lineNumber

    Theme theme

    def setup() {
        theme = new PlainTheme(testLoggerSettingsMock)
    }

    def "suite text"() {
        given:
            testDescriptorMock.displayName >> 'ClassName'
            testDescriptorMock.depth >> 0
        when:
            def actual = theme.suiteText(testDescriptorMock, testResultMock)
        then:
            actual == "ClassName${lineSeparator()}"
    }

    @Unroll
    def "after test with result type #resultType"() {
        given:
            testResultMock.resultType >> resultType
            testDescriptorMock.displayName >> 'test name'
            testDescriptorMock.depth >> 1
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == expected
        where:
            resultType | expected
            SUCCESS    | '  Test test name PASSED'
            FAILURE    | '  Test test name FAILED'
            SKIPPED    | '  Test test name SKIPPED'
    }

    def "after test with result type failure and showExceptions true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new PlainTheme(testLoggerSettingsMock)
        and:
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> exception
            testDescriptorMock.displayName >> 'floppy test'
            testDescriptorMock.className >> this.class.name
            testDescriptorMock.depth >> 1
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual ==
                """|  Test floppy test FAILED
                   |
                   |  java.lang.AssertionError: This is wrong
                   |      at com.adarshr.gradle.testlogger.theme.PlainThemeSpec.getException(PlainThemeSpec.groovy:${LINE_NUMBER})
                   |""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new PlainTheme(testLoggerSettingsMock)
        and:
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> exception
            testDescriptorMock.displayName >> 'floppy test'
            testDescriptorMock.className >> this.class.name
            testDescriptorMock.depth >> 1
        expect:
            theme.exceptionText(testDescriptorMock, testResultMock) ==
                """|
                   |
                   |  java.lang.AssertionError: This is wrong
                   |      at com.adarshr.gradle.testlogger.theme.PlainThemeSpec.getException(PlainThemeSpec.groovy:${LINE_NUMBER})
                   |""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is false"() {
        given:
            testLoggerSettingsMock.showExceptions >> false
            testResultMock.resultType >> FAILURE
            testDescriptorMock.displayName >> 'floppy test'
            testDescriptorMock.depth >> 1
        expect:
            !theme.exceptionText(testDescriptorMock, testResultMock)
    }


    def "exception text when showExceptions is true but exception is null"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> null
            testDescriptorMock.displayName >> 'exception is null test'
            testDescriptorMock.depth >> 1
        expect:
            !theme.exceptionText(testDescriptorMock, testResultMock)
    }

    def "show duration if slowThreshold is exceeded"() {
        given:
            testResultMock.duration >> '10s'
            testResultMock.tooSlow >> true
            testResultMock.resultType >> SUCCESS
            testDescriptorMock.displayName >> 'test name'
            testDescriptorMock.depth >> 1
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == '  Test test name PASSED (10s)'
    }

    @Unroll
    def "summary text given #success success, #failure failed and #skipped skipped tests"() {
        given:
            testLoggerSettingsMock.showSummary >> true
            testResultMock.successfulTestCount >> success
            testResultMock.failedTestCount >> failure
            testResultMock.skippedTestCount >> skipped
            testResultMock.testCount >> success + failure + skipped
            testResultMock.duration >> '10s'
            testResultMock.resultType >> (failure ? FAILURE : SUCCESS) // what Gradle would do
        and:
            theme = new PlainTheme(testLoggerSettingsMock)
        when:
            def actual = theme.summaryText(testDescriptorMock, testResultMock)
        then:
            actual == summaryText
        where:
            summaryText                                                                 | success | failure | skipped
            "SUCCESS: Executed 10 tests in 10s${lineSeparator()}"                       | 10      | 0       | 0
            "SUCCESS: Executed 7 tests in 10s (2 skipped)${lineSeparator()}"            | 5       | 0       | 2
            "FAILURE: Executed 8 tests in 10s (3 failed)${lineSeparator()}"             | 5       | 3       | 0
            "FAILURE: Executed 10 tests in 10s (3 failed, 2 skipped)${lineSeparator()}" | 5       | 3       | 2
    }

    def "summary when showSummary is false"() {
        expect:
            !theme.summaryText(testDescriptorMock, testResultMock)
    }

    def "standard stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new PlainTheme(testLoggerSettingsMock)
        expect:
            theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|
                   |  Hello
                   |  World \\[brackets\\] \u001B\\[0mANSI
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "standard stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new PlainTheme(testLoggerSettingsMock)
        expect:
            !theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "suite stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new PlainTheme(testLoggerSettingsMock)
        expect:
            theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|
                   |  Hello
                   |  World \\[brackets\\] \u001B\\[0mANSI
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "suite stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new PlainTheme(testLoggerSettingsMock)
        expect:
            !theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "aggregate summary text with failures and skipped tests"() {
        expect:
            theme.aggregateSummaryText(MIXED_SUMMARIES) ==
                '''|Overall summary
                   |
                   |  :api:test   FAILURE  140 tests  (3 failed, 3 skipped)  38.9s
                   |  :core:test  SUCCESS  250 tests  (2 skipped)            41.2s
                   |
                   |  Failing tests
                   |
                   |    :api:test
                   |      com.acme.OrderSpec rejects empty basket FAILED
                   |      com.acme.AuthSpec expired token FAILED
                   |
                   |FAILURE: Executed 390 tests in 41.2s across 2 test tasks (3 failed, 5 skipped)
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "statistics shows slowest classes sorted by duration"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        expect:
            theme.statistics([], [], slowestSuites) ==
                '''|Statistics
                   |
                   |  Slowest classes (top 10)
                   |
                   |    com.acme.SlowSpec (5s)
                   |    com.acme.OuterSpec Inner (1.2s)
                   |    com.acme.FastSpec (300ms)
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "statistics shows only the 10 slowest classes"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        when:
            def actual = theme.statistics([], [], manySuites(12))
        then:
            actual.contains('com.acme.Spec3 ')
            !actual.contains('com.acme.Spec2 ')
    }

    def "statistics is empty when showStatistics is false"() {
        given:
            testLoggerSettingsMock.showStatistics >> false
        expect:
            !theme.statistics([], [], slowestSuites)
    }

    def "aggregate summary text when all tests pass"() {
        expect:
            theme.aggregateSummaryText(PASSING_SUMMARIES) ==
                '''|Overall summary
                   |
                   |  :api:test   SUCCESS  10 tests    500ms
                   |  :core:test  SUCCESS  20 tests    1.4s
                   |
                   |SUCCESS: Executed 30 tests in 1.5s across 2 test tasks
                   |'''.stripMargin().replace('\n', lineSeparator())
    }
}
