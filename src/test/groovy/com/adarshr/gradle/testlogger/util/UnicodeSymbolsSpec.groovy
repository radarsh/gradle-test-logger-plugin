package com.adarshr.gradle.testlogger.util

import spock.lang.Specification

import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class UnicodeSymbolsSpec extends Specification {
    
    private static final Charset UTF_8 = StandardCharsets.UTF_8
    private static final Charset CP1252 = Charset.forName('windows-1252')
    
    def "is always supported outside Windows (#osName)"() {
        expect:
            UnicodeSymbols.isSupported(osName, null, [:], CP1252)
        where:
            osName << ['Linux', 'Mac OS X', 'FreeBSD']
    }
    
    def "is always supported in IntelliJ on Windows, whatever the terminal and charset"() {
        expect:
            UnicodeSymbols.isSupported('Windows 11', 'true', [TERM: 'dumb'], CP1252)
    }
    
    def "is not special cased when idea.active is #ideaActive"() {
        expect:
            !UnicodeSymbols.isSupported('Windows 11', ideaActive, [:], UTF_8)
        where:
            ideaActive << [null, '', 'false', 'TRUE']
    }
    
    def "is supported on Windows with a UTF-8 charset and #scenario"() {
        expect:
            UnicodeSymbols.isSupported('Windows 11', null, environment, UTF_8)
        where:
            environment                                          | scenario
            [WT_SESSION: '1b9d3c6e-0000-0000-0000-000000000000'] | 'Windows Terminal'
            [TERM_PROGRAM: 'vscode']                             | 'the VS Code terminal'
            [ConEmuANSI: 'ON']                                   | 'ConEmu'
            [TERM: 'xterm-256color']                             | 'mintty or Git Bash'
    }
    
    def "is not supported on Windows with a UTF-8 charset and #scenario"() {
        expect:
            !UnicodeSymbols.isSupported('Windows 11', null, environment, UTF_8)
        where:
            environment                            | scenario
            [:]                                    | 'no terminal information'
            [WT_SESSION: null, TERM_PROGRAM: null] | 'unset variables'
            [WT_SESSION: '', TERM: '']             | 'empty variables'
            [TERM: 'dumb']                         | 'a dumb terminal'
            [ConEmuANSI: 'OFF']                    | 'ConEmu ANSI switched off'
    }
    
    def "is not supported on Windows when the charset cannot encode the symbols, even in a capable terminal"() {
        expect:
            !UnicodeSymbols.isSupported('Windows 10', null, [WT_SESSION: '1', TERM: 'xterm-256color'], charset)
        where:
            charset << [CP1252, StandardCharsets.ISO_8859_1, StandardCharsets.US_ASCII]
    }
}
