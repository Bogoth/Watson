package me.jardine.watson;

import me.jardine.watson.parser.WatsonBaseListener;
import me.jardine.watson.parser.WatsonLexer;
import me.jardine.watson.parser.WatsonParser;
import org.antlr.v4.runtime.BufferedTokenStream;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.TokenStream;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.ParseTreeWalker;

import java.util.*;
import java.util.stream.Stream;

import static java.util.stream.Collectors.*;

public class World {
    private final Map<String, Premise> elements = new HashMap<>();
    private final Set<String> knownTargets = new HashSet<>();

    public Premise get(String id) {
        return elements.get(id);
    }

    public void read(String logic) {
        WatsonLexer lexer = new WatsonLexer(CharStreams.fromString(logic));
        TokenStream tokenStream = new BufferedTokenStream(lexer);
        WatsonParser parser = new WatsonParser(tokenStream);
        WatsonParser.DocumentContext document = parser.document();
        document.premise().forEach(this::processPremise);
        document.conclusion().forEach(this::processConclusion);
    }

    private void processPremise(WatsonParser.PremiseContext premise) {
        String id = premise.WORD().getText();
        String description = extractDescription(premise);
        String aId = extractId(premise.element(0));
        String bId = extractId(premise.element(1));
        if (elements.containsKey(id))
            throw new RuntimeException("Duplicate Id name " + id + " @ " + premise.WORD().getSymbol().getLine());
        elements.put(id, new Premise(id, aId, bId, description));
    }

    private void processConclusion(WatsonParser.ConclusionContext conclusion) {
        String id = conclusion.WORD().getText();
        String description = extractDescription(conclusion);
        String aId = extractId(conclusion.element(0));
        String bId = extractId(conclusion.element(1));
        if (elements.containsKey(id))
            throw new RuntimeException("Duplicate Id name " + id + " @ " + conclusion.WORD().getSymbol().getLine());
        String missing = Stream.of(aId, bId)
                .filter(it -> !knownTargets.contains(it))
                .collect(joining(", "));
        if (!missing.isEmpty()) {
            throw new RuntimeException("Unknown Targets: " + missing + " @ " + conclusion.getStart().getLine());
        }
        elements.put(id, new Conclusion(id, aId, bId, description));
    }

    private String extractDescription(ParseTree elements) {
        return new Extractor(true).extract(elements);
    }

    public String extractId(WatsonParser.ElementContext element) {
        return new Extractor(false).extract(element);
    }

    @Override
    public String toString() {
        Map<Boolean, String> conclusions = elements.values()
                .stream()
                .collect(partitioningBy(it -> it instanceof Conclusion, mapping(Object::toString, joining("\n"))));
        return "WORLD\n---\ntargets: " + knownTargets + "\n" + conclusions.get(false) + "\n---\n" + conclusions.get(true);
    }

    public class Premise {
        private final String id;
        private final String left;
        private final String right;
        private final String description;

        private Premise(String id, String left, String right, String description) {
            this.id = id;
            knownTargets.add(this.left = left);
            knownTargets.add(this.right = right);
            this.description = description;
        }

        public String getLeft() {
            return left;
        }

        public String getRight() {
            return right;
        }

        public String getDescription() {
            return description;
        }

        public String toString() {
            return getDescription();
        }
    }

    public class Conclusion extends Premise {
        private boolean valid, solved;
        private List<Premise> premises;

        private Conclusion(String id, String left, String right, String description) {
            super(id, left, right, description);
        }

        public boolean isValid() {
            doSolve();
            return valid;
        }

        public List<Premise> getPremises() {
            doSolve();
            return premises;
        }

        @Override
        public String toString() {
            doSolve();
            String p = premises == null ? "" : " |\n" + premises.stream().map(Object::toString).map(it -> "\t" + it).collect(joining("\n"));
            return super.toString() + ": " + valid + p;
        }

        private void doSolve() {
            if (!solved)
                solve();
        }

        public void solve() {
            String target = getRight();
            String current = getLeft();
            Map<String, List<Premise>> byLeft = elements.values()
                    .stream()
                    .filter(it -> !(it instanceof Conclusion))
                    .collect(groupingBy(Premise::getLeft));
            premises = findPath(current, target, byLeft);
            valid = premises != null;
            solved = true;
        }

        private List<Premise> findPath(String current, String target, Map<String, List<Premise>> graph) {
            if (current.equals(target))
                return new ArrayList<>();
            List<Premise> mappings = graph.remove(current);
            if (mappings != null) {
                for (Premise next : mappings) {
                    List<Premise> result = findPath(next.getRight(), target, graph);
                    if (result != null) {
                        result.add(0, next);
                        return result;
                    }
                }
            }
            return null;
        }
    }

    private static class Extractor extends WatsonBaseListener {
        private StringBuilder builder;
        private boolean description;

        public Extractor(boolean description) {
            this.description = description;
        }

        public String extract(ParseTree tree) {
            builder = new StringBuilder();
            ParseTreeWalker walker = new ParseTreeWalker();
            walker.walk(this, tree);
            return builder.toString().trim();
        }

        @Override
        public void exitFiller(WatsonParser.FillerContext ctx) {
            if (description)
                appendWithSpace(ctx.WORD());
        }

        @Override
        public void exitWord(WatsonParser.WordContext ctx) {
            if (description && ctx.replacement() != null) {
                appendWithSpace(ctx.replacement().WORD());
            }
            if (!description || ctx.replacement() == null)
                builder.append(ctx.WORD().getText())
                        .append(' ');
        }

        private void appendWithSpace(List<? extends ParseTree> elements) {
            builder.append(elements
                            .stream()
                            .map(ParseTree::getText)
                            .collect(joining(" ")))
                    .append(' ');
        }
    }
}
