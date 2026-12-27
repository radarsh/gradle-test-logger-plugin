package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.ResolvedTestLoggerSettings
import com.adarshr.gradle.testlogger.TestLoggerSettings
import com.adarshr.gradle.testlogger.theme.ThemeType
import org.gradle.api.logging.LogLevel
import org.gradle.api.provider.Provider
import spock.lang.Specification

class TestLoggerWrapperSpec extends Specification {

    def settingsProvider = Mock(Provider)

    def "wrapper delegates to sequential test logger if parallel theme is not applied"() {
        given:
            settingsProvider.get() >> resolved(ThemeType.STANDARD)
        when:
            def wrapper = new TestLoggerWrapper(settingsProvider, null)
        then:
            wrapper.testLoggerDelegate instanceof SequentialTestLogger
    }

    def "wrapper delegates to parallel test logger if parallel theme is applied"() {
        given:
            settingsProvider.get() >> resolved(ThemeType.STANDARD_PARALLEL)
        when:
            def wrapper = new TestLoggerWrapper(settingsProvider, null)
        then:
            wrapper.testLoggerDelegate instanceof ParallelTestLogger
    }

    def "settings are resolved lazily and only once"() {
        given:
            def wrapper = new TestLoggerWrapper(settingsProvider, null)
        when:
            wrapper.testLoggerDelegate
            wrapper.testLoggerDelegate
        then:
            1 * settingsProvider.get() >> resolved(ThemeType.MOCHA)
    }

    private ResolvedTestLoggerSettings resolved(ThemeType theme) {
        ResolvedTestLoggerSettings.from(Mock(TestLoggerSettings) {
            getLogLevel() >> LogLevel.LIFECYCLE
            getSlowThreshold() >> 2000L
        }, theme, ':test')
    }
}
