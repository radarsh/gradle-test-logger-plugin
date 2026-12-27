package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestResultWrapper
import groovy.transform.CompileStatic
import groovy.transform.InheritConstructors

import static com.adarshr.gradle.testlogger.theme.ThemeType.PLAIN
import static com.adarshr.gradle.testlogger.util.RendererUtils.escape
import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

@CompileStatic
@InheritConstructors
class PlainTheme extends AbstractTheme {

    ThemeType type = PLAIN

    protected static final Map RESULT_TYPE_MAPPING = [
        (SUCCESS): 'PASSED',
        (FAILURE): 'FAILED',
        (SKIPPED): 'SKIPPED'
    ]

    @Override
    protected String suiteTextInternal(TestDescriptorWrapper descriptor) {
        "${'  ' * descriptor.depth}${descriptor.displayName}${lineSeparator()}"
    }

    @Override
    protected String testTextInternal(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        testTextInternal("${'  ' * descriptor.depth}Test ${descriptor.displayName} ${RESULT_TYPE_MAPPING[result.resultType]}", descriptor, result)
    }

    protected String testTextInternal(String start, TestDescriptorWrapper descriptor, TestResultWrapper result) {
        def line = new StringBuilder(start)

        if (result.tooSlow) {
            line << " (${result.duration})"
        }

        if (result.resultType == FAILURE) {
            line << exceptionText(descriptor, result)
        }

        line
    }

    @Override
    protected String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result, int indent) {
        super.exceptionText(descriptor, result, getType().parallel ? indent : indent * descriptor.depth)
    }

    @Override
    String summaryText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        if (!settings.showSummary) {
            return ''
        }

        def line = new StringBuilder()

        line << "${result.resultType}: "
        line << "Executed ${result.testCount} tests in ${result.duration}"

        def breakdown = getBreakdown(result)

        if (breakdown) {
            line << ' (' << breakdown.join(', ') << ')'
        }

        line << lineSeparator()
    }

    private static List getBreakdown(TestResultWrapper result) {
        def breakdown = []

        if (result.failedTestCount) {
            breakdown << "${result.failedTestCount} failed"
        }

        if (result.skippedTestCount) {
            breakdown << "${result.skippedTestCount} skipped"
        }

        breakdown
    }

    @Override
    String aggregateSummaryText(List<TaskTestSummary> summaries) {
        def pathWidth = width(summaries) { escape(it.taskPath) }
        def countWidth = width(summaries) { "${it.testCount} tests".toString() }
        def breakdownWidth = width(summaries) { breakdownText(it) }

        def text = new StringBuilder("Overall summary${lineSeparator()}${lineSeparator()}")

        summaries.each { summary ->
            text << "  ${escape(summary.taskPath).padRight(pathWidth)}  "
            text << "${summary.resultType.toString().padRight(7)}  "
            text << "${"${summary.testCount} tests".padRight(countWidth)}  "
            text << "${breakdownText(summary).padRight(breakdownWidth)}  "
            text << "${summary.duration}${lineSeparator()}"
        }

        def failingSummaries = summaries.findAll { it.failedTests }
        if (failingSummaries) {
            text << "${lineSeparator()}  Failing tests${lineSeparator()}"
            failingSummaries.each { summary ->
                text << "${lineSeparator()}    ${escape(summary.taskPath)}${lineSeparator()}"
                summary.failedTests.each { failure ->
                    def trail = failure.trail ? "${failure.trail} " : ''
                    text << "      ${trail}${failure.displayName} ${RESULT_TYPE_MAPPING[FAILURE]}${lineSeparator()}"
                }
            }
        }

        def breakdown = breakdown(totalFailed(summaries), totalSkipped(summaries))

        text << lineSeparator()
        text << "${overallResultType(summaries)}: "
        text << "Executed ${totalTests(summaries)} tests in ${wallDuration(summaries)} across ${summaries.size()} test tasks"

        if (breakdown) {
            text << ' (' << breakdown.join(', ') << ')'
        }

        text << lineSeparator()
        text.toString()
    }

    @Override
    protected String suiteStandardStreamTextInternal(TestDescriptorWrapper descriptor, String lines) {
        standardStreamTextInternal(lines, descriptor.depth * 2 + 2)
    }

    @Override
    protected String testStandardStreamTextInternal(TestDescriptorWrapper descriptor, String lines) {
        standardStreamTextInternal(lines, descriptor.depth * 2 + 2)
    }

    protected String standardStreamTextInternal(String lines, int indent) {
        if (!settings.showStandardStreams || !lines) {
            return ''
        }

        lines = escape(lines)

        def indentation = ' ' * indent
        def line = new StringBuilder(lineSeparator())

        line << lines.split($/${lineSeparator()}/$).collect {
            "${indentation}${it}"
        }.join(lineSeparator())

        line << lineSeparator()
    }

    @Override
    String statistics(List<TestDescriptorWrapper> failures, List<DescribableResult> slowest, List<DescribableResult> slowestSuites) {
        if (!settings.showStatistics || (!failures && !slowest && !slowestSuites)) {
            return ''
        }

        def stats = new StringBuilder()
        stats << "Statistics${lineSeparator()}"

        if (failures) {
            stats << "${lineSeparator()}  Failing tests${lineSeparator()}${lineSeparator()}"
            failures.each { failure ->
                def trail = failure.trail ? "${failure.trail} " : ''
                stats << "    ${trail}${failure.displayName} ${RESULT_TYPE_MAPPING[FAILURE]}${lineSeparator()}"
            }
        }

        if (slowest) {
            stats << "${lineSeparator()}  Slowest tests (top 10)${lineSeparator()}${lineSeparator()}"
            slowest.sort(false) { -it.result.durationMillis }.take(10).each { slow ->
                def trail = slow.descriptor.trail ? "${slow.descriptor.trail} " : ''
                stats << "    ${trail}${slow.descriptor.displayName} ${RESULT_TYPE_MAPPING[slow.result.resultType]} (${slow.result.duration})${lineSeparator()}"
            }
        }

        if (slowestSuites) {
            stats << "${lineSeparator()}  Slowest classes (top 10)${lineSeparator()}${lineSeparator()}"
            slowestSuites.sort(false) { -it.result.durationMillis }.take(10).each { slow ->
                def trail = slow.descriptor.trail ? "${slow.descriptor.trail} " : ''
                stats << "    ${trail}${slow.descriptor.displayName} (${slow.result.duration})${lineSeparator()}"
            }
        }

        stats.toString()
    }
}
