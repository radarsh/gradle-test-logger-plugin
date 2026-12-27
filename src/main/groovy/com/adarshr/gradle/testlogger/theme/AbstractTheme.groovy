package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestLoggerExtension
import com.adarshr.gradle.testlogger.TestResultWrapper
import groovy.transform.CompileStatic
import groovy.transform.stc.ClosureParams
import groovy.transform.stc.SimpleType
import org.gradle.api.tasks.testing.TestResult.ResultType

import static com.adarshr.gradle.testlogger.util.RendererUtils.escape
import static com.adarshr.gradle.testlogger.util.TimeUtils.humanDuration
import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.FAILURE
import static org.gradle.api.tasks.testing.TestResult.ResultType.SUCCESS

@CompileStatic
abstract class AbstractTheme implements Theme {

    protected final TestLoggerExtension extension

    protected AbstractTheme(TestLoggerExtension extension) {
        this.extension = extension
    }

    @Override
    final String suiteText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        result.loggable ? suiteTextInternal(descriptor) : ''
    }

    protected abstract String suiteTextInternal(TestDescriptorWrapper descriptor)

    @Override
    final String testText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        result.loggable ? testTextInternal(descriptor, result) : ''
    }

    protected abstract String testTextInternal(TestDescriptorWrapper descriptor, TestResultWrapper result)

    @Override
    String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        exceptionText(descriptor, result, 2)
    }

    @Override
    final String suiteStandardStreamText(TestDescriptorWrapper descriptor, String lines, TestResultWrapper result) {
        result.loggable ? suiteStandardStreamTextInternal(descriptor, lines) : ''
    }

    protected abstract suiteStandardStreamTextInternal(TestDescriptorWrapper descriptor, String lines)

    @Override
    final String testStandardStreamText(TestDescriptorWrapper descriptor, String lines, TestResultWrapper result) {
        result.standardStreamLoggable ? testStandardStreamTextInternal(descriptor, lines) : ''
    }

    protected abstract testStandardStreamTextInternal(TestDescriptorWrapper descriptor, String lines)

    protected static ResultType overallResultType(List<TaskTestSummary> summaries) {
        summaries.any { it.resultType == FAILURE } ? FAILURE : SUCCESS
    }

    protected static long totalTests(List<TaskTestSummary> summaries) {
        (long) summaries.sum(0L) { TaskTestSummary it -> it.testCount }
    }

    protected static long totalFailed(List<TaskTestSummary> summaries) {
        (long) summaries.sum(0L) { TaskTestSummary it -> it.failedTestCount }
    }

    protected static long totalSkipped(List<TaskTestSummary> summaries) {
        (long) summaries.sum(0L) { TaskTestSummary it -> it.skippedTestCount }
    }

    protected static String wallDuration(List<TaskTestSummary> summaries) {
        long start = summaries.collect { it.startTime }.min()
        long end = summaries.collect { it.endTime }.max()

        humanDuration(end - start)
    }

    protected static List<String> breakdown(long failed, long skipped) {
        List<String> breakdown = []

        if (failed) {
            breakdown << "${failed} failed".toString()
        }

        if (skipped) {
            breakdown << "${skipped} skipped".toString()
        }

        breakdown
    }

    protected static String breakdownText(TaskTestSummary summary) {
        def breakdown = breakdown(summary.failedTestCount, summary.skippedTestCount)

        breakdown ? "(${breakdown.join(', ')})" : ''
    }

    protected static int width(List<TaskTestSummary> summaries,
                               @ClosureParams(value = SimpleType, options = 'com.adarshr.gradle.testlogger.TaskTestSummary') Closure<String> column) {
        (int) summaries.collect { column(it).length() }.max()
    }

    protected String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result, int indent) {
        def line = new StringBuilder()

        if (!extension.showExceptions || result.exception == null) {
            return line
        }

        line << "${lineSeparator()}${lineSeparator()}"

        new StackTracePrinter(descriptor, ' ' * indent, line, extension)
            .printStackTrace(result.exception)
            .toString()
    }

    @CompileStatic
    private static class StackTracePrinter {
        final TestDescriptorWrapper descriptor
        final String indentation
        final StringBuilder line
        final TestLoggerExtension extension

        StackTracePrinter(TestDescriptorWrapper descriptor, String indentation, StringBuilder line, TestLoggerExtension extension) {
            this.descriptor = descriptor
            this.indentation = indentation
            this.line = line
            this.extension = extension
        }

        StackTracePrinter printStackTrace(Throwable exception, List<StackTraceElement> parentStackTrace = [], boolean cause = false) {
            if (cause) {
                line << "${indentation}Caused by: "
            }

            line << message(exception, cause)
            line << lineSeparator()

            if (!extension.showStackTraces) {
                return this
            }

            def filteredTrace = filter(exception.stackTrace)

            line << stackTrace(filteredTrace, countCommonFrames(parentStackTrace, filteredTrace))
            line << lineSeparator()

            if (extension.showCauses && exception.cause) {
                printStackTrace(exception.cause, filteredTrace, true)
            }

            this
        }

        String message(Throwable exception, boolean cause) {
            exception.toString()
                .trim()
                .readLines()
                .withIndex()
                .collect { String message, index ->
                    "${index != 0 || !cause ? indentation : ''}${escape(message)}"
                }.join(lineSeparator())
        }

        String stackTrace(List<StackTraceElement> stackTrace, int commonFrames) {
            def trace = new StringBuilder(stackTrace
                .subList(0, stackTrace.size() - commonFrames)
                .collect {
                    "${indentation}    at ${escape(it.toString())}"
                }.join(lineSeparator()))

            if (commonFrames) {
                trace << "${lineSeparator()}${indentation}    ... ${commonFrames} more"
            }

            trace.toString()
        }

        int countCommonFrames(List<StackTraceElement> parentStackTrace, List<StackTraceElement> stackTrace) {
            int count = 0

            if (parentStackTrace.empty) {
                return count;
            }

            int i = stackTrace.size() - 1, j = parentStackTrace.size() - 1

            while (i >= 1 && j >= 0 && stackTrace[i] == parentStackTrace[j]) {
                ++count; i--; j--
            }

            count
        }

        List<StackTraceElement> filter(StackTraceElement[] stackTrace) {
            if (extension.showFullStackTraces) {
                return stackTrace.toList()
            }

            stackTrace.find {
                it.className == descriptor.className
            }.collect {
                it as StackTraceElement
            }
        }

        @Override
        String toString() {
            line.toString()
        }
    }
}
