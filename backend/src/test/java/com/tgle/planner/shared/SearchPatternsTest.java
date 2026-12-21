package com.tgle.planner.shared;

import com.tgle.planner.shared.infrastructure.persistence.SearchPatterns;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class SearchPatternsTest {

    @Nested
    class TermsTests {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t\n\r"})
        void shouldReturnEmptyListWhenNullOrBlank(String search) {
            assertThat(SearchPatterns.terms(search)).isEmpty();
        }

        @Test
        void shouldTrimLowercaseAndDeduplicateWhileKeepingOrder() {
            List<String> result = SearchPatterns.terms("Square CIRCLE square -Triangle -triangle");
            assertThat(result).containsExactly("square", "circle", "-triangle");
        }

        @Test
        void shouldKeepHyphensInsideWordsAndLoneHyphen() {
            List<String> result = SearchPatterns.terms("long-term -short-term -");
            assertThat(result).containsExactly("long-term", "-short-term", "-");
        }

        @Test
        void shouldCapAtTenUniqueValues() {
            String search = "one one two three four five six seven eight nine ten eleven twelve";
            List<String> result = SearchPatterns.terms(search);

            assertThat(result)
                    .hasSize(10)
                    .containsExactly("one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten");
        }
    }

    @Nested
    class NormalizeTests {

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {" ", "\t\n"})
        void shouldReturnEmptyStringWhenNullOrBlank(String search) {
            assertThat(SearchPatterns.normalize(search)).isEmpty();
        }

        @Test
        void shouldTrimAndLowercase() {
            assertThat(SearchPatterns.normalize(" SuMMeR fEsT ")).isEqualTo("summer fest");
        }
    }

    @Nested
    class EscapeLikeTests {

        @Test
        void shouldEscapeBackslashPercentAndUnderscore() {
            String pattern = SearchPatterns.escapeLike("100%_off\\deal");

            assertThat(pattern).isEqualTo("100\\%\\_off\\\\deal");
        }
    }

    @Nested
    class containsTests {

        @Test
        void shouldWrapEscapedTermInPercentWildcards() {
            String pattern = SearchPatterns.contains("100%_off\\deal");

            assertThat(pattern).isEqualTo("%100\\%\\_off\\\\deal%");
        }
    }
}
