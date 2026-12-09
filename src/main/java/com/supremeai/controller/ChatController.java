package com.supremeai.controller;

import com.supremeai.model.ChatMessage;
import com.supremeai.model.ChatSession;
import com.supremeai.repository.ChatMessageRepository;
import com.supremeai.repository.ChatSessionRepository;
import com.supremeai.service.SupremeRouterService;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatSessionRepository sessionRepo;
    private final ChatMessageRepository messageRepo;
    private final SupremeRouterService routerService;

    public ChatController(ChatSessionRepository sessionRepo,
                          ChatMessageRepository messageRepo,
                          SupremeRouterService routerService) {
        this.sessionRepo = sessionRepo;
        this.messageRepo = messageRepo;
        this.routerService = routerService;
    }

    @GetMapping("/sessions")
    public List<ChatSession> getSessions() {
        return sessionRepo.findAllByOrderByCreatedAtDesc();
    }

    @PostMapping("/sessions")
    public ChatSession createSession(@RequestBody(required = false) Map<String, String> body) {
        String title = (body != null && body.get("title") != null && !body.get("title").isBlank())
                ? body.get("title")
                : "New SupremeAI Chat";
        return sessionRepo.save(new ChatSession(title));
    }

    @GetMapping("/sessions/{id}/messages")
    public List<ChatMessage> getMessages(@PathVariable Long id) {
        return messageRepo.findBySessionIdOrderByTimestampAsc(id);
    }
    
    @DeleteMapping("/sessions/{id}")
    public Map<String, Object> deleteSession(@PathVariable Long id) {
        messageRepo.deleteBySessionId(id);
        sessionRepo.deleteById(id);
        return Map.of("deleted", true, "id", id);
    }

    @PostMapping("/chat")
    public Map<String, Object> chat(@RequestBody Map<String, Object> payload) {
        Long sessionId = payload.get("sessionId") != null ? Long.valueOf(payload.get("sessionId").toString()) : null;
        String prompt = payload.getOrDefault("prompt", "").toString();
        String mode = payload.getOrDefault("mode", "AUTO").toString();
        String provider = payload.getOrDefault("provider", "").toString();

        if (sessionId == null) {
            String title = prompt.length() > 32 ? prompt.substring(0, 32) + "..." : prompt;
            ChatSession session = sessionRepo.save(new ChatSession(title.isBlank() ? "New Chat" : title));
            sessionId = session.getId();
        }

        messageRepo.save(new ChatMessage(sessionId, "user", prompt, "USER"));

        Map<String, String> aiResult = routerService.generateResponse(prompt, mode, provider);
        ChatMessage assistantMsg = messageRepo.save(
                new ChatMessage(sessionId, "assistant", aiResult.get("reply"), aiResult.get("engine"))
        );

        Map<String, Object> response = new HashMap<>();
        response.put("sessionId", sessionId);
        response.put("reply", assistantMsg.getContent());
        response.put("engine", assistantMsg.getRoutedEngine());
        return response;
    }

    @GetMapping("/knowledge")
    public List<String> getKnowledge() {
        return routerService.getKnowledgeBase();
    }

    @PostMapping("/knowledge")
    public Map<String, Object> addKnowledge(@RequestBody Map<String, String> body) {
        routerService.addKnowledge(body.get("text"));
        return Map.of("count", routerService.getKnowledgeBase().size());
    }

    @DeleteMapping("/knowledge")
    public Map<String, Object> clearKnowledge() {
        routerService.clearKnowledge();
        return Map.of("count", 0);
    }
    
}
