package com.adarshr.gradle.testlogger.theme


import spock.lang.Unroll

import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

class StandardThemeSpec extends BaseThemeSpec {

    // right at the top to minimise line number changes
    private static AssertionError getException() {
        new AssertionError('This is wrong')
    }

    private static final int LINE_NUMBER = exception.stackTrace.find { it.className == owner.name }.lineNumber

    Theme theme

    def setup() {
        theme = new StandardTheme(testLoggerSettingsMock)
    }

    def "suite text"() {
        given:
            testDescriptorMock.displayName >> 'ClassName'
            testDescriptorMock.depth >> 0
        when:
            def actual = theme.suiteText(testDescriptorMock, testResultMock)
        then:
            actual == "[erase-ahead,bold]ClassName[/]${lineSeparator()}"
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
            SUCCESS    | '[erase-ahead,bold]  Test [bold-off]test name[green] PASSED[/]'
            FAILURE    | '[erase-ahead,bold]  Test [bold-off]test name[red] FAILED[/]'
            SKIPPED    | '[erase-ahead,bold]  Test [bold-off]test name[yellow] SKIPPED[/]'
    }

    def "after test with result type failure and showExceptions true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new StandardTheme(testLoggerSettingsMock)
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
                """|[erase-ahead,bold]  Test [bold-off]floppy test[red] FAILED[red]
                   |
                   |  java.lang.AssertionError: This is wrong
                   |      at com.adarshr.gradle.testlogger.theme.StandardThemeSpec.getException(StandardThemeSpec.groovy:${LINE_NUMBER})
                   |[/]""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new StandardTheme(testLoggerSettingsMock)
        and:
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> exception
            testDescriptorMock.displayName >> 'floppy test'
            testDescriptorMock.className >> this.class.name
            testDescriptorMock.depth >> 1
        expect:
            theme.exceptionText(testDescriptorMock, testResultMock) ==
                """|[red]
                   |
                   |  java.lang.AssertionError: This is wrong
                   |      at com.adarshr.gradle.testlogger.theme.StandardThemeSpec.getException(StandardThemeSpec.groovy:${LINE_NUMBER})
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

    @Unroll
    def "show duration if slowThreshold is exceeded for resultType #resultType"() {
        given:
            testResultMock.resultType >> resultType
            testResultMock.duration >> '10s'
            testResultMock.tooSlow >> true
            testDescriptorMock.displayName >> 'test name'
            testDescriptorMock.depth >> 1
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == text
        where:
            resultType | text
            SUCCESS    | '[erase-ahead,bold]  Test [bold-off]test name[green] PASSED[red] (10s)[/]'
            FAILURE    | '[erase-ahead,bold]  Test [bold-off]test name[red] FAILED[red] (10s)[/]'
    }

    @Unroll
    def "show duration if slowThreshold is approaching for resultType #resultType"() {
        given:
            testResultMock.resultType >> resultType
            testResultMock.duration >> '1.5s'
            testResultMock.mediumSlow >> true
            testDescriptorMock.displayName >> 'test name'
            testDescriptorMock.depth >> 1
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == text
        where:
            resultType | text
            SUCCESS    | '[erase-ahead,bold]  Test [bold-off]test name[green] PASSED[yellow] (1.5s)[/]'
            FAILURE    | '[erase-ahead,bold]  Test [bold-off]test name[red] FAILED[yellow] (1.5s)[/]'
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
            theme = new StandardTheme(testLoggerSettingsMock)
        when:
            def actual = theme.summaryText(testDescriptorMock, testResultMock)
        then:
            actual == summaryText
        where:
            summaryText                                                                                                   | success | failure | skipped
            "[erase-ahead,bold,green]SUCCESS: [default]Executed 10 tests in 10s[/]${lineSeparator()}"                     | 10      | 0       | 0
            "[erase-ahead,bold,green]SUCCESS: [default]Executed 7 tests in 10s (2 skipped)[/]${lineSeparator()}"          | 5       | 0       | 2
            "[erase-ahead,bold,red]FAILURE: [default]Executed 8 tests in 10s (3 failed)[/]${lineSeparator()}"             | 5       | 3       | 0
            "[erase-ahead,bold,red]FAILURE: [default]Executed 10 tests in 10s (3 failed, 2 skipped)[/]${lineSeparator()}" | 5       | 3       | 2
    }

    def "summary when showSummary is false"() {
        expect:
            !theme.summaryText(testDescriptorMock, testResultMock)
    }

    def "standard stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new StandardTheme(testLoggerSettingsMock)
        expect:
            theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|[default]
                   |  Hello
                   |  World \\[brackets\\] \u001B\\[0mANSI[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "standard stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new StandardTheme(testLoggerSettingsMock)
        expect:
            !theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "suite stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new StandardTheme(testLoggerSettingsMock)
        expect:
            theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|[default]
                   |  Hello
                   |  World \\[brackets\\] \u001B\\[0mANSI[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "suite stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new StandardTheme(testLoggerSettingsMock)
        expect:
            !theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "aggregate summary text with failures and skipped tests"() {
        expect:
            theme.aggregateSummaryText(MIXED_SUMMARIES) ==
                '''|[erase-ahead,bold]Overall summary[/]
                   |
                   |  [erase-ahead,bold]:api:test [bold-off]  [red]FAILURE[default]  140 tests  (3 failed, 3 skipped)  38.9s[/]
                   |  [erase-ahead,bold]:core:test[bold-off]  [green]SUCCESS[default]  250 tests  (2 skipped)            41.2s[/]
                   |
                   |  [erase-ahead,default]Failing tests[/]
                   |
                   |    [erase-ahead,bold]:api:test[/]
                   |      [erase-ahead,bold]com.acme.OrderSpec[bold-off] rejects empty basket[red] FAILED[/]
                   |      [erase-ahead,bold]com.acme.AuthSpec[bold-off] expired token[red] FAILED[/]
                   |
                   |[erase-ahead,bold,red]FAILURE: [default]Executed 390 tests in 41.2s across 2 test tasks (3 failed, 5 skipped)[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "statistics shows slowest classes sorted by duration"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        expect:
            theme.statistics([], [], slowestSuites) ==
                '''|[erase-ahead,bold]Statistics[/]
                   |
                   |  [erase-ahead,default]Slowest classes (top 10)[/]
                   |
                   |    [erase-ahead,bold]com.acme.SlowSpec[bold-off,red] (5s)[/]
                   |    [erase-ahead,bold]com.acme.OuterSpec Inner[bold-off,yellow] (1.2s)[/]
                   |    [erase-ahead,bold]com.acme.FastSpec[bold-off,default] (300ms)[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "statistics shows only the 10 slowest classes"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        when:
            def actual = theme.statistics([], [], manySuites(12))
        then:
            actual.contains('com.acme.Spec12[')
            actual.contains('com.acme.Spec3[')
            !actual.contains('com.acme.Spec2[')
            !actual.contains('com.acme.Spec1[')
            actual.indexOf('Spec12[') < actual.indexOf('Spec11[')
    }

    def "statistics is empty when showStatistics is false"() {
        given:
            testLoggerSettingsMock.showStatistics >> false
        expect:
            !theme.statistics([], [], slowestSuites)
    }

    def "statistics is empty when there is nothing to report"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        expect:
            !theme.statistics([], [], [])
    }

    def "aggregate summary text when all tests pass"() {
        expect:
            theme.aggregateSummaryText(PASSING_SUMMARIES) ==
                '''|[erase-ahead,bold]Overall summary[/]
                   |
                   |  [erase-ahead,bold]:api:test [bold-off]  [green]SUCCESS[default]  10 tests    500ms[/]
                   |  [erase-ahead,bold]:core:test[bold-off]  [green]SUCCESS[default]  20 tests    1.4s[/]
                   |
                   |[erase-ahead,bold,green]SUCCESS: [default]Executed 30 tests in 1.5s across 2 test tasks[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }
}
