package com.adarshr.test

import spock.lang.Ignore
import spock.lang.Specification

class CoreSpec extends Specification {

    def "first core test"() {
        expect:
            true
    }

    def "second core test"() {
        expect:
            true
    }

    @Ignore
    def "skipped core test"() {
        expect:
            true
    }
}
