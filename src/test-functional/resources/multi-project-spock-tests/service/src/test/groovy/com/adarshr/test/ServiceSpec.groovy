package com.adarshr.test

import spock.lang.Specification

class ServiceSpec extends Specification {

    def "passing service test"() {
        expect:
            true
    }

    def "service test that fails on demand"() {
        expect:
            System.getProperty('fail') != 'true'
    }
}
