package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.theme.ThemeType
import org.gradle.api.logging.LogLevel
import spock.lang.Specification

class ResolvedTestLoggerSettingsSpec extends Specification {

    def testLoggerSettingsMock = Mock(TestLoggerSettings) {
        getLogLevel() >> LogLevel.INFO
        getShowExceptions() >> true
        getShowCauses() >> false
        getShowStackTraces() >> true
        getShowFullStackTraces() >> true
        getSlowThreshold() >> 1234L
        getShowSummary() >> false
        getShowStatistics() >> false
        getShowStandardStreams() >> true
        getShowPassedStandardStreams() >> false
        getShowSkippedStandardStreams() >> true
        getShowFailedStandardStreams() >> false
        getShowPassed() >> false
        getShowSkipped() >> true
        getShowFailed() >> true
        getShowSimpleNames() >> true
        getShowOnlySlow() >> true
        getUnicodeSymbols() >> false
    }

    def "copies every value from the extension and uses the resolved theme"() {
        when:
            def settings = ResolvedTestLoggerSettings.from(testLoggerSettingsMock, ThemeType.MOCHA_PARALLEL, ':core:test')
        then:
            settings.theme == ThemeType.MOCHA_PARALLEL
            settings.taskPath == ':core:test'
            settings.logLevel == LogLevel.INFO
            settings.showExceptions
            !settings.showCauses
            settings.showStackTraces
            settings.showFullStackTraces
            settings.slowThreshold == 1234L
            !settings.showSummary
            !settings.showStatistics
            settings.showStandardStreams
            !settings.showPassedStandardStreams
            settings.showSkippedStandardStreams
            !settings.showFailedStandardStreams
            !settings.showPassed
            settings.showSkipped
            settings.showFailed
            settings.showSimpleNames
            settings.showOnlySlow
            settings.unicodeSymbols == false
            !settings.intellijTestConsole
    }

    def "records whether output goes to IntelliJ's test console"() {
        when:
            def settings = ResolvedTestLoggerSettings.from(testLoggerSettingsMock, ThemeType.MOCHA, ':test', true)
        then:
            settings.intellijTestConsole
    }
}
