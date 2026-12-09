# SupremeAI — Next-Gen Multi-Model AI Orchestrator

## Quick Start (Windows / Eclipse / VS Code)
1. Extract `SupremeAI.zip`.
2. Open the folder in **VS Code** or **Eclipse (Import -> Existing Maven Project)**.
3. Run `SupremeAiApplication.java` (or run `mvn spring-boot:run` in terminal).
4. Open your browser at: `http://localhost:8080`

## Connecting a Real AI Brain
By default, SupremeAI runs in **DEMO Mode** so you can test the UI, chat history, Smart Router, and RAG Knowledge Base immediately.

### Option A: 100% Free & Offline (Ollama)
1. Install Ollama from `https://ollama.com`
2. Run in terminal: `ollama run llama3`
3. In SupremeAI's top bar, switch Engine to **Ollama (Local LLM)**.

### Option B: Cloud Intelligence (Gemini API)
1. Get a free API key from `https://aistudio.google.com`
2. Paste it into `src/main/resources/application.properties` under `supremeai.gemini.api-key`.
3. Restart the app and switch Engine to **Gemini API**.
