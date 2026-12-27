package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestResultWrapper
import groovy.transform.CompileStatic
import groovy.transform.InheritConstructors
import org.gradle.api.tasks.testing.TestResult.ResultType

import static com.adarshr.gradle.testlogger.theme.ThemeType.MOCHA
import static com.adarshr.gradle.testlogger.util.RendererUtils.escape
import static java.lang.System.lineSeparator
import static org.gradle.api.tasks.testing.TestResult.ResultType.*

@CompileStatic
@InheritConstructors
class MochaTheme extends AbstractTheme {

    ThemeType type = MOCHA

    @Override
    protected String suiteTextInternal(TestDescriptorWrapper descriptor) {
        "  ${'  ' * descriptor.depth}[erase-ahead,default]${descriptor.displayName}[/]${lineSeparator()}"
    }

    @Override
    protected String testTextInternal(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        testTextInternal("  ${'  ' * descriptor.depth}[erase-ahead]", descriptor, result)
    }

    protected String testTextInternal(String start, TestDescriptorWrapper descriptor, TestResultWrapper result) {
        def line = new StringBuilder(start)

        switch (result.resultType) {
            case SUCCESS:
                line << "[green]${getSymbol(result.resultType)}[grey] ${descriptor.displayName}"
                showDurationIfSlow(result, line)
                break
            case FAILURE:
                line << "[red]${getSymbol(result.resultType)} ${descriptor.displayName}"
                showDurationIfSlow(result, line)
                line << exceptionText(descriptor, result)
                break
            case SKIPPED:
                line << "[cyan]${getSymbol(result.resultType)} ${descriptor.displayName}"
                break
        }

        line << '[/]'
    }

    private static void showDurationIfSlow(TestResultWrapper result, StringBuilder line) {
        if (result.tooSlow) {
            line << "[red] (${result.duration})"
        } else if (result.mediumSlow) {
            line << "[yellow] (${result.duration})"
        }
    }

    private static String getSymbol(ResultType resultType) {
        switch (resultType) {
            case SUCCESS: return windows ? '√' : '✔'
            case FAILURE: return windows ? 'X' : '✘'
            case SKIPPED: return '-'
        }
    }

    private static boolean getWindows() {
        System.getProperty('os.name').startsWith('Windows')
    }

    @Override
    String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        exceptionText(descriptor, result, 6 * descriptor.depth)
    }

    @Override
    protected String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result, int indent) {
        def exceptionText = super.exceptionText(descriptor, result, indent)

        exceptionText ? "[red]${exceptionText}" : ''
    }

    @Override
    String summaryText(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        return summaryText(descriptor, result, 2)
    }

    protected String summaryText(TestDescriptorWrapper descriptor, TestResultWrapper result, int indent) {
        if (!settings.showSummary) {
            return ''
        }

        def indentation = ' ' * indent
        def line = new StringBuilder()

        line << "${indentation}[erase-ahead,green]${result.successfulTestCount} passing [grey](${result.duration})"

        if (result.skippedTestCount) {
            line << "${lineSeparator()}${indentation}[erase-ahead,cyan]${result.skippedTestCount} pending"
        }
        if (result.failedTestCount) {
            line << "${lineSeparator()}${indentation}[erase-ahead,red]${result.failedTestCount} failing"
        }

        line << "[/]${lineSeparator()}"
    }

    @Override
    String aggregateSummaryText(List<TaskTestSummary> summaries) {
        def pathWidth = width(summaries) { escape(it.taskPath) }
        def countWidth = width(summaries) { "${it.testCount} tests".toString() }
        def breakdownWidth = width(summaries) { breakdownText(it) }

        def text = new StringBuilder("  [erase-ahead,bold]Overall summary[/]${lineSeparator()}${lineSeparator()}")

        summaries.each { summary ->
            def symbol = summary.resultType == FAILURE ? "[red]${getSymbol(FAILURE)}" : "[green]${getSymbol(SUCCESS)}"

            text << "    [erase-ahead]${symbol} [default]${escape(summary.taskPath).padRight(pathWidth)}  "
            text << "[grey]${"${summary.testCount} tests".padRight(countWidth)}  "
            text << "${breakdownText(summary).padRight(breakdownWidth)}  "
            text << "(${summary.duration})[/]${lineSeparator()}"
        }

        def failingSummaries = summaries.findAll { it.failedTests }
        if (failingSummaries) {
            text << "${lineSeparator()}    [erase-ahead,default]Failing tests[/]${lineSeparator()}"
            failingSummaries.each { summary ->
                text << "${lineSeparator()}      [erase-ahead,bold]${escape(summary.taskPath)}[/]${lineSeparator()}"
                summary.failedTests.each { failure ->
                    def trail = failure.trail ? "[default]${failure.trail} " : ''
                    text << "        [erase-ahead]${trail}[red]${getSymbol(FAILURE)} ${failure.displayName}[/]${lineSeparator()}"
                }
            }
        }

        def failed = totalFailed(summaries)
        def skipped = totalSkipped(summaries)
        def passed = totalTests(summaries) - failed - skipped

        text << lineSeparator()
        text << "  [erase-ahead,green]${passed} passing [grey](${wallDuration(summaries)}) across ${summaries.size()} test tasks"

        if (skipped) {
            text << "${lineSeparator()}  [erase-ahead,cyan]${skipped} pending"
        }
        if (failed) {
            text << "${lineSeparator()}  [erase-ahead,red]${failed} failing"
        }

        text << "[/]${lineSeparator()}"
        text.toString()
    }

    @Override
    protected String suiteStandardStreamTextInternal(TestDescriptorWrapper descriptor, String lines) {
        standardStreamTextInternal(lines, descriptor.depth * 2 + 4)
    }

    @Override
    protected String testStandardStreamTextInternal(TestDescriptorWrapper descriptor, String lines) {
        standardStreamTextInternal(lines, descriptor.depth * 2 + 6)
    }

    protected String standardStreamTextInternal(String lines, int indent) {
        if (!settings.showStandardStreams || !lines) {
            return ''
        }

        lines = escape(lines)

        def indentation = ' ' * indent
        def line = new StringBuilder("[grey]${lineSeparator()}")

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
        stats << "  [erase-ahead,bold]Statistics[/]${lineSeparator()}"

        if (failures) {
            stats << "${lineSeparator()}    [erase-ahead,default]Failing tests[/]${lineSeparator()}${lineSeparator()}"
            failures.each { failure ->
                def trail = failure.trail ? "[default]${failure.trail} " : ''
                stats << "      [erase-ahead]${trail}[red]${getSymbol(FAILURE)} ${failure.displayName}[/]${lineSeparator()}"
            }
        }

        if (slowest) {
            stats << "${lineSeparator()}    [erase-ahead,default]Slowest tests (top 10)[/]${lineSeparator()}${lineSeparator()}"

            slowest.sort(false) { -it.result.durationMillis }.take(10).each { slow ->
                def trail = slow.descriptor.trail ? "[default]${slow.descriptor.trail} " : ''
                stats << "      [erase-ahead]${trail}"

                switch (slow.result.resultType) {
                    case SUCCESS:
                        stats << "[green]${getSymbol(SUCCESS)}[grey] ${slow.descriptor.displayName}"
                        break
                    case FAILURE:
                        stats << "[red]${getSymbol(FAILURE)} ${slow.descriptor.displayName}"
                        break
                    case SKIPPED:
                        stats << "[cyan]${getSymbol(SKIPPED)} ${slow.descriptor.displayName}"
                        break
                }

                showDurationIfSlow(slow.result, stats)
                stats << "[/]${lineSeparator()}"
            }
        }

        if (slowestSuites) {
            stats << "${lineSeparator()}    [erase-ahead,default]Slowest classes (top 10)[/]${lineSeparator()}${lineSeparator()}"

            slowestSuites.sort(false) { -it.result.durationMillis }.take(10).each { slow ->
                def trail = slow.descriptor.trail ? "${slow.descriptor.trail} " : ''
                def colour = slow.result.tooSlow ? 'red' : slow.result.mediumSlow ? 'yellow' : 'grey'
                stats << "      [erase-ahead,default]${trail}${slow.descriptor.displayName}[${colour}] (${slow.result.duration})[/]${lineSeparator()}"
            }
        }

        stats.toString()
    }
}
