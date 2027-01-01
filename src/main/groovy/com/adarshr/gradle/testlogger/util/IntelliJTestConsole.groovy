package com.adarshr.gradle.testlogger.util

import groovy.transform.CompileStatic
import org.gradle.api.Project
import org.gradle.api.tasks.testing.AbstractTestTask

import java.nio.charset.StandardCharsets

/**
 * Support for IntelliJ IDEA's Gradle test runner console.
 *
 * When IntelliJ runs a {@code Test} task it shows the output in its own test console, which prints ordinary Gradle
 * output verbatim, so ANSI escape sequences appear as raw text. The only text it decodes as ANSI is test output that
 * arrives wrapped in its {@code <ijLog>} XML protocol (the same protocol IntelliJ uses for per-test output). Wrapping
 * our output in that protocol makes IntelliJ render the colours.
 *
 * The wrapped text must only be emitted when IntelliJ really has the test console attached. Otherwise (for instance
 * when a non-test task is run from IntelliJ, or in a terminal) the XML would be printed literally.
 */
@CompileStatic
class IntelliJTestConsole {

    /**
     * System property IntelliJ passes to every Gradle build it starts.
     */
    private static final String IDEA_ACTIVE_PROPERTY = 'idea.active'

    /**
     * The only option of a {@code Test} task that takes its value as a separate argument.
     */
    private static final String TESTS_OPTION = '--tests'

    /**
     * Whether the output of {@code test} should be wrapped for IntelliJ's test console.
     *
     * @param supported the {@code supportIntelliJConsole} setting
     */
    static boolean isActive(Project project, AbstractTestTask test, boolean supported) {
        isActive(
            project.providers.systemProperty(IDEA_ACTIVE_PROPERTY).orNull,
            supported,
            project.gradle.startParameter.taskNames,
            test.path,
            test.name
        )
    }

    /**
     * Whether the output of a test task should be wrapped for IntelliJ's test console.
     *
     * IntelliJ attaches its test console when a test task is explicitly requested on the command line, so that is the
     * condition used here. A test task that only runs as a dependency of something else (e.g. {@code check}) is shown by
     * IntelliJ in its regular console, which already renders the colours.
     *
     * @param ideaActive value of the {@code idea.active} system property
     * @param supported the {@code supportIntelliJConsole} setting
     * @param requestedTasks task names given on the command line, possibly mixed with options
     * @param taskPath absolute path of the test task, e.g. {@code :core:test}
     * @param taskName name of the test task, e.g. {@code test}
     */
    static boolean isActive(String ideaActive, boolean supported, Collection<String> requestedTasks, String taskPath, String taskName) {
        if (ideaActive != 'true' || !supported) {
            return false
        }

        boolean afterTestsOption = false

        for (String requested : requestedTasks) {
            if (afterTestsOption) {
                // The value of a test filter, not a task
                afterTestsOption = false
            } else if (requested == TESTS_OPTION) {
                afterTestsOption = true
            } else if (requested && !requested.startsWith('-') && isRequested(requested, taskPath, taskName)) {
                return true
            }
        }

        false
    }

    /**
     * Wraps {@code text} in the {@code <ijLog>} protocol as standard output, ending with a line separator.
     */
    static String wrap(String text) {
        String encoded = Base64.encoder.encodeToString("${text}\n".getBytes(StandardCharsets.UTF_8 as String))

        "<ijLog><event type='onOutput'><test id=''><event destination='StdOut'>${encoded}</event></test></event></ijLog>"
    }

    private static boolean isRequested(String requested, String taskPath, String taskName) {
        if (requested.contains(':')) {
            return (requested.startsWith(':') ? requested : ":${requested}".toString()) == taskPath
        }

        requested == taskName
    }
}
