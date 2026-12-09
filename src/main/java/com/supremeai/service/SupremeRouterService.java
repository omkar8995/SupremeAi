package com.supremeai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class SupremeRouterService {

    @Value("${supremeai.provider:DEMO}")
    private String defaultProvider;

    @Value("${supremeai.ollama.url:http://localhost:11434/api/generate}")
    private String ollamaUrl;

    @Value("${supremeai.ollama.model:llama3}")
    private String ollamaModel;

    @Value("${supremeai.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${supremeai.gemini.model:gemini-2.5-flash}")
    private String geminiModel;

    private final RestTemplate restTemplate = new RestTemplate();
    private final List<String> knowledgeBase = new ArrayList<>();

    public void addKnowledge(String text) {
        if (text != null && !text.isBlank()) {
            knowledgeBase.add(text.trim());
        }
    }

    public List<String> getKnowledgeBase() {
        return Collections.unmodifiableList(knowledgeBase);
    }

    public void clearKnowledge() {
        knowledgeBase.clear();
    }

    /**
     * Smart Intent Router: Detects the best reasoning mode for the user prompt.
     */
    public String detectBestMode(String prompt, String requestedMode) {
        if (requestedMode != null && !requestedMode.equalsIgnoreCase("AUTO")) {
            return requestedMode.toUpperCase();
        }
        String lower = prompt.toLowerCase();
        if (lower.contains("code") || lower.contains("java") || lower.contains("spring") || lower.contains("bug") || lower.contains("sql")) {
            return "CODE_MASTER";
        } else if (lower.contains("solve") || lower.contains("math") || lower.contains("prove") || lower.contains("analyze") || lower.contains("compare")) {
            return "DEEP_THINK";
        } else if (lower.contains("story") || lower.contains("poem") || lower.contains("quote") || lower.contains("write")) {
            return "CREATIVE_STUDIO";
        }
        return "FAST_CHAT";
    }

    public Map<String, String> generateResponse(String prompt, String mode, String providerOverride) {
        String activeProvider = (providerOverride != null && !providerOverride.isBlank())
                ? providerOverride.toUpperCase()
                : defaultProvider.toUpperCase();

        String routedMode = detectBestMode(prompt, mode);
        String enrichedPrompt = buildRagPrompt(prompt, routedMode);
        String reply;

        try {
            switch (activeProvider) {
                case "OLLAMA":
                    reply = callOllama(enrichedPrompt);
                    break;
                case "GEMINI":
                    reply = callGemini(enrichedPrompt);
                    break;
                default:
                    reply = runDemoEngine(prompt, routedMode);
                    activeProvider = "DEMO";
            }
        } catch (Exception e) {
            reply = "[SupremeAI Fallback] Could not reach " + activeProvider + " (" + e.getMessage() + ").\n\n"
                    + runDemoEngine(prompt, routedMode);
        }

        Map<String, String> result = new HashMap<>();
        result.put("reply", reply);
        result.put("engine", activeProvider + " • " + routedMode);
        return result;
    }

    private String buildRagPrompt(String userPrompt, String mode) {
        StringBuilder sb = new StringBuilder();
        sb.append("You are SupremeAI operating in ").append(mode).append(" mode.\n");
        if (!knowledgeBase.isEmpty()) {
            sb.append("Use the following user-provided Knowledge Base context if relevant:\n");
            for (int i = 0; i < knowledgeBase.size(); i++) {
                sb.append("[Doc ").append(i + 1).append("]: ").append(knowledgeBase.get(i)).append("\n");
            }
        }
        sb.append("\nUser Query: ").append(userPrompt);
        return sb.toString();
    }

    @SuppressWarnings("unchecked")
    private String callOllama(String prompt) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", ollamaModel);
        body.put("prompt", prompt);
        body.put("stream", false);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> response = restTemplate.postForEntity(ollamaUrl, new HttpEntity<>(body, headers), Map.class);
        if (response.getBody() != null && response.getBody().get("response") != null) {
            return response.getBody().get("response").toString();
        }
        return "Empty response from Ollama.";
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String prompt) {
        if (geminiApiKey == null || geminiApiKey.isBlank() || geminiApiKey.startsWith("YOUR_")) {
            throw new IllegalStateException("Set supremeai.gemini.api-key in application.properties");
        }
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel + ":generateContent?key=" + geminiApiKey;
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))
        );
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> response = restTemplate.postForEntity(url, new HttpEntity<>(body, headers), Map.class);
        Map<String, Object> respBody = response.getBody();
        if (respBody != null && respBody.containsKey("candidates")) {
            List<Map<String, Object>> candidates = (List<Map<String, Object>>) respBody.get("candidates");
            Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
            List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
            return parts.get(0).get("text").toString();
        }
        return "Empty response from Gemini API.";
    }

    private String runDemoEngine(String prompt, String mode) {
        String ragNote = knowledgeBase.isEmpty()
                ? ""
                : "\n\n[RAG Active] Checked " + knowledgeBase.size() + " custom knowledge snippet(s) in memory.";

        return "**SupremeAI (" + mode + " Mode)**\n\n"
                + "I received your prompt: \"" + prompt + "\"\n\n"
                + "• **Smart Router:** Automatically selected `" + mode + "` based on your intent.\n"
                + "• **Next Step:** Switch the top-right provider to **OLLAMA** (free local Llama 3 / DeepSeek) or add your **Gemini API Key** in `application.properties` to unlock live LLM intelligence."
                + ragNote;
    }
}
