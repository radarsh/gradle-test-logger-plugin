package com.adarshr.gradle.testlogger.util

import groovy.transform.CompileStatic
import org.gradle.api.logging.Logger
import org.gradle.api.logging.Logging
import org.gradle.api.provider.ProviderFactory

import java.nio.charset.Charset

/**
 * Decides whether the {@code mocha} themes can print Unicode symbols such as {@code ✔} and {@code ✘}.
 *
 * The plugin runs in the Gradle daemon, whose standard output is not the user's terminal, so the terminal cannot be
 * queried directly. Instead, the environment variables that Gradle forwards from the client are used to recognise
 * terminals known to render Unicode.
 */
@CompileStatic
class UnicodeSymbols {

    private static final Logger LOGGER = Logging.getLogger(UnicodeSymbols)
    private static final List<String> SYMBOLS = ['✔', '✘']
    private static final String IDEA_ACTIVE_PROPERTY = 'idea.active'
    private static final List<String> ENVIRONMENT_VARIABLES = ['WT_SESSION', 'TERM_PROGRAM', 'ConEmuANSI', 'TERM']

    /**
     * Whether Unicode symbols should be printed, given the environment of the current build.
     */
    static boolean isSupported(ProviderFactory providers) {
        def osName = providers.systemProperty('os.name').getOrElse('')
        def ideaActive = providers.systemProperty(IDEA_ACTIVE_PROPERTY).orNull
        def environment = ENVIRONMENT_VARIABLES.collectEntries { [(it): providers.environmentVariable(it).orNull] } as Map<String, String>
        def charset = Charset.defaultCharset()
        def supported = isSupported(osName, ideaActive, environment, charset)

        LOGGER.info("Test logger Unicode symbols ${supported ? 'enabled' : 'disabled'} " +
            "(os.name=${osName}, idea.active=${ideaActive}, charset=${charset}, environment=${environment})")

        supported
    }

    /**
     * @param osName value of the {@code os.name} system property
     * @param ideaActive value of the {@code idea.active} system property
     * @param environment values of the environment variables used for detection
     * @param charset default charset of the JVM running the build
     */
    static boolean isSupported(String osName, String ideaActive, Map<String, String> environment, Charset charset) {
        if (!osName.startsWith('Windows') || ideaActive == 'true') {
            return true
        }

        // On JDK 17 the default charset follows the Windows code page unless file.encoding is set
        SYMBOLS.every { charset.newEncoder().canEncode(it) } && isUnicodeTerminal(environment)
    }

    private static boolean isUnicodeTerminal(Map<String, String> environment) {
        def term = environment['TERM']

        environment['WT_SESSION'] ||
            environment['TERM_PROGRAM'] ||
            environment['ConEmuANSI'] == 'ON' ||
            (term && term != 'dumb')
    }
}
