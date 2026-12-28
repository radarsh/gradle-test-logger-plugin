package com.adarshr.gradle.testlogger.functional

import java.nio.charset.StandardCharsets

import static org.gradle.testkit.runner.TaskOutcome.SUCCESS

/**
 * IntelliJ's Gradle test console only decodes ANSI sequences in output wrapped in its {@code <ijLog>} protocol.
 */
class IntelliJTestConsoleSpec extends AbstractFunctionalSpec {

    private static final String FRAGMENT = "testlogger { theme = 'mocha'; slowThreshold = 5000 }"

    def "output is wrapped in IntelliJ's protocol when it runs the test task"() {
        when:
            def result = run('single-spock-test', FRAGMENT, 'clean test -Didea.active=true')
        then:
            result.task(':test').outcome == SUCCESS
        and:
            def decoded = decodedIjLogOutput(result.output)
            decoded.contains('this is a single test')
            decoded.contains('\u001B[')
        and: 'none of the plugin output reaches the console unwrapped'
            !result.output.contains('\u001B[')
    }

    def "wrapped output survives the configuration cache"() {
        when:
            def result = runWithConfigurationCache('single-spock-test', FRAGMENT, 'clean test -Didea.active=true')
        then:
            result.task(':test').outcome == SUCCESS
        and:
            decodedIjLogOutput(result.output).contains('this is a single test')
    }

    def "output is not wrapped when not running in IntelliJ"() {
        when:
            def result = run('single-spock-test', FRAGMENT, 'clean test')
        then:
            !result.output.contains('<ijLog>')
    }

    def "output is not wrapped when IntelliJ did not run the test task directly"() {
        when:
            def result = run('single-spock-test', FRAGMENT, 'clean check -Didea.active=true')
        then:
            result.task(':test').outcome == SUCCESS
            !result.output.contains('<ijLog>')
    }

    def "output is not wrapped when support is switched off (#description)"() {
        when:
            def result = run('single-spock-test', fragment, "clean test -Didea.active=true ${args}".trim())
        then:
            result.task(':test').outcome == SUCCESS
            !result.output.contains('<ijLog>')
        where:
            description       | fragment                                                         | args
            'extension'       | "testlogger { theme = 'mocha'; supportIntelliJConsole = false }" | ''
            'system property' | FRAGMENT                                                         | '-Dtestlogger.supportIntelliJConsole=false'
    }

    private static String decodedIjLogOutput(String output) {
        output.readLines()
            .findAll { it.startsWith('<ijLog>') }
            .collect { line ->
                def encoded = (line =~ /destination='StdOut'>([^<]*)</)[0][1] as String
                new String(Base64.decoder.decode(encoded), StandardCharsets.UTF_8)
            }
            .join('')
    }
}
