package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.renderer.TextRenderer
import com.adarshr.gradle.testlogger.util.IntelliJTestConsole
import org.gradle.api.logging.Logger
import spock.lang.Specification

import static org.gradle.api.logging.LogLevel.DEBUG
import static org.gradle.api.logging.LogLevel.LIFECYCLE

class ConsoleLoggerSpec extends Specification {

    def loggerMock = Mock(Logger)
    def textRendererMock = Mock(TextRenderer)
    ConsoleLogger consoleLogger

    def setup() {
        consoleLogger = new ConsoleLogger(loggerMock, LIFECYCLE, textRendererMock)
    }

    def "log"() {
        given:
            def text = '[red]text \\[escaped\\]to be logged[/]'
            textRendererMock.render(text) >> 'text \\[escaped\\] to be logged'
        when:
            consoleLogger.log(text)
        then:
            1 * loggerMock.log(LIFECYCLE, 'text [escaped] to be logged')
    }

    def "does not log empty strings"() {
        when:
            consoleLogger.log('')
        then:
            0 * loggerMock._
            0 * textRendererMock._
    }

    def "log new line"() {
        when:
            consoleLogger.logNewLine()
        then:
            1 * loggerMock.log(LIFECYCLE, '')
    }

    def "wraps text for IntelliJ's test console when asked to"() {
        given:
            consoleLogger = new ConsoleLogger(loggerMock, LIFECYCLE, textRendererMock, true)
            textRendererMock.render('[red]text[/]') >> '\u001B[31mtext\u001B[m'
        when:
            consoleLogger.log('[red]text[/]')
        then:
            1 * loggerMock.log(LIFECYCLE, IntelliJTestConsole.wrap('\u001B[31mtext\u001B[m'))
    }

    def "wraps new lines for IntelliJ's test console too so they stay in order"() {
        given:
            consoleLogger = new ConsoleLogger(loggerMock, LIFECYCLE, textRendererMock, true)
        when:
            consoleLogger.logNewLine()
        then:
            1 * loggerMock.log(LIFECYCLE, IntelliJTestConsole.wrap(''))
    }

    def "does not wrap empty strings for IntelliJ's test console either"() {
        given:
            consoleLogger = new ConsoleLogger(loggerMock, LIFECYCLE, textRendererMock, true)
        when:
            consoleLogger.log('')
        then:
            0 * loggerMock._
    }

    def "configurable log level"() {
        given:
            consoleLogger = new ConsoleLogger(loggerMock, DEBUG, textRendererMock)
            textRendererMock.render('text to be logged') >> 'rendered ansi text'
        when:
            consoleLogger.log('text to be logged')
        then:
            1 * loggerMock.log(DEBUG, 'rendered ansi text')
    }
}
