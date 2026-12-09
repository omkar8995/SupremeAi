package com.supremeai.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "chat_messages")
public class ChatMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long sessionId;
    private String role; // "user" or "assistant"

    @Column(columnDefinition = "TEXT")
    private String content;

    private String routedEngine;
    private LocalDateTime timestamp = LocalDateTime.now();

    public ChatMessage() {}
    public ChatMessage(Long sessionId, String role, String content, String routedEngine) {
        this.sessionId = sessionId;
        this.role = role;
        this.content = content;
        this.routedEngine = routedEngine;
    }

    public Long getId() { return id; }
    public Long getSessionId() { return sessionId; }
    public void setSessionId(Long sessionId) { this.sessionId = sessionId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getRoutedEngine() { return routedEngine; }
    public void setRoutedEngine(String routedEngine) { this.routedEngine = routedEngine; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
