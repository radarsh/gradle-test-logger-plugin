package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestLoggerSettings
import org.gradle.api.logging.Logger
import org.gradle.api.logging.configuration.ConsoleOutput
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.testng.TestNGOptions
import spock.lang.Specification
import spock.lang.Unroll

import static org.gradle.api.tasks.testing.TestResult.ResultType.SUCCESS

class ThemeFactorySpec extends Specification {

    def settingsMock = Mock(TestLoggerSettings)
    def loggerMock = Mock(Logger)
    def testMock = Mock(Test) {
        getLogger() >> loggerMock
    }

    @Unroll
    def "loads theme #theme.simpleName when theme type is #themeType"() {
        given:
            settingsMock.theme >> themeType
        expect:
            ThemeFactory.getTheme(settingsMock).class == theme
        where:
            themeType                   | theme
            ThemeType.PLAIN             | PlainTheme
            ThemeType.PLAIN_PARALLEL    | PlainParallelTheme
            ThemeType.STANDARD          | StandardTheme
            ThemeType.STANDARD_PARALLEL | StandardParallelTheme
            ThemeType.MOCHA             | MochaTheme
            ThemeType.MOCHA_PARALLEL    | MochaParallelTheme
    }

    @Unroll
    def "loads plain theme for aggregate summary when console is plain (#themeType)"() {
        expect:
            ThemeFactory.getTheme(themeType, true).class == PlainTheme
        where:
            themeType << [ThemeType.STANDARD, ThemeType.MOCHA, ThemeType.STANDARD_PARALLEL]
    }

    @Unroll
    def "aggregate summary theme uses #symbol for passing tasks when Unicode symbols supported is #unicodeSymbols"() {
        given:
            def summaries = [new TaskTestSummary(':api:test', SUCCESS, 10, 0, 0, 0, 500)]
        expect:
            ThemeFactory.getTheme(ThemeType.MOCHA, false, unicodeSymbols).aggregateSummaryText(summaries)
                .contains("[green]${symbol} [default]:api:test")
        where:
            unicodeSymbols | symbol
            true           | '✔'
            false          | '√'
    }

    def "aggregate summary theme uses Unicode symbols by default"() {
        expect:
            ThemeFactory.getTheme(ThemeType.MOCHA, false)
                .aggregateSummaryText([new TaskTestSummary(':api:test', SUCCESS, 10, 0, 0, 0, 500)])
                .contains('[green]✔ [default]:api:test')
    }

    def "console type of plain overrides any theme configuration"() {
        given:
            settingsMock.theme >> ThemeType.MOCHA
            testMock.name >> 'fooTask'
        when:
            def themeType = ThemeFactory.resolveThemeType(ConsoleOutput.Plain, testMock, settingsMock)
        then:
            themeType == ThemeType.PLAIN
        and:
            1 * loggerMock.info('Test logger theme for task fooTask overridden from mocha to plain')
    }

    def "configured theme is kept when console is auto and no parallel execution is used"() {
        given:
            settingsMock.theme >> ThemeType.MOCHA
            testMock.name >> 'fooTask'
        when:
            def themeType = ThemeFactory.resolveThemeType(ConsoleOutput.Auto, testMock, settingsMock)
        then:
            themeType == ThemeType.MOCHA
        and:
            0 * loggerMock.info(_)
    }

    def "configured theme is kept for a test task that is not a Test task, as parallel mode cannot be detected"() {
        given:
            def loggerMock = Mock(Logger)
            def abstractTestTaskMock = Mock(AbstractTestTask) {
                getLogger() >> loggerMock
                getName() >> 'jsTest'
            }
            settingsMock.theme >> ThemeType.MOCHA
        when:
            def themeType = ThemeFactory.resolveThemeType(ConsoleOutput.Auto, abstractTestTaskMock, settingsMock)
        then:
            themeType == ThemeType.MOCHA
        and:
            0 * loggerMock.info(_)
    }

    def "console type of plain overrides any theme configuration for a test task that is not a Test task"() {
        given:
            def loggerMock = Mock(Logger)
            def abstractTestTaskMock = Mock(AbstractTestTask) {
                getLogger() >> loggerMock
                getName() >> 'jsTest'
            }
            settingsMock.theme >> ThemeType.MOCHA
        when:
            def themeType = ThemeFactory.resolveThemeType(ConsoleOutput.Plain, abstractTestTaskMock, settingsMock)
        then:
            themeType == ThemeType.PLAIN
        and:
            1 * loggerMock.info('Test logger theme for task jsTest overridden from mocha to plain')
    }

    @Unroll
    def "parallel fallback theme is applied when maxParallelForks > 1 but a parallel theme is not used"() {
        given:
            settingsMock.theme >> extensionTheme
            testMock.maxParallelForks >> 2
            testMock.name >> 'fooTask'
        when:
            def themeType = ThemeFactory.resolveThemeType(ConsoleOutput.Auto, testMock, settingsMock)
        then:
            themeType == actualTheme
        and:
            1 * loggerMock.info("Test logger theme for task fooTask overridden " +
                "from ${extensionTheme.name} to ${actualTheme.name}")
        where:
            extensionTheme     | actualTheme
            ThemeType.PLAIN    | ThemeType.PLAIN_PARALLEL
            ThemeType.STANDARD | ThemeType.STANDARD_PARALLEL
            ThemeType.MOCHA    | ThemeType.MOCHA_PARALLEL
    }

    @Unroll
    def "parallel fallback theme is applied when TestNG parallel mode is on but a parallel theme is not used"() {
        given:
            settingsMock.theme >> extensionTheme
            testMock.maxParallelForks >> 2
            testMock.name >> 'fooTask'
            testMock.options >> Mock(TestNGOptions) {
                getParallel() >> 'methods'
            }
        when:
            def themeType = ThemeFactory.resolveThemeType(ConsoleOutput.Auto, testMock, settingsMock)
        then:
            themeType == actualTheme
        and:
            1 * loggerMock.info("Test logger theme for task fooTask overridden " +
                "from ${extensionTheme.name} to ${actualTheme.name}")
        where:
            extensionTheme     | actualTheme
            ThemeType.PLAIN    | ThemeType.PLAIN_PARALLEL
            ThemeType.STANDARD | ThemeType.STANDARD_PARALLEL
            ThemeType.MOCHA    | ThemeType.MOCHA_PARALLEL
    }
}
