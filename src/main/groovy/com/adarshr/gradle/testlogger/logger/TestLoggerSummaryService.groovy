package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.renderer.AnsiTextRenderer
import com.adarshr.gradle.testlogger.theme.ThemeFactory
import com.adarshr.gradle.testlogger.theme.ThemeType
import groovy.transform.CompileStatic
import org.gradle.api.logging.LogLevel
import org.gradle.api.logging.Logging
import org.gradle.api.provider.Property
import org.gradle.api.services.BuildService
import org.gradle.api.services.BuildServiceParameters

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean

@CompileStatic
abstract class TestLoggerSummaryService implements BuildService<Params> {

    static final String NAME = 'testLoggerSummary'

    private static final int MIN_TASKS = 2

    private final Queue<TaskTestSummary> results = new ConcurrentLinkedQueue<>()
    private final AtomicBoolean printed = new AtomicBoolean()
    private final AtomicBoolean intellijTestConsole = new AtomicBoolean()

    interface Params extends BuildServiceParameters {
        Property<ThemeType> getTheme()

        Property<LogLevel> getLogLevel()

        Property<Boolean> getEnabled()

        Property<Boolean> getPlainConsole()

        Property<Boolean> getUnicodeSymbols()
    }

    void record(TaskTestSummary summary) {
        record(summary, false)
    }

    /**
     * @param intellijTestConsole whether the task that produced the summary writes to IntelliJ's test console, in
     * which case the aggregate summary has to use it too (see {@link com.adarshr.gradle.testlogger.util.IntelliJTestConsole})
     */
    void record(TaskTestSummary summary, boolean intellijTestConsole) {
        results.add(summary)

        if (intellijTestConsole) {
            this.intellijTestConsole.set(true)
        }
    }

    List<TaskTestSummary> getResults() {
        results.toList().sort { it.taskPath }
    }

    void printSummary() {
        if (!printed.compareAndSet(false, true)) {
            return
        }

        def text = summaryText()

        if (text) {
            def logger = new ConsoleLogger(Logging.getLogger(TestLoggerSummaryService), parameters.logLevel.get(), new AnsiTextRenderer(), intellijTestConsole.get())
            logger.logNewLine()
            logger.log text
        }
    }

    String summaryText() {
        def summaries = getResults()

        if (!parameters.enabled.get() || summaries.size() < MIN_TASKS) {
            return ''
        }

        ThemeFactory.getTheme(parameters.theme.get(), parameters.plainConsole.get(), parameters.unicodeSymbols.get())
            .aggregateSummaryText(summaries)
    }
}
