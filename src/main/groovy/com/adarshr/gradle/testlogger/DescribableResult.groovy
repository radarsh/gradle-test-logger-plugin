package com.adarshr.gradle.testlogger

class DescribableResult {
    
    final TestDescriptorWrapper descriptor
    final TestResultWrapper result
    
    DescribableResult(TestDescriptorWrapper descriptor, TestResultWrapper result) {
        this.descriptor = descriptor
        this.result = result
    }
}
