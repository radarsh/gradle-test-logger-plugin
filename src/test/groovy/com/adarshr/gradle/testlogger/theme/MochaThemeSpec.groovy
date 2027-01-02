package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestResultWrapper
import spock.lang.Unroll

import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

class MochaThemeSpec extends BaseThemeSpec {

    // right at the top to minimise line number changes
    private static AssertionError getException() {
        new AssertionError('This is wrong')
    }

    private static final int LINE_NUMBER = exception.stackTrace.find { it.className == owner.name }.lineNumber
    Theme theme

    def setup() {
        theme = new MochaTheme(testLoggerSettingsMock)
    }

    def "suite text"() {
        given:
            testDescriptorMock.displayName >> 'ClassName'
            testDescriptorMock.depth >> 0
        when:
            def actual = theme.suiteText(testDescriptorMock, testResultMock)
        then:
            actual == "  [erase-ahead,default]ClassName[/]${lineSeparator()}"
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
            SUCCESS    | '    [erase-ahead][green]✔[grey] test name[/]'
            FAILURE    | '    [erase-ahead][red]✘ test name[/]'
            SKIPPED    | '    [erase-ahead][cyan]- test name[/]'
    }

    @Unroll
    def "after test with result type #resultType when Unicode symbols are not supported"() {
        given:
            theme = new MochaTheme(settingsWithoutUnicodeSymbols())
            testResultMock.resultType >> resultType
            testDescriptorMock.displayName >> 'test name'
            testDescriptorMock.depth >> 1
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == expected
        where:
            resultType | expected
            SUCCESS    | '    [erase-ahead][green]√[grey] test name[/]'
            FAILURE    | '    [erase-ahead][red]X test name[/]'
            SKIPPED    | '    [erase-ahead][cyan]- test name[/]'
    }

    def "aggregate summary text when Unicode symbols are not supported"() {
        given:
            theme = new MochaTheme(settingsWithoutUnicodeSymbols())
        when:
            def actual = theme.aggregateSummaryText(MIXED_SUMMARIES)
        then:
            actual.contains('[erase-ahead][red]X [default]:api:test')
            actual.contains('[erase-ahead][green]√ [default]:core:test')
            actual.contains('[default]com.acme.OrderSpec [red]X rejects empty basket')
        and:
            !actual.contains('✔')
            !actual.contains('✘')
    }

    def "statistics when Unicode symbols are not supported"() {
        given:
            theme = new MochaTheme(settingsWithoutUnicodeSymbols())
        and:
            def failure = Mock(TestDescriptorWrapper) {
                getTrail() >> ''
                getDisplayName() >> 'broken test'
            }
            def slowDescriptor = Mock(TestDescriptorWrapper) {
                getTrail() >> ''
                getDisplayName() >> 'slow test'
            }
            def slowResult = Mock(TestResultWrapper) {
                getResultType() >> SUCCESS
                getDurationMillis() >> 3000L
                getDuration() >> '3s'
                isTooSlow() >> true
            }
        when:
            def actual = theme.statistics([failure], [new DescribableResult(slowDescriptor, slowResult)], [])
        then:
            actual.contains('      [erase-ahead][red]X broken test[/]')
            actual.contains('      [erase-ahead][green]√[grey] slow test[red] (3s)[/]')
        and:
            !actual.contains('✔')
            !actual.contains('✘')
    }

    def "after test with result type failure and showExceptions true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new MochaTheme(testLoggerSettingsMock)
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
                """|    [erase-ahead][red]✘ floppy test[red]
                   |
                   |      java.lang.AssertionError: This is wrong
                   |          at com.adarshr.gradle.testlogger.theme.MochaThemeSpec.getException(MochaThemeSpec.groovy:${LINE_NUMBER})
                   |[/]""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new MochaTheme(testLoggerSettingsMock)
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
                   |      java.lang.AssertionError: This is wrong
                   |          at com.adarshr.gradle.testlogger.theme.MochaThemeSpec.getException(MochaThemeSpec.groovy:${LINE_NUMBER})
                   |""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is false"() {
        given:
            testLoggerSettingsMock.showExceptions >> false
            testResultMock.resultType >> FAILURE
            testDescriptorMock.name >> 'floppy test'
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
            SUCCESS    | "    [erase-ahead][green]${passedSymbol}[grey] test name[red] (10s)[/]"
            FAILURE    | "    [erase-ahead][red]${failedSymbol} test name[red] (10s)[/]"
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
            SUCCESS    | "    [erase-ahead][green]${passedSymbol}[grey] test name[yellow] (1.5s)[/]"
            FAILURE    | "    [erase-ahead][red]${failedSymbol} test name[yellow] (1.5s)[/]"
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
            theme = new MochaTheme(testLoggerSettingsMock)
        when:
            def actual = theme.summaryText(testDescriptorMock, testResultMock)
        then:
            actual == summaryText.stripMargin().replace('\n', lineSeparator())
        where:
            //@formatter:off
            summaryText                                                 | success | failure | skipped
            '''|  [erase-ahead,green]10 passing [grey](10s)[/]
               |'''                                                     | 10      | 0       | 0

            '''|  [erase-ahead,green]5 passing [grey](10s)
               |  [erase-ahead,cyan]2 pending[/]
               |'''                                                     | 5       | 0       | 2

            '''|  [erase-ahead,green]5 passing [grey](10s)
               |  [erase-ahead,red]3 failing[/]
               |'''                                                     | 5       | 3       | 0

            '''|  [erase-ahead,green]5 passing [grey](10s)
               |  [erase-ahead,cyan]2 pending
               |  [erase-ahead,red]3 failing[/]
               |'''                                                     | 5       | 3       | 2
            //@formatter:on
    }

    def "summary when showSummary is false"() {
        expect:
            !theme.summaryText(testDescriptorMock, testResultMock)
    }

    def "standard stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new MochaTheme(testLoggerSettingsMock)
        expect:
            theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|[grey]
                   |      Hello
                   |      World \\[brackets\\] \u001B\\[0mANSI[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "standard stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new MochaTheme(testLoggerSettingsMock)
        expect:
            !theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "suite stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new MochaTheme(testLoggerSettingsMock)
        expect:
            theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|[grey]
                   |    Hello
                   |    World \\[brackets\\] \u001B\\[0mANSI[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "suite stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new MochaTheme(testLoggerSettingsMock)
        expect:
            !theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "aggregate summary text with failures and skipped tests"() {
        expect:
            theme.aggregateSummaryText(MIXED_SUMMARIES) ==
                """|  [erase-ahead,bold]Overall summary[/]
                   |
                   |    [erase-ahead][red]${failedSymbol} [default]:api:test   [grey]140 tests  (3 failed, 3 skipped)  (38.9s)[/]
                   |    [erase-ahead][green]${passedSymbol} [default]:core:test  [grey]250 tests  (2 skipped)            (41.2s)[/]
                   |
                   |    [erase-ahead,default]Failing tests[/]
                   |
                   |      [erase-ahead,bold]:api:test[/]
                   |        [erase-ahead][default]com.acme.OrderSpec [red]${failedSymbol} rejects empty basket[/]
                   |        [erase-ahead][default]com.acme.AuthSpec [red]${failedSymbol} expired token[/]
                   |
                   |  [erase-ahead,green]382 passing [grey](41.2s) across 2 test tasks
                   |  [erase-ahead,cyan]5 pending
                   |  [erase-ahead,red]3 failing[/]
                   |""".stripMargin().replace('\n', lineSeparator())
    }

    def "statistics shows slowest suites sorted by duration"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        expect:
            theme.statistics([], [], slowestSuites) ==
                '''|  [erase-ahead,bold]Statistics[/]
                   |
                   |    [erase-ahead,default]Slowest suites (top 10)[/]
                   |
                   |      [erase-ahead,default]com.acme.SlowSpec[red] (5s)[/]
                   |      [erase-ahead,default]com.acme.OuterSpec Inner[yellow] (1.2s)[/]
                   |      [erase-ahead,default]com.acme.FastSpec[grey] (300ms)[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "statistics shows only the 10 slowest suites"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        when:
            def actual = theme.statistics([], [], manySuites(12))
        then:
            actual.contains('com.acme.Spec3[')
            !actual.contains('com.acme.Spec2[')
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
                """|  [erase-ahead,bold]Overall summary[/]
                   |
                   |    [erase-ahead][green]${passedSymbol} [default]:api:test   [grey]10 tests    (500ms)[/]
                   |    [erase-ahead][green]${passedSymbol} [default]:core:test  [grey]20 tests    (1.4s)[/]
                   |
                   |  [erase-ahead,green]30 passing [grey](1.5s) across 2 test tasks[/]
                   |""".stripMargin().replace('\n', lineSeparator())
    }

    private static String getPassedSymbol() {
        '✔'
    }

    private static String getFailedSymbol() {
        '✘'
    }
}
