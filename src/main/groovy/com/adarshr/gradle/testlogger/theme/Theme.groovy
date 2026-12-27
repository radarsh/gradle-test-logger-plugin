package com.adarshr.gradle.testlogger.theme

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TaskTestSummary
import com.adarshr.gradle.testlogger.TestDescriptorWrapper
import com.adarshr.gradle.testlogger.TestResultWrapper

interface Theme {

    ThemeType getType()

    String suiteText(TestDescriptorWrapper descriptor, TestResultWrapper result)

    String testText(TestDescriptorWrapper descriptor, TestResultWrapper result)

    String exceptionText(TestDescriptorWrapper descriptor, TestResultWrapper result)

    String summaryText(TestDescriptorWrapper descriptor, TestResultWrapper result)

    String suiteStandardStreamText(TestDescriptorWrapper descriptor, String lines, TestResultWrapper result)

    String testStandardStreamText(TestDescriptorWrapper descriptor, String lines, TestResultWrapper result)

    String statistics(List<TestDescriptorWrapper> failures, List<DescribableResult> slowest, List<DescribableResult> slowestSuites)

    String aggregateSummaryText(List<TaskTestSummary> summaries)
}
