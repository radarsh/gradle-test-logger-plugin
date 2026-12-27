package com.adarshr.gradle.testlogger

import com.adarshr.gradle.testlogger.util.TimeUtils
import groovy.transform.CompileStatic
import groovy.transform.EqualsAndHashCode
import groovy.transform.ToString
import org.gradle.api.tasks.testing.TestResult
import org.gradle.api.tasks.testing.TestResult.ResultType

@CompileStatic
@EqualsAndHashCode
@ToString(includeNames = true)
final class TaskTestSummary implements Serializable {

    final String taskPath
    final ResultType resultType
    final long testCount
    final long failedTestCount
    final long skippedTestCount
    final long startTime
    final long endTime
    final List<FailedTest> failedTests

    TaskTestSummary(String taskPath, ResultType resultType, long testCount, long failedTestCount,
                    long skippedTestCount, long startTime, long endTime,
                    List<FailedTest> failedTests = Collections.emptyList()) {
        this.taskPath = taskPath
        this.resultType = resultType
        this.testCount = testCount
        this.failedTestCount = failedTestCount
        this.skippedTestCount = skippedTestCount
        this.startTime = startTime
        this.endTime = endTime
        this.failedTests = Collections.unmodifiableList(new ArrayList<FailedTest>(failedTests))
    }

    static TaskTestSummary of(String taskPath, TestResult result,
                              List<FailedTest> failedTests = Collections.emptyList()) {
        new TaskTestSummary(taskPath, result.resultType, result.testCount, result.failedTestCount,
            result.skippedTestCount, result.startTime, result.endTime, failedTests)
    }

    String getDuration() {
        TimeUtils.humanDuration(endTime - startTime)
    }

    @CompileStatic
    @EqualsAndHashCode
    @ToString(includeNames = true)
    static final class FailedTest implements Serializable {

        final String trail
        final String displayName

        FailedTest(String trail, String displayName) {
            this.trail = trail
            this.displayName = displayName
        }

        static FailedTest of(TestDescriptorWrapper descriptor) {
            new FailedTest(descriptor.trail, descriptor.displayName)
        }
    }
}
