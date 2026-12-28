// SPDX-FileCopyrightText: 2026 klikli-dev
//
// SPDX-License-Identifier: MIT

package com.klikli_dev.theurgy.gametest;

import com.klikli_dev.theurgy.Theurgy;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Filters Theurgy game tests at registration time based on the {@value #SYSTEM_PROPERTY} system property.
 * <p>
 * Used by the {@code runGameTestServer} run configuration via {@code -Ptests=<term>[,<term>...]}. In normal play the
 * property is not set and all tests are registered unchanged.
 */
final class GameTestFilter {

    static final String SYSTEM_PROPERTY = "theurgy.gameTestFilter";

    private final String description;
    private final List<TermMatcher> matchers;
    private final Map<String, Integer> subjectCounts = new TreeMap<>();
    private final int[] matchCounts;
    private int total;
    private int selected;

    private GameTestFilter(String description, List<String> terms) {
        this.description = description;
        this.matchers = terms.stream().map(TermMatcher::new).toList();
        this.matchCounts = new int[this.matchers.size()];
    }

    static GameTestFilter inactive() {
        return new GameTestFilter("", List.of());
    }

    static GameTestFilter fromSystemProperty() {
        var raw = System.getProperty(SYSTEM_PROPERTY);
        if (raw == null || raw.isBlank()) {
            return inactive();
        }

        var terms = Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(term -> !term.isEmpty())
                .map(term -> term.toLowerCase(Locale.ROOT))
                .distinct()
                .toList();
        return new GameTestFilter(raw, terms);
    }

    boolean isActive() {
        return !this.matchers.isEmpty();
    }

    /**
     * Records a test and its subject, and returns whether the test should be registered.
     */
    boolean register(Identifier testId, String subject) {
        this.total++;
        this.subjectCounts.merge(subject, 1, Integer::sum);

        if (!this.isActive()) {
            this.selected++;
            return true;
        }

        var fullId = testId.toString();
        var path = testId.getPath();
        var matched = false;
        for (int i = 0; i < this.matchers.size(); i++) {
            var matcher = this.matchers.get(i);
            if (matcher.matches(fullId) || matcher.matches(path) || matcher.matches(subject)) {
                this.matchCounts[i]++;
                matched = true;
            }
        }
        if (matched) {
            this.selected++;
        }
        return matched;
    }

    /**
     * Logs the selection and fails if the filter is active but any term (or the filter as a whole) matched no tests.
     */
    void finish() {
        if (!this.isActive()) {
            Theurgy.LOGGER.info("Game test filter is not set; selected all {} of {} game tests.", this.selected, this.total);
            return;
        }

        var unmatched = new ArrayList<String>();
        for (int i = 0; i < this.matchers.size(); i++) {
            if (this.matchCounts[i] == 0) {
                unmatched.add(this.matchers.get(i).term());
            }
        }

        if (!unmatched.isEmpty() || this.selected == 0) {
            var message = "Game test filter '" + this.description + "' did not match any tests for term(s): "
                    + String.join(", ", unmatched)
                    + ". Selected " + this.selected + " of " + this.total + " game tests. "
                    + "Terms match test ids or subjects case-insensitively; * and ? wildcards are supported. "
                    + "Available subjects: " + this.availableSubjects() + ".";
            Theurgy.LOGGER.error(message);
            throw new IllegalArgumentException(message);
        }

        Theurgy.LOGGER.info("Game test filter '{}' is active: selected {} of {} game tests.",
                this.description, this.selected, this.total);
    }

    private String availableSubjects() {
        return this.subjectCounts.entrySet().stream()
                .map(entry -> entry.getKey() + " (" + entry.getValue() + ")")
                .collect(Collectors.joining(", "));
    }

    private static final class TermMatcher {

        private final String term;
        private final Pattern wildcardPattern;

        private TermMatcher(String term) {
            this.term = term;
            if (term.indexOf('*') >= 0 || term.indexOf('?') >= 0) {
                var regex = new StringBuilder();
                for (var character : term.toCharArray()) {
                    switch (character) {
                        case '*' -> regex.append(".*");
                        case '?' -> regex.append('.');
                        default -> {
                            if ("\\.[]{}()+-^$|".indexOf(character) >= 0) {
                                regex.append('\\');
                            }
                            regex.append(character);
                        }
                    }
                }
                this.wildcardPattern = Pattern.compile(regex.toString());
            } else {
                this.wildcardPattern = null;
            }
        }

        private String term() {
            return this.term;
        }

        private boolean matches(String candidate) {
            var lowerCandidate = candidate.toLowerCase(Locale.ROOT);
            if (this.wildcardPattern != null) {
                return this.wildcardPattern.matcher(lowerCandidate).matches();
            }
            return lowerCandidate.contains(this.term);
        }
    }
}
