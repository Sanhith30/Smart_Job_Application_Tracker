package com.sanhith.jobtracker.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * AnthropicResponse — DTO representing the JSON response from the Claude API.
 *
 * <p>{@code @JsonIgnoreProperties(ignoreUnknown = true)} tells Jackson to only
 * deserialize the fields we care about (the "content" array) and safely ignore
 * all the extra metadata (like tokens used, stop reasons, etc.) that Claude returns.
 * This makes our code resilient to future API changes.
 *
 * @author Sanhith
 */
@Data
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AnthropicResponse {

    private List<Content> content;

    @Data
    @NoArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Content {
        private String type;
        private String text;
    }
}
