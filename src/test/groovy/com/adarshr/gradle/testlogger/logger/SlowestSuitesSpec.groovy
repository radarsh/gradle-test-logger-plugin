package com.adarshr.gradle.testlogger.logger

import com.adarshr.gradle.testlogger.DescribableResult
import com.adarshr.gradle.testlogger.TestLoggerSettings
import com.adarshr.gradle.testlogger.theme.Theme
import groovy.transform.AutoImplement
import org.gradle.api.logging.LogLevel
import org.gradle.api.logging.Logger
import org.gradle.api.tasks.testing.TestDescriptor
import org.gradle.api.tasks.testing.TestResult
import spock.lang.Specification
import spock.lang.Unroll

import static org.gradle.api.tasks.testing.TestResult.ResultType.SUCCESS

class SlowestSuitesSpec extends Specification {

    def theme = Mock(Theme)
    def settings = Mock(TestLoggerSettings) {
        getLogLevel() >> LogLevel.LIFECYCLE
        getSlowThreshold() >> 2000L
        getShowPassed() >> true
        getShowSkipped() >> true
        getShowFailed() >> true
    }

    def root = new FakeDescriptor(id: 'root', name: 'Gradle Test Run :test', displayName: 'Gradle Test Run :test', composite: true)
    def executor = new FakeDescriptor(id: 'exec', name: 'Gradle Test Executor 1', displayName: 'Gradle Test Executor 1', composite: true, parent: root)
    def slowClass = classSuite('slow', 'com.acme.SlowSpec', executor)
    def fastClass = classSuite('fast', 'com.acme.FastSpec', executor)
    def nestedClass = classSuite('nested', 'com.acme.SlowSpec$Inner', slowClass)
    def paramContainer = new FakeDescriptor(id: 'param', name: 'test(int)', displayName: 'test(int)', className: 'com.acme.SlowSpec', composite: true, parent: slowClass)

    @Unroll
    def "#loggerType.simpleName collects only real test classes exceeding slowThreshold"() {
        given:
            List<String> classNames = null
            List<Long> durations = null
            def logger = loggerType.newInstance(Mock(Logger), settings, theme) as TestLoggerAdapter
        when:
            logger.beforeSuite(root)
            logger.beforeSuite(executor)
            logger.beforeSuite(slowClass)
            logger.beforeSuite(nestedClass)
            logger.afterSuite(nestedClass, result(3000))
            logger.beforeSuite(paramContainer)
            logger.afterSuite(paramContainer, result(4000))
            logger.afterSuite(slowClass, result(5000))
            logger.beforeSuite(fastClass)
            logger.afterSuite(fastClass, result(100))
            logger.afterSuite(executor, result(6000))
            logger.afterSuite(root, result(6000))
        then:
            1 * theme.statistics(_, _, _) >> { failures, slowest, List<DescribableResult> slowestSuites ->
                classNames = slowestSuites*.descriptor*.className
                durations = slowestSuites*.result*.durationMillis
                ''
            }
        and:
            classNames == ['com.acme.SlowSpec$Inner', 'com.acme.SlowSpec']
            durations == [3000L, 5000L]
        where:
            loggerType << [SequentialTestLogger, ParallelTestLogger]
    }

    @Unroll
    def "#loggerType.simpleName ignores class suites without tests"() {
        given:
            List<DescribableResult> captured = null
            def logger = loggerType.newInstance(Mock(Logger), settings, theme) as TestLoggerAdapter
        when:
            logger.beforeSuite(root)
            logger.beforeSuite(executor)
            logger.beforeSuite(slowClass)
            logger.afterSuite(slowClass, result(5000, 0))
            logger.afterSuite(executor, result(5000))
            logger.afterSuite(root, result(5000))
        then:
            1 * theme.statistics(_, _, _) >> { failures, slowest, slowestSuites ->
                captured = new ArrayList<>(slowestSuites as List<DescribableResult>)
                ''
            }
        and:
            captured.empty
        where:
            loggerType << [SequentialTestLogger, ParallelTestLogger]
    }

    private static FakeDescriptor classSuite(String id, String className, TestDescriptor parent) {
        new FakeDescriptor(id: id, name: className, displayName: className, className: className, composite: true, parent: parent)
    }

    private TestResult result(long millis, long testCount = 1) {
        Mock(TestResult) {
            getStartTime() >> 0L
            getEndTime() >> millis
            getTestCount() >> testCount
            getSuccessfulTestCount() >> testCount
            getResultType() >> SUCCESS
        }
    }

    @AutoImplement
    static class FakeDescriptor implements TestDescriptor {
        String id
        String name
        String displayName
        String className
        boolean composite
        TestDescriptor parent
    }
}
