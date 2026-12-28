package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.renderer.AnsiTextRenderer
import com.adarshr.gradle.testlogger.renderer.TextRenderer
import com.adarshr.gradle.testlogger.util.IntelliJTestConsole
import groovy.transform.CompileStatic
import org.gradle.api.logging.LogLevel
import org.gradle.api.logging.Logger

import static com.adarshr.gradle.testlogger.util.RendererUtils.unescape

@CompileStatic
class ConsoleLogger {

    private final Logger logger
    private final LogLevel level
    private final TextRenderer renderer
    private final boolean intellijTestConsole

    /**
     * @param intellijTestConsole wrap everything in IntelliJ's test console protocol so that it renders ANSI colours
     * (see {@link IntelliJTestConsole})
     */
    ConsoleLogger(Logger logger, LogLevel level, TextRenderer renderer = new AnsiTextRenderer(), boolean intellijTestConsole = false) {
        this.logger = logger
        this.level = level
        this.renderer = renderer
        this.intellijTestConsole = intellijTestConsole
    }

    void log(String text) {
        if (text) {
            write(unescape(renderer.render(text)))
        }
    }

    void logNewLine() {
        write('')
    }

    private void write(String text) {
        // Blank lines go through the same channel, otherwise IntelliJ would not keep them in order with the rest
        logger.log(level, intellijTestConsole ? IntelliJTestConsole.wrap(text) : text)
    }
}
