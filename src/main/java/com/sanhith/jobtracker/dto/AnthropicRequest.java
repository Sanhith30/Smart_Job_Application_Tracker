package com.sanhith.jobtracker.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AnthropicRequest — DTO representing the JSON payload sent to the Claude API.
 *
 * <p>Using a strongly-typed DTO instead of a generic Map is a Java best practice.
 * It ensures the JSON structure is correct at compile-time and allows Jackson
 * to serialize the object cleanly.
 *
 * @author Sanhith
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnthropicRequest {

    private String model;
    private int max_tokens;
    private List<Message> messages;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Message {
        private String role;
        private String content;
    }
}
