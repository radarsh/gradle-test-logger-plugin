package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.ResolvedTestLoggerSettings
import com.adarshr.gradle.testlogger.TestLoggerSettings
import groovy.transform.CompileStatic
import org.gradle.api.logging.configuration.ConsoleOutput
import org.gradle.api.tasks.testing.AbstractTestTask
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.testng.TestNGOptions

import static com.adarshr.gradle.testlogger.theme.ThemeType.PLAIN
import static com.adarshr.gradle.testlogger.theme.ThemeType.fromName
import static org.gradle.api.logging.configuration.ConsoleOutput.Plain

@CompileStatic
class ThemeFactory {

    /**
     * Instantiates the theme for resolved settings. Runs at execution time, so it must not touch Gradle model objects.
     */
    static Theme getTheme(TestLoggerSettings settings) {
        settings.theme.themeClass.newInstance(settings)
    }

    static Theme getTheme(ThemeType themeType, boolean plainConsole, boolean unicodeSymbols = true) {
        ThemeType resolved = plainConsole ? PLAIN : themeType

        getTheme(new ResolvedTestLoggerSettings(theme: resolved, unicodeSymbols: unicodeSymbols))
    }

    /**
     * Resolves the theme type to use for a test task, taking plain console output and parallel execution into account.
     * Runs at configuration time (or lazily from a provider) and returns a plain enum value that can be cached.
     */
    static ThemeType resolveThemeType(ConsoleOutput consoleOutput, AbstractTestTask test, TestLoggerSettings testLoggerSettings) {
        ThemeType themeType = testLoggerSettings.theme

        if (consoleOutput == Plain) {
            themeType = PLAIN
        }

        if (isParallelMode(test) && !themeType.parallel) {
            themeType = fromName(themeType.parallelFallback)
        }

        if (themeType != testLoggerSettings.theme) {
            test.logger.info("Test logger theme for task ${test.name} overridden " +
                "from ${testLoggerSettings.theme.name} to ${themeType.name}")
        }

        themeType
    }

    /**
     * Only JVM {@code Test} tasks can run in parallel. Other test tasks, such as the ones Kotlin Multiplatform
     * registers for JS and Native targets, are never considered parallel.
     */
    private static boolean isParallelMode(AbstractTestTask task) {
        if (!(task instanceof Test)) {
            return false
        }

        Test test = (Test) task
        boolean testNgParallelMode = test.options instanceof TestNGOptions && (test.options as TestNGOptions).parallel

        test.maxParallelForks > 1 || testNgParallelMode
    }
}
