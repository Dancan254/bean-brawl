package com.yourjavaguy.beanbrawl.match.engine;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LineDiffTest {

    @Test
    void should_be_empty_when_only_trailing_whitespace_differs() {
        assertThat(LineDiff.between("class A {\n}\n", "class A {   \n}").isEmpty()).isTrue();
    }

    @Test
    void should_count_added_and_removed_lines() {
        var diff = LineDiff.between("a\nb\nc", "a\nB\nc\nd");

        assertThat(diff.added()).isEqualTo(2);
        assertThat(diff.removed()).isEqualTo(1);
    }
}
