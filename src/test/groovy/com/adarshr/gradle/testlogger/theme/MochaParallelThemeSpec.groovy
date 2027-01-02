package com.adarshr.gradle.testlogger.theme

import spock.lang.Unroll

import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

class MochaParallelThemeSpec extends BaseThemeSpec {

    // right at the top to minimise line number changes
    private static AssertionError getException() {
        new AssertionError('This is wrong')
    }

    private static final int LINE_NUMBER = exception.stackTrace.find { it.className == owner.name }.lineNumber
    Theme theme

    def setup() {
        theme = new MochaParallelTheme(testLoggerSettingsMock)
    }

    def "before suite"() {
        expect:
            !theme.suiteText(testDescriptorMock, testResultMock)
    }

    @Unroll
    def "after test with result type #resultType"() {
        given:
            testResultMock.resultType >> resultType
            testDescriptorMock.trail >> 'ClassName'
            testDescriptorMock.displayName >> 'test name'
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == expected
        where:
            resultType | expected
            SUCCESS    | '  [erase-ahead,default]ClassName [green]✔[grey] test name[/]'
            FAILURE    | '  [erase-ahead,default]ClassName [red]✘ test name[/]'
            SKIPPED    | '  [erase-ahead,default]ClassName [cyan]- test name[/]'
    }

    @Unroll
    def "after test with result type #resultType when Unicode symbols are not supported"() {
        given:
            theme = new MochaParallelTheme(settingsWithoutUnicodeSymbols())
            testResultMock.resultType >> resultType
            testDescriptorMock.trail >> 'ClassName'
            testDescriptorMock.displayName >> 'test name'
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == expected
        where:
            resultType | expected
            SUCCESS    | '  [erase-ahead,default]ClassName [green]√[grey] test name[/]'
            FAILURE    | '  [erase-ahead,default]ClassName [red]X test name[/]'
            SKIPPED    | '  [erase-ahead,default]ClassName [cyan]- test name[/]'
    }

    def "after test with result type failure and showExceptions true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new MochaParallelTheme(testLoggerSettingsMock)
        and:
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> exception
            testDescriptorMock.displayName >> 'floppy test'
            testDescriptorMock.trail >> this.class.name
            testDescriptorMock.className >> this.class.name
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual ==
                """|  [erase-ahead,default]com.adarshr.gradle.testlogger.theme.MochaParallelThemeSpec [red]✘ floppy test[red]
                   |
                   |    java.lang.AssertionError: This is wrong
                   |        at com.adarshr.gradle.testlogger.theme.MochaParallelThemeSpec.getException(MochaParallelThemeSpec.groovy:${LINE_NUMBER})
                   |[/]""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is true"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testLoggerSettingsMock.showStackTraces >> true
            testLoggerSettingsMock.showCauses >> true
            theme = new MochaParallelTheme(testLoggerSettingsMock)
        and:
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> exception
            testDescriptorMock.displayName >> 'floppy test'
            testDescriptorMock.trail >> this.class.name
            testDescriptorMock.className >> this.class.name
        expect:
            theme.exceptionText(testDescriptorMock, testResultMock) ==
                """|[red]
                   |
                   |    java.lang.AssertionError: This is wrong
                   |        at com.adarshr.gradle.testlogger.theme.MochaParallelThemeSpec.getException(MochaParallelThemeSpec.groovy:${LINE_NUMBER})
                   |""".stripMargin().replace('\n', lineSeparator())
    }

    def "exception text when showExceptions is false"() {
        given:
            testLoggerSettingsMock.showExceptions >> false
            testResultMock.resultType >> FAILURE
            testDescriptorMock.displayName >> 'floppy test'
        expect:
            !theme.exceptionText(testDescriptorMock, testResultMock)
    }

    def "exception text when showExceptions is true but exception is null"() {
        given:
            testLoggerSettingsMock.showExceptions >> true
            testResultMock.resultType >> FAILURE
            testResultMock.exception >> null
            testDescriptorMock.displayName >> 'exception is null test'
        expect:
            !theme.exceptionText(testDescriptorMock, testResultMock)
    }

    @Unroll
    def "show duration if slowThreshold is exceeded for resultType #resultType"() {
        given:
            testResultMock.resultType >> resultType
            testResultMock.duration >> '10s'
            testResultMock.tooSlow >> true
            testDescriptorMock.trail >> 'ClassName'
            testDescriptorMock.displayName >> 'test name'
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == text
        where:
            resultType | text
            SUCCESS    | "  [erase-ahead,default]ClassName [green]${passedSymbol}[grey] test name[red] (10s)[/]"
            FAILURE    | "  [erase-ahead,default]ClassName [red]${failedSymbol} test name[red] (10s)[/]"
    }

    @Unroll
    def "show duration if slowThreshold is approaching for resultType #resultType"() {
        given:
            testResultMock.resultType >> resultType
            testResultMock.duration >> '1.5s'
            testResultMock.mediumSlow >> true
            testDescriptorMock.trail >> 'ClassName'
            testDescriptorMock.displayName >> 'test name'
        when:
            def actual = theme.testText(testDescriptorMock, testResultMock)
        then:
            actual == text
        where:
            resultType | text
            SUCCESS    | "  [erase-ahead,default]ClassName [green]${passedSymbol}[grey] test name[yellow] (1.5s)[/]"
            FAILURE    | "  [erase-ahead,default]ClassName [red]${failedSymbol} test name[yellow] (1.5s)[/]"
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
            theme = new MochaParallelTheme(testLoggerSettingsMock)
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
            theme = new MochaParallelTheme(testLoggerSettingsMock)
        expect:
            theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock) ==
                '''|[grey]
                   |    Hello
                   |    World \\[brackets\\] \u001B\\[0mANSI[/]
                   |'''.stripMargin().replace('\n', lineSeparator())
    }

    def "standard stream text when showStandardStreams is false"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> false
            theme = new MochaParallelTheme(testLoggerSettingsMock)
        expect:
            !theme.testStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    def "suite stream text"() {
        given:
            testLoggerSettingsMock.showStandardStreams >> true
            theme = new MochaParallelTheme(testLoggerSettingsMock)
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
            theme = new MochaParallelTheme(testLoggerSettingsMock)
        expect:
            !theme.suiteStandardStreamText(testDescriptorMock, streamLines, testResultMock)
    }

    private static String getPassedSymbol() {
        '✔'
    }

    def "statistics shows slowest suites"() {
        given:
            testLoggerSettingsMock.showStatistics >> true
        when:
            def actual = theme.statistics([], [], slowestSuites)
        then:
            actual.contains('Slowest suites (top 10)')
            actual.indexOf('com.acme.SlowSpec') < actual.indexOf('com.acme.FastSpec')
    }

    private static String getFailedSymbol() {
        '✘'
    }
}
