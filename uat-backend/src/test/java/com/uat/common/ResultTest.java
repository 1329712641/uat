package com.uat.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

class ResultTest {

    @Test
    void ok_should_wrap_success_payload() {
        Result<String> result = Result.ok("hello");
        assertEquals(200, result.getCode());
        assertEquals("success", result.getMessage());
        assertEquals("hello", result.getData());
    }

    @Test
    void fail_should_wrap_error_message() {
        Result<Void> result = Result.fail(400, "bad request");
        assertEquals(400, result.getCode());
        assertEquals("bad request", result.getMessage());
        assertNull(result.getData());
    }
}
