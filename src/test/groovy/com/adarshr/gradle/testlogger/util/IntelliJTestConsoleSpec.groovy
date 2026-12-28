package com.adarshr.gradle.testlogger.util

import spock.lang.Specification

class IntelliJTestConsoleSpec extends Specification {
    
    def "is active when IntelliJ explicitly requested the test task (#requested for #taskPath)"() {
        expect:
            IntelliJTestConsole.isActive('true', true, requested, taskPath, taskName) == active
        where:
            requested                               | taskPath     | taskName | active
            [':test']                               | ':test'      | 'test'   | true
            ['test']                                | ':test'      | 'test'   | true
            ['test']                                | ':core:test' | 'test'   | true
            [':core:test']                          | ':core:test' | 'test'   | true
            ['core:test']                           | ':core:test' | 'test'   | true
            ['test', '--tests', 'com.acme.FooSpec'] | ':core:test' | 'test'   | true
            ['clean', 'test']                       | ':test'      | 'test'   | true
            ['functionalTest', 'test']              | ':test'      | 'test'   | true
            [':test']                               | ':core:test' | 'test'   | false
            [':core:test']                          | ':test'      | 'test'   | false
            ['check']                               | ':test'      | 'test'   | false
            ['build']                               | ':test'      | 'test'   | false
            ['functionalTest']                      | ':test'      | 'test'   | false
            ['--tests', 'test']                     | ':test'      | 'test'   | false
            ['']                                    | ':test'      | 'test'   | false
            []                                      | ':test'      | 'test'   | false
    }
    
    def "is never active outside IntelliJ (idea.active=#ideaActive)"() {
        expect:
            !IntelliJTestConsole.isActive(ideaActive, true, ['test'], ':test', 'test')
        where:
            ideaActive << [null, '', 'false', 'TRUE']
    }
    
    def "is never active when not supported"() {
        expect:
            !IntelliJTestConsole.isActive('true', false, ['test'], ':test', 'test')
    }
    
    def "wraps text as standard output in IntelliJ's test event protocol"() {
        given:
            def text = '\u001B[31mred\u001B[0m ✔'
        when:
            def wrapped = IntelliJTestConsole.wrap(text)
        then:
            def matcher = wrapped =~ /^<ijLog><event type='onOutput'><test id=''><event destination='StdOut'>([A-Za-z0-9+\/=]+)<\/event><\/test><\/event><\/ijLog>$/
            matcher.matches()
        and: 'the text is Base64 encoded UTF-8 with a trailing line separator'
            new String(Base64.decoder.decode(matcher.group(1)), 'UTF-8') == text + '\n'
    }
    
    def "wrapped text is always on a single line"() {
        expect:
            !IntelliJTestConsole.wrap("first\nsecond\r\nthird").contains('\n')
    }
}
