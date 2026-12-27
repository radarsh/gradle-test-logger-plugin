package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestResultWrapper
import groovy.transform.CompileStatic
import groovy.transform.InheritConstructors

import static com.adarshr.gradle.testlogger.theme.ThemeType.STANDARD
import static com.adarshr.gradle.testlogger.util.RendererUtils.escape
import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

@CompileStatic
@InheritConstructors
class StandardTheme extends AbstractTheme {

    ThemeType type = STANDARD

    @Override
    protected String suiteTextInternal(TestDescriptorWrapper descriptor) {
        "[erase-ahead,bold]${'  ' * descriptor.depth}${descriptor.displayName}[/]${lineSeparator()}"
    }

    @Override
    protected String testTextInternal(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        testTextInternal("[erase-ahead,bold]${'  ' * descriptor.depth}Test [bold-off]${descriptor.displayName}", descriptor, result)
    }

    protected String testTextInternal(String start, TestDescriptorWrapper descriptor, TestResultWrapper result) {
        def line = new StringBuilder(start)

        switch (result.resultType) {
            case SUCCESS:
                line << '[green] PASSED'
                showDurationIfSlow(result, line)
                break
            case FAILURE:
                line << '[red] FAILED'
                showDurationIfSlow(result, line)
                line << exceptionText(descriptor, result)
                break
            case SKIPPED:
                line << '[yellow] SKIPPED'
                break
        }

        line << '[/]'
    }

    private void showDurationIfSlow(TestResultWrapper result, StringBuilder line) {
        if (result.tooSlow) {
            line << "[red] (${result.duration})"
        } else if (result.mediumSlow) {
            line << "[yellow] (${result.duration})"
        }
    }

    @Override
    protected String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result, int indent) {
        def exceptionText = super.exceptionText(descriptor, result, getType().parallel ? indent : indent * descriptor.depth)

        exceptionText ? "[red]${exceptionText}" : ''
    }

    @Override
    String summaryText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        if (!settings.showSummary) {
            return ''
        }

        def colour = result.resultType == FAILURE ? 'red' : 'green'
        def line = new StringBuilder()

        line << "[erase-ahead,bold,${colour}]${result.resultType}: "
        line << "[default]Executed ${result.testCount} tests in ${result.duration}"

        def breakdown = getBreakdown(result)

        if (breakdown) {
            line << ' (' << breakdown.join(', ') << ')'
        }

        line << "[/]${lineSeparator()}"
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

        def text = new StringBuilder("[erase-ahead,bold]Overall summary[/]${lineSeparator()}${lineSeparator()}")

        summaries.each { summary ->
            def colour = summary.resultType == FAILURE ? 'red' : 'green'

            text << "  [erase-ahead,bold]${escape(summary.taskPath).padRight(pathWidth)}[bold-off]  "
            text << "[${colour}]${summary.resultType.toString().padRight(7)}[default]  "
            text << "${"${summary.testCount} tests".padRight(countWidth)}  "
            text << "${breakdownText(summary).padRight(breakdownWidth)}  "
            text << "${summary.duration}[/]${lineSeparator()}"
        }

        def failingSummaries = summaries.findAll { it.failedTests }
        if (failingSummaries) {
            text << "${lineSeparator()}  [erase-ahead,default]Failing tests[/]${lineSeparator()}"
            failingSummaries.each { summary ->
                text << "${lineSeparator()}    [erase-ahead,bold]${escape(summary.taskPath)}[/]${lineSeparator()}"
                summary.failedTests.each { failure ->
                    def trail = failure.trail ? "${failure.trail}[bold-off] " : '[bold-off]'
                    text << "      [erase-ahead,bold]${trail}${failure.displayName}[red] FAILED[/]${lineSeparator()}"
                }
            }
        }

        def resultType = overallResultType(summaries)
        def colour = resultType == FAILURE ? 'red' : 'green'
        def breakdown = breakdown(totalFailed(summaries), totalSkipped(summaries))

        text << lineSeparator()
        text << "[erase-ahead,bold,${colour}]${resultType}: "
        text << "[default]Executed ${totalTests(summaries)} tests in ${wallDuration(summaries)} across ${summaries.size()} test tasks"

        if (breakdown) {
            text << ' (' << breakdown.join(', ') << ')'
        }

        text << "[/]${lineSeparator()}"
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
        def line = new StringBuilder("[default]${lineSeparator()}")

        line << lines.split($/${lineSeparator()}/$).collect {
            "${indentation}${it}"
        }.join(lineSeparator())

        line << "[/]${lineSeparator()}"
    }

    @Override
    String statistics(List<TestDescriptorWrapper> failures, List<DescribableResult> slowest, List<DescribableResult> slowestSuites) {
        if (!settings.showStatistics || (!failures && !slowest && !slowestSuites)) {
            return ''
        }

        def stats = new StringBuilder()
        stats << "[erase-ahead,bold]Statistics[/]${lineSeparator()}"

        if (failures) {
            stats << "${lineSeparator()}  [erase-ahead,default]Failing tests[/]${lineSeparator()}${lineSeparator()}"
            failures.each { failure ->
                def trail = failure.trail ? "${failure.trail}[bold-off] " : '[bold-off]'
                stats << "    [erase-ahead,bold]${trail}${failure.displayName}[red] FAILED[/]${lineSeparator()}"
            }
        }

        if (slowest) {
            stats << "${lineSeparator()}  [erase-ahead,default]Slowest tests (top 10)[/]${lineSeparator()}${lineSeparator()}"

            slowest.sort(false) { -it.result.durationMillis }.take(10).each { slow ->
                def trail = slow.descriptor.trail ? "${slow.descriptor.trail}[bold-off] " : '[bold-off]'
                stats << "    [erase-ahead,bold]${trail}${slow.descriptor.displayName}"

                switch (slow.result.resultType) {
                    case SUCCESS:
                        stats << '[green] PASSED'
                        break
                    case FAILURE:
                        stats << '[red] FAILED'
                        break
                    case SKIPPED:
                        stats << '[yellow] SKIPPED'
                        break
                }

                showDurationIfSlow(slow.result, stats)
                stats << "[/]${lineSeparator()}"
            }
        }

        if (slowestSuites) {
            stats << "${lineSeparator()}  [erase-ahead,default]Slowest classes (top 10)[/]${lineSeparator()}${lineSeparator()}"

            slowestSuites.sort(false) { -it.result.durationMillis }.take(10).each { slow ->
                def trail = slow.descriptor.trail ? "${slow.descriptor.trail} " : ''
                def colour = slow.result.tooSlow ? 'red' : slow.result.mediumSlow ? 'yellow' : 'default'
                stats << "    [erase-ahead,bold]${trail}${slow.descriptor.displayName}[bold-off,${colour}] (${slow.result.duration})[/]${lineSeparator()}"
            }
        }

        stats.toString()
    }
}
