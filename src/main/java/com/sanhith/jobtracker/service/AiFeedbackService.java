package com.sanhith.jobtracker.service;

import com.sanhith.jobtracker.dto.AnthropicRequest;
import com.sanhith.jobtracker.dto.AnthropicResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

/**
 * AiFeedbackService — Calls the Anthropic Claude API to generate
 * resume bullet point tips for a specific job application.
 *
 * <p>This implementation uses strongly-typed DTOs (AnthropicRequest/Response)
 * to handle JSON serialization and deserialization cleanly.
 *
 * @author Sanhith
 */
@Service
public class AiFeedbackService {

    private static final Logger log = LoggerFactory.getLogger(AiFeedbackService.class);

    @Value("${app.ai.anthropic.api-key}")
    private String apiKey;

    @Value("${app.ai.anthropic.api-url}")
    private String apiUrl;

    @Value("${app.ai.anthropic.model}")
    private String model;

    @Value("${app.ai.anthropic.max-tokens}")
    private int maxTokens;

    private final RestTemplate restTemplate;

    public AiFeedbackService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Calls the Anthropic Claude API to get 3 resume bullet point tips.
     */
    public String getResumeFeedback(String company, String role) {
        log.info("Calling Anthropic API for role: '{}' at company: '{}'", role, company);

        try {
            // 1. Build the prompt
            String prompt = String.format(
                "Given this job role: %s at %s, give me 3 specific resume bullet point tips " +
                "in exactly 100 words. Format each tip starting with a strong action verb.",
                role, company
            );

            // 2. Build HTTP headers
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-api-key", apiKey);
            headers.set("anthropic-version", "2023-06-01");

            // 3. Build the strongly-typed Request DTO
            AnthropicRequest requestBody = AnthropicRequest.builder()
                    .model(model)
                    .max_tokens(maxTokens)
                    .messages(List.of(new AnthropicRequest.Message("user", prompt)))
                    .build();

            HttpEntity<AnthropicRequest> request = new HttpEntity<>(requestBody, headers);

            // 4. Make the POST call — Jackson maps the JSON to our AnthropicResponse DTO
            AnthropicResponse response = restTemplate.postForObject(apiUrl, request, AnthropicResponse.class);

            // 5. Navigate the strongly-typed response object
            String feedback = extractTextFromResponse(response);
            log.info("Successfully received AI feedback for role: '{}'", role);
            return feedback;

        } catch (Exception ex) {
            log.error("Failed to call Anthropic API for role '{}' at '{}': {}",
                    role, company, ex.getMessage());
            return generateFallbackTips(company, role);
        }
    }

    /**
     * Extracts text safely from the AnthropicResponse object.
     */
    private String extractTextFromResponse(AnthropicResponse response) {
        if (response == null || response.getContent() == null || response.getContent().isEmpty()) {
            throw new RuntimeException("Invalid or empty response from Anthropic API");
        }

        String text = response.getContent().get(0).getText();
        if (text == null || text.isBlank()) {
            throw new RuntimeException("Empty text in Anthropic API response");
        }

        return text.trim();
    }

    /**
     * Fallback tips if the API fails or quota is exhausted.
     */
    private String generateFallbackTips(String company, String role) {
        return String.format(
            "AI tips temporarily unavailable. General tips for %s at %s:%n" +
            "1. Quantify your achievements with metrics (e.g., 'Reduced load time by 40%%').%n" +
            "2. Mirror keywords from the job description in your bullet points.%n" +
            "3. Lead each bullet with a strong action verb (Built, Designed, Optimized).",
            role, company
        );
    }
}
