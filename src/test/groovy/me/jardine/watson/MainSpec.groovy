package me.jardine.watson

import spock.lang.Specification

import java.lang.reflect.Modifier

class MainSpec extends Specification {
    def 'Main has an entry point'() {
        expect:
        def mainMethod = Main.class.getMethod("main", String[])
        mainMethod.getModifiers() == (Modifier.PUBLIC | Modifier.STATIC)
        mainMethod.getReturnType() == void
    }
}
