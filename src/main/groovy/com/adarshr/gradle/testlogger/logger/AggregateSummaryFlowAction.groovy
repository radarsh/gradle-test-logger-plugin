package com.adarshr.gradle.testlogger.logger

import groovy.transform.CompileStatic
import org.gradle.api.flow.BuildWorkResult
import org.gradle.api.flow.FlowAction
import org.gradle.api.flow.FlowParameters
import org.gradle.api.provider.Property
import org.gradle.api.services.ServiceReference
import org.gradle.api.tasks.Input

@CompileStatic
abstract class AggregateSummaryFlowAction implements FlowAction<Params> {

    interface Params extends FlowParameters {
        @ServiceReference
        Property<TestLoggerSummaryService> getSummaryService()

        @Input
        Property<BuildWorkResult> getBuildWorkResult()
    }

    @Override
    void execute(Params parameters) {
        parameters.summaryService.get().printSummary()
    }
}
