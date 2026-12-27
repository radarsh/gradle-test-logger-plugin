package com.adarshr.gradle.testlogger.functional

import static java.lang.System.lineSeparator

class AggregateSummarySpec extends AbstractFunctionalSpec {

    private static final String PROJECT = 'multi-project-spock-tests'

    def "aggregate summary is printed after all test tasks have finished"() {
        when:
            def result = run(PROJECT, 'clean test --console=plain')
        then:
            def lines = aggregateSummary(result.output)
            lines.size() == 6
            lines[0] == 'Overall summary'
            lines[1] == ''
            lines[2] ==~ /  :core:test {5}SUCCESS  3 tests  \(1 skipped\)  \d.*/
            lines[3] ==~ /  :service:test  SUCCESS  2 tests {15}\d.*/
            lines[4] == ''
            lines[5] ==~ /SUCCESS: Executed 5 tests in \d.* across 2 test tasks \(1 skipped\)/
    }

    def "aggregate summary includes failures when the build continues after a failure"() {
        when:
            def result = run(PROJECT, 'clean test --continue --console=plain -Pfail=true')
        then:
            def lines = aggregateSummary(result.output)
            lines[2] ==~ /  :core:test {5}SUCCESS  3 tests  \(1 skipped\)  \d.*/
            lines[3] ==~ /  :service:test  FAILURE  2 tests  \(1 failed\) {3}\d.*/
            lines[5] == '  Failing tests'
            lines[7] == '    :service:test'
            lines[8] == '      com.adarshr.test.ServiceSpec service test that fails on demand FAILED'
            lines.last() ==~ /FAILURE: Executed 5 tests in \d.* across 2 test tasks \(1 failed, 1 skipped\)/
    }

    def "aggregate summary is printed when a test failure stops the build"() {
        when:
            def result = run(PROJECT, 'clean test --console=plain -Pfail=true')
        then:
            result.output.contains('BUILD FAILED')
        and:
            def lines = aggregateSummary(result.output)
            lines.contains('  Failing tests')
            lines.contains('      com.adarshr.test.ServiceSpec service test that fails on demand FAILED')
            lines.last() ==~ /FAILURE: Executed 5 tests in \d.* across 2 test tasks \(1 failed, 1 skipped\)/
    }

    def "aggregate summary uses the theme of the root project"() {
        when:
            def result = run(PROJECT, "testlogger { theme = 'standard' }", 'clean test')
        then:
            result.output.contains(render("[erase-ahead,bold]Overall summary[/]"))
            result.output.contains(render("[erase-ahead,bold,green]SUCCESS: [default]Executed 5 tests"))
    }

    def "aggregate summary works with the configuration cache"() {
        when:
            run(PROJECT, 'help')
            rerun(PROJECT, 'clean test --console=plain --configuration-cache', false)
            def result = rerun(PROJECT, 'clean test --console=plain --configuration-cache', false)
        then:
            result.output.contains('Reusing configuration cache.')
            aggregateSummary(result.output)[5] ==~ /SUCCESS: Executed 5 tests in \d.* across 2 test tasks \(1 skipped\)/
    }

    def "aggregate summary can be disabled in the root project"() {
        when:
            def result = run(PROJECT, 'testlogger { showAggregateSummary = false }', 'clean test --console=plain')
        then:
            result.output.contains('BUILD SUCCESSFUL')
            !result.output.contains('Overall summary')
    }

    def "aggregate summary can be disabled using a system property"() {
        when:
            def result = run(PROJECT, 'clean test --console=plain -Dtestlogger.showAggregateSummary=false')
        then:
            result.output.contains('BUILD SUCCESSFUL')
            !result.output.contains('Overall summary')
    }

    def "aggregate summary is not printed when only one test task ran"() {
        when:
            def result = run('single-spock-test', 'clean test --console=plain')
        then:
            result.output.contains('BUILD SUCCESSFUL')
            !result.output.contains('Overall summary')
    }

    private static List<String> aggregateSummary(String output) {
        def lines = output.readLines()
        def start = lines.indexOf('Overall summary')
        def end = lines.findIndexOf(start) { it ==~ /(SUCCESS|FAILURE): Executed .* test tasks.*/ }

        assert start >= 0 && end > start: "No aggregate summary found in:${lineSeparator()}${output}"

        lines.subList(start, end + 1)
    }
}
