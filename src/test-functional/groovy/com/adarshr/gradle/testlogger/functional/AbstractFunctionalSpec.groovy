package com.adarshr.gradle.testlogger.functional

import com.adarshr.gradle.testlogger.renderer.AnsiTextRenderer
import com.adarshr.gradle.testlogger.util.UnicodeSymbols
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.UnexpectedBuildFailure
import org.gradle.util.GradleVersion
import spock.lang.Specification
import spock.lang.TempDir
import java.nio.charset.Charset
import java.nio.file.Files
import java.nio.file.Path

import static java.lang.System.lineSeparator
import static org.apache.commons.io.FileUtils.copyDirectoryToDirectory

@SuppressWarnings('GrMethodMayBeStatic')
abstract class AbstractFunctionalSpec extends Specification {

    private static final String TEST_ROOT = 'src/test-functional/resources'

    @TempDir
    Path temporaryFolder

    private static final def START_MARKER = '__START__'
    private static final def END_MARKER = '__END__'
    private static final def SUMMARY_MARKER = '__SUMMARY__'
    private static final def SUITE_MARKER = '__SUITE='
    private static final def TEST_MARKER = '__TEST='
    private static final def SUITE_MARKER_REGEX = $/${SUITE_MARKER}(.*)__/$
    private static final def TEST_MARKER_REGEX = $/${TEST_MARKER}(.*)__/$

    private static final List<Map<String, String>> FILTER_PATTERNS = [
        [pattern: $/(?ms)${lineSeparator()}Unexpected exception thrown.*?${lineSeparator() * 2}/$, replacement: ''],
        [pattern: $/(?ms)> Task .*?${lineSeparator()}/$, replacement: ''],
        [pattern: $/(?m)${lineSeparator()}.*EngineDiscoveryOrchestrator.*${lineSeparator()}/$, replacement: ''],
        [pattern: $/(?m).*tests were Method or class mismatch.*${lineSeparator() * 2}/$, replacement: ''],
        [pattern: $/app///$, replacement: ''],
        [pattern: $/(?m).*EngineDiscoveryOrchestrator.*/$, replacement: ''],
        [pattern: $/(?m).*tests were Method or class mismatch.*/$, replacement: ''],
    ]

    private AnsiTextRenderer ansi = new AnsiTextRenderer()

    protected TestLoggerOutput getLoggerOutput(String text) {
        text = filterLines(text)

        def allLines = text.readLines()
        def lines = allLines
            .subList(allLines.indexOf(START_MARKER) + 1, allLines.indexOf(SUMMARY_MARKER))
            .findAll { !it.startsWith(TEST_MARKER) }
        def summary = allLines.subList(allLines.indexOf(SUMMARY_MARKER) + 1, allLines.indexOf(END_MARKER))
        def map = new LinkedHashMap<String, List<String>>()

        lines.each { line ->
            if (line.startsWith(SUITE_MARKER)) {
                map << [(line.replaceFirst(SUITE_MARKER_REGEX, '$1')): []]
            } else {
                map.values().last() << line
            }
        }

        new TestLoggerOutput(lines: map.sort().values().flatten(), summary: summary)
    }

    protected TestLoggerOutput getParallelLoggerOutput(String text) {
        text = filterLines(text)

        def allLines = text.readLines()
        def lines = allLines
            .subList(allLines.indexOf(START_MARKER) + 1, allLines.indexOf(SUMMARY_MARKER))
            .findAll { !it.startsWith(SUITE_MARKER) }
        def summary = allLines.subList(allLines.indexOf(SUMMARY_MARKER) + 1, allLines.indexOf(END_MARKER))
        def map = new LinkedHashMap<String, List<String>>()

        lines.each { line ->
            if (line.startsWith(TEST_MARKER)) {
                map << [(line.replaceFirst(TEST_MARKER_REGEX, '$1')): []]
            } else {
                map.values().last() << line
            }
        }

        new TestLoggerOutput(lines: map.sort().values().flatten(), summary: summary)
    }

    protected TestLoggerOutput getNestedLoggerOutput(String text) {
        text = filterLines(text)

        def allLines = text.readLines()
        def lines = allLines
            .subList(allLines.indexOf(START_MARKER) + 1, allLines.indexOf(SUMMARY_MARKER))
            .findAll { !it.startsWith(SUITE_MARKER) && !it.startsWith(TEST_MARKER) }
        def summary = allLines.subList(allLines.indexOf(SUMMARY_MARKER) + 1, allLines.indexOf(END_MARKER))

        new TestLoggerOutput(lines: lines, summary: summary)
    }

    private String filterLines(String text) {
        FILTER_PATTERNS.each { it ->
            text = text.replaceAll(it.pattern, it.replacement)
        }

        text
    }

    protected String render(String ansiText) {
        ansi.render(ansiText)
    }

    protected BuildResult run(String project, String args) {
        run(project, '', args)
    }

    protected BuildResult run(String project, String buildFragment, String args) {
        prepareProject(project, buildFragment)

        runProject(temporaryFolder.resolve(project).toFile(), args)
    }

    /**
     * Runs the build twice with the configuration cache enabled: the first run stores the cache entry and the second
     * run must reuse it. Debug mode is off, as TestKit debug mode is not compatible with the configuration cache
     * when a Java agent (such as JaCoCo) is in use.
     *
     * @return the result of the second, cache-reusing, run
     */
    protected BuildResult runWithConfigurationCache(String project, String buildFragment, String args) {
        prepareProject(project, buildFragment)

        def projectDir = temporaryFolder.resolve(project).toFile()
        def cacheArgs = "${args} --configuration-cache"

        def stored = runProject(projectDir, cacheArgs, false)
        assert stored.output.contains('Configuration cache entry stored.')

        def reused = runProject(projectDir, cacheArgs, false)
        assert reused.output.contains('Reusing configuration cache.')

        reused
    }

    protected BuildResult rerun(String project, String args, boolean debug = true) {
        runProject(temporaryFolder.resolve(project).toFile(), args, debug)
    }

    private void prepareProject(String project, String buildFragment) {
        copyDirectoryToDirectory(new File("${TEST_ROOT}/${project}"), temporaryFolder.toFile())

        def buildFile = temporaryFolder.resolve("${project}/build.gradle").toFile()
        def testMarkerFile = Files.createFile(temporaryFolder.resolve("${project}/test-marker.gradle")).toFile()

        testMarkerFile << new File(TEST_ROOT, 'test-marker.gradle').text
        buildFile << buildFragment
    }

    private BuildResult runProject(File projectDir, String args, boolean debug = true) {
        try {
            GradleRunner.create()
                .withGradleVersion(GradleVersion.current().version)
                .withProjectDir(projectDir)
                .withPluginClasspath()
                .withDebug(debug)
                .withArguments(args.split(' '))
                .forwardOutput()
                .build()
        } catch (UnexpectedBuildFailure e) {
            e.buildResult
        }
    }

    /**
     * The symbol the mocha themes print for passed tests. The builds under test inherit the environment of this JVM, so
     * the same detection as the plugin's decides between {@code ✔} and the {@code √} fallback (for instance on a
     * Windows CI runner without a terminal).
     */
    protected static String getPassedSymbol() {
        unicodeSymbols ? '✔' : '√'
    }

    private static boolean getUnicodeSymbols() {
        def environment = System.getenv()

        UnicodeSymbols.isSupported(
            System.getProperty('os.name'),
            System.getProperty('idea.active'),
            ['WT_SESSION', 'TERM_PROGRAM', 'ConEmuANSI', 'TERM'].collectEntries { [(it): environment[it]] } as Map<String, String>,
            Charset.defaultCharset()
        )
    }
}
