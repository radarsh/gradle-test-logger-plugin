package com.adarshr.gradle.testlogger.functional

import static org.gradle.testkit.runner.TaskOutcome.FAILED
import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

class ConfigurationCacheSpec extends AbstractFunctionalSpec {
    
    private static final String ARGS = 'clean test --continue --console=plain'
    
    def "log output with the configuration cache is the same as without it (#description)"() {
        when:
            def cached = runWithConfigurationCache(project, buildFragment, ARGS)
            def uncached = rerun(project, ARGS, false)
        then:
            def cachedLines = parallel ? getParallelLoggerOutput(cached.output).lines : getLoggerOutput(cached.output).lines
            def uncachedLines = parallel ? getParallelLoggerOutput(uncached.output).lines : getLoggerOutput(uncached.output).lines
        and:
            !cachedLines.empty
            cachedLines == uncachedLines
        and:
            cached.task(':test').outcome == outcome
        where:
            description                          | project             | buildFragment                                                                                                                            | parallel | outcome
            'plain theme'                        | 'single-spock-test' | "testlogger { theme = 'plain'; slowThreshold = 5000 }"                                                                                   | false    | SUCCESS
            'standard theme'                     | 'many-spock-tests'  | "testlogger { theme = 'standard'; slowThreshold = 5000 }"                                                                                | false    | SUCCESS
            'mocha theme'                        | 'many-spock-tests'  | "testlogger { theme = 'mocha'; slowThreshold = 5000 }"                                                                                   | false    | SUCCESS
            'standard theme with std streams'    | 'single-spock-test' | "testlogger { theme = 'standard'; slowThreshold = 5000 }\ntest { testLogging { showStandardStreams = true; exceptionFormat = 'full' } }" | false    | SUCCESS
            'mocha theme in parallel (fallback)' | 'many-spock-tests'  | "test { useJUnitPlatform(); maxParallelForks = 2 }\ntestlogger { theme = 'mocha'; slowThreshold = 5000 }\nprintFirstNewLine = false"     | true     | SUCCESS
    }
    
    def "failing tests are logged the same with the configuration cache"() {
        when:
            def cached = runWithConfigurationCache(
                'sample-spock-tests',
                "testlogger { theme = 'standard'; slowThreshold = 5000 }",
                ARGS
            )
            def uncached = rerun('sample-spock-tests', ARGS, false)
        then:
            def cachedOutput = getLoggerOutput(cached.output)
            def uncachedOutput = getLoggerOutput(uncached.output)
        and:
            cachedOutput.lines.any { it.contains('FAILED') }
            cachedOutput.lines == uncachedOutput.lines
        and:
            cached.task(':test').outcome == FAILED
    }
    
    def "kotlin multiplatform js tests are logged the same with the configuration cache"() {
        given:
            def args = 'jsNodeTest --rerun-tasks --continue --console=plain'
        when:
            def cached = runWithConfigurationCache(
                'sample-kmp-tests',
                "testlogger { theme = 'standard'; slowThreshold = 5000 }",
                args
            )
            def uncached = rerun('sample-kmp-tests', args, false)
        then:
            def cachedLines = cached.output.readLines().findAll { it.contains('CalculatorTest') || it.contains('[js, node]') }
            def uncachedLines = uncached.output.readLines().findAll { it.contains('CalculatorTest') || it.contains('[js, node]') }
        and:
            cachedLines.any { it.contains('additionWorks[js, node] PASSED') }
            cachedLines.any { it.contains('subtractionIsBroken[js, node] FAILED') }
            cachedLines == uncachedLines
        and:
            cached.task(':jsNodeTest').outcome == FAILED
    }

    def "changing a system property between runs invalidates the cache and applies the new theme"() {
        when:
            runWithConfigurationCache('single-spock-test', "testlogger { theme = 'mocha'; slowThreshold = 5000 }", 'clean test --console=plain')
            def result = rerun('single-spock-test', 'clean test --console=plain --configuration-cache -Dtestlogger.theme=plain', false)
        then:
            !result.output.contains('Reusing configuration cache.')
            result.output.contains('Configuration cache entry stored.')
        and:
            def lines = getLoggerOutput(result.output).lines
            lines.size() == 4
            lines[3] == render('  Test this is a single test PASSED')
        and:
            result.task(':test').outcome == SUCCESS
    }
}
