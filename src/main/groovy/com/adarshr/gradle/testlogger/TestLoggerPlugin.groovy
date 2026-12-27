package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.logger.AggregateSummaryFlowAction
import com.adarshr.gradle.testlogger.logger.TestLoggerSummaryService
import com.adarshr.gradle.testlogger.logger.TestLoggerWrapper
import groovy.transform.CompileStatic
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.flow.FlowActionSpec
import org.gradle.api.flow.FlowProviders
import org.gradle.api.flow.FlowScope
import org.gradle.api.provider.Provider
import org.gradle.api.services.BuildServiceSpec
import org.gradle.api.tasks.testing.Test
import org.gradle.util.GradleVersion

import javax.inject.Inject

import static org.gradle.api.logging.configuration.ConsoleOutput.Plain

@CompileStatic
abstract class TestLoggerPlugin implements Plugin<Project> {

    private static final String EXTENSION_NAME = 'testlogger'
    private static final String MIN_GRADLE = "9.0"

    @Inject
    abstract FlowScope getFlowScope()

    @Inject
    abstract FlowProviders getFlowProviders()

    @Override
    void apply(Project project) {
        if (GradleVersion.current().baseVersion < GradleVersion.version(MIN_GRADLE)) {
            throw new GradleException("Gradle Test Logger Plugin requires Gradle version ${MIN_GRADLE} or above.")
        }

        def projectExtension = project.extensions.create(EXTENSION_NAME, TestLoggerExtension, project)
        def summaryService = registerSummaryService(project, projectExtension)

        project.tasks.withType(Test).configureEach { Test test ->
            def testExtension = test.extensions.create(EXTENSION_NAME, TestLoggerExtension, project, test)

            testExtension.originalTestLoggingEvents = test.testLogging.events
            test.testLogging.lifecycle.events = []

            def testLogger = new TestLoggerWrapper(project.gradle.startParameter, test, testExtension, summaryService)

            test.usesService(summaryService)
            test.addTestListener(testLogger)
            test.addTestOutputListener(testLogger)
        }
    }

    private Provider<TestLoggerSummaryService> registerSummaryService(Project project, TestLoggerExtension extension) {
        def plainConsole = project.gradle.startParameter.consoleOutput == Plain

        def summaryService = project.gradle.sharedServices.registerIfAbsent(
            TestLoggerSummaryService.NAME, TestLoggerSummaryService) { BuildServiceSpec<TestLoggerSummaryService.Params> spec ->
            spec.parameters.theme.set(extension.projectThemeProvider())
            spec.parameters.logLevel.set(extension.projectLogLevelProvider())
            spec.parameters.enabled.set(extension.projectShowAggregateSummaryProvider())
            spec.parameters.plainConsole.set(plainConsole)
        }

        flowScope.always(AggregateSummaryFlowAction) { FlowActionSpec<AggregateSummaryFlowAction.Params> spec ->
            spec.parameters.summaryService.set(summaryService)
            spec.parameters.buildWorkResult.set(flowProviders.buildWorkResult)
        }

        summaryService
    }
}
