package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.theme.ThemeType
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import spock.lang.Specification

import static com.adarshr.gradle.testlogger.theme.ThemeType.MOCHA
import static com.adarshr.gradle.testlogger.theme.ThemeType.PLAIN
import static com.adarshr.gradle.testlogger.theme.ThemeType.STANDARD
import static org.gradle.api.logging.LogLevel.LIFECYCLE
import static org.gradle.api.tasks.testing.TestResult.ResultType.SUCCESS

class TestLoggerSummaryServiceSpec extends Specification {

    Project project = ProjectBuilder.builder().build()

    def "results are sorted by task path"() {
        given:
            def service = service()
        when:
            service.record(summary(':web:test'))
            service.record(summary(':api:test'))
            service.record(summary(':core:test'))
        then:
            service.results*.taskPath == [':api:test', ':core:test', ':web:test']
    }

    def "summary text is empty when fewer than two test tasks reported results"() {
        given:
            def service = service()
        when:
            service.record(summary(':api:test'))
        then:
            service.summaryText() == ''
    }

    def "summary text is empty when the aggregate summary is disabled"() {
        given:
            def service = service(false)
        when:
            service.record(summary(':api:test'))
            service.record(summary(':core:test'))
        then:
            service.summaryText() == ''
    }

    def "summary text is rendered using the configured theme"() {
        given:
            def service = service(true, STANDARD)
        when:
            service.record(summary(':api:test'))
            service.record(summary(':core:test'))
        then:
            service.summaryText().startsWith('[erase-ahead,bold]Overall summary[/]')
    }

    def "summary text uses the plain theme when the console is plain"() {
        given:
            def service = service(true, STANDARD, true)
        when:
            service.record(summary(':api:test'))
            service.record(summary(':core:test'))
        then:
            service.summaryText().startsWith('Overall summary')
    }

    def "summary text uses Unicode symbols of the mocha theme when supported"() {
        given:
            def service = service(true, MOCHA, false, true)
        when:
            service.record(summary(':api:test'))
            service.record(summary(':core:test'))
        then:
            service.summaryText().contains('[green]✔ [default]:api:test')
    }

    def "summary text uses fallback symbols of the mocha theme when Unicode symbols are not supported"() {
        given:
            def service = service(true, MOCHA, false, false)
        when:
            service.record(summary(':api:test'))
            service.record(summary(':core:test'))
        then:
            service.summaryText().contains('[green]√ [default]:api:test')
    }

    private TestLoggerSummaryService service(boolean enabled = true, ThemeType theme = PLAIN, boolean plainConsole = false,
                                             boolean unicodeSymbols = true) {
        project.gradle.sharedServices.registerIfAbsent("summary-${enabled}-${theme}-${plainConsole}-${unicodeSymbols}", TestLoggerSummaryService) {
            it.parameters.theme.set(theme)
            it.parameters.logLevel.set(LIFECYCLE)
            it.parameters.enabled.set(enabled)
            it.parameters.plainConsole.set(plainConsole)
            it.parameters.unicodeSymbols.set(unicodeSymbols)
        }.get()
    }

    private static TaskTestSummary summary(String taskPath) {
        new TaskTestSummary(taskPath, SUCCESS, 1, 0, 0, 0, 10)
    }
}
