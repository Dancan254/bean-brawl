package com.yourjavaguy.beanbrawl.match.engine;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TurnPromptsTest {

    @Test
    void should_extract_first_java_block_from_reply() {
        var reply = "Here you go:\n```java\nclass A {}\n```\nRenamed things.";

        assertThat(TurnPrompts.extractCode(reply)).isEqualTo("class A {}\n");
    }

    @Test
    void should_return_null_when_reply_has_no_code() {
        assertThat(TurnPrompts.extractCode("I would rather not.")).isNull();
    }
}
