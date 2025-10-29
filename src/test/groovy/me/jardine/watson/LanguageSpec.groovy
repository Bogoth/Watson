package me.jardine.watson

import spock.lang.Specification

import java.util.stream.Collectors
import java.util.stream.Stream

class LanguageSpec extends Specification {
    def 'Language Feature: #feature'() {
        given:
        World world = loadActual("language/${feature}.wtsn")
        Checker checker = loadExpected("language/${feature}.wprf")
        println world

        expect:
        verifyEach(checker.checks) {check ->
            check & world
        }

        where:
        feature << ['basic']
    }

    Checker loadExpected(String path) {
        return new Checker(loadContent(path))
    }

    World loadActual(String path) {
        World result = new World()
        result.read(loadContent(path).collect(Collectors.joining("\n")))
        return result
    }

    Stream<String> loadContent(String path) {
        return new BufferedReader(new InputStreamReader(getClass().getClassLoader().getResourceAsStream(path)))
                .lines()
    }

    class Check {
        boolean valid
        String conclusionId
        List<String> premiseIds
        String string

        def and(World world) {
            def conclusion = world.get(conclusionId)
            assert conclusion
            assert conclusion instanceof World.Conclusion
            assert conclusion.isValid() == valid
            assert premiseIds =~ conclusion.premises
            return true
        }

        String toString() {
            return string
        }
    }

    class Checker {
        List<Check> checks

        Checker(Stream<String> logic) {
            this.checks = logic.map {parse(it)}.collect(Collectors.toList())
        }

        Check parse(String line) {
            def result = new Check()
            def args = line.split(":", 2)
            result.conclusionId = args[0].trim()
            args = args[1].split(/\|/, 2)
            result.valid = args[0].trim() == 'valid'
            result.premiseIds = result.valid ? args[1].trim().split(" +") as List : null
            result.string = line
            return result
        }
    }
}
