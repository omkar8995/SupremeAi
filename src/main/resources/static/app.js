let currentSessionId = null;

const sidebar = document.getElementById('sidebar');
const sessionList = document.getElementById('sessionList');
const chatCount = document.getElementById('chatCount');
const messagesEl = document.getElementById('messages');
const promptInput = document.getElementById('promptInput');
const modeSelect = document.getElementById('modeSelect');
const providerSelect = document.getElementById('providerSelect');
const ragInput = document.getElementById('ragInput');
const ragCount = document.getElementById('ragCount');

// Minimize / Maximize Sidebar Controls
document.getElementById('toggleSidebarBtn').onclick = () => {
    sidebar.classList.toggle('collapsed');
};
document.getElementById('minimizeSidebarBtn').onclick = () => {
    sidebar.classList.add('collapsed');
    sidebar.classList.remove('maximized');
};
document.getElementById('maximizeSidebarBtn').onclick = () => {
    sidebar.classList.remove('collapsed');
    sidebar.classList.toggle('maximized');
};

// Day Mode / Night Mode Theme Toggle
const themeToggleBtn = document.getElementById('themeToggleBtn');

function applyTheme(theme) {
    if (theme === 'light') {
        document.documentElement.setAttribute('data-theme', 'light');
        themeToggleBtn.textContent = '🌙 Night Mode';
    } else {
        document.documentElement.removeAttribute('data-theme');
        themeToggleBtn.textContent = '☀️ Day Mode';
    }
}

applyTheme(localStorage.getItem('supremeai_theme') || 'dark');

themeToggleBtn.onclick = () => {
    const isLight = document.documentElement.getAttribute('data-theme') === 'light';
    const nextTheme = isLight ? 'dark' : 'light';
    localStorage.setItem('supremeai_theme', nextTheme);
    applyTheme(nextTheme);
};

function usePrompt(text) {
    promptInput.value = text;
    sendMessage();
}

function formatMarkdown(raw) {
    let safe = raw.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    safe = safe.replace(/```([\s\S]*?)```/g, '<pre><code>$1</code></pre>');
    safe = safe.replace(/`([^`]+)`/g, '<code>$1</code>');
    safe = safe.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
    return safe.replace(/\n/g, '<br>');
}

async function loadSessions() {
    const res = await fetch('/api/sessions');
    const sessions = await res.json();
    chatCount.textContent = sessions.length;
    sessionList.innerHTML = '';

    sessions.forEach(s => {
        const div = document.createElement('div');
        div.className = 'session-item' + (s.id === currentSessionId ? ' active' : '');

        const titleSpan = document.createElement('span');
        titleSpan.className = 'session-title';
        titleSpan.textContent = s.title;
        div.onclick = () => selectSession(s.id);

        const delBtn = document.createElement('button');
        delBtn.className = 'delete-chat-btn';
        delBtn.title = 'Delete chat';
        delBtn.textContent = 'Delete';
        delBtn.onclick = (e) => deleteSession(s.id, e);

        div.appendChild(titleSpan);
        div.appendChild(delBtn);
        sessionList.appendChild(div);
    });
}

async function deleteSession(id, event) {
    event.stopPropagation();
    await fetch(`/api/sessions/${id}`, { method: 'DELETE' });
    if (currentSessionId === id) {
        resetWelcome();
    }
    loadSessions();
}

async function selectSession(id) {
    currentSessionId = id;
    loadSessions();
    const res = await fetch(`/api/sessions/${id}/messages`);
    const msgs = await res.json();
    messagesEl.innerHTML = '';
    msgs.forEach(m => appendMessage(m.role, m.content, m.routedEngine));
}

function appendMessage(role, content, engine) {
    const welcome = messagesEl.querySelector('.welcome');
    if (welcome) welcome.remove();

    const div = document.createElement('div');
    div.className = `msg ${role}`;

    if (role === 'assistant') {
        const header = document.createElement('div');
        header.className = 'msg-header';

        const meta = document.createElement('span');
        meta.className = 'msg-meta';
        meta.textContent = engine || 'SUPREMEAI';

        const copyBtn = document.createElement('button');
        copyBtn.className = 'copy-btn';
        copyBtn.textContent = 'Copy';
        copyBtn.onclick = () => {
            navigator.clipboard.writeText(content);
            copyBtn.textContent = 'Copied!';
            setTimeout(() => copyBtn.textContent = 'Copy', 1500);
        };

        header.appendChild(meta);
        header.appendChild(copyBtn);
        div.appendChild(header);

        const body = document.createElement('div');
        body.className = 'msg-body';
        body.innerHTML = formatMarkdown(content);
        div.appendChild(body);
    } else {
        div.textContent = content;
    }

    messagesEl.appendChild(div);
    messagesEl.scrollTop = messagesEl.scrollHeight;
    return div;
}

async function sendMessage() {
    const prompt = promptInput.value.trim();
    if (!prompt) return;
    promptInput.value = '';
    appendMessage('user', prompt);

    const loader = appendMessage('assistant', 'Thinking...', 'SUPREMEAI • PROCESSING');

    const res = await fetch('/api/chat', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
            sessionId: currentSessionId,
            prompt,
            mode: modeSelect.value,
            provider: providerSelect.value
        })
    });
    const data = await res.json();
    loader.remove();
    currentSessionId = data.sessionId;
    appendMessage('assistant', data.reply, data.engine);
    loadSessions();
}

function resetWelcome() {
    currentSessionId = null;
    messagesEl.innerHTML = `
        <div class="welcome">
            <img src="/images/logo-banner.png" alt="SupremeAI" class="welcome-logo" onerror="this.style.display='none'">
            <p class="welcome-slogan">Always With You, Always For You...!</p>
            <h2>Welcome to <span>SupremeAI</span></h2>
            <p>Multi-Model Routing • Persistent Memory • Custom RAG Knowledge Base</p>
        </div>`;
}

document.getElementById('sendBtn').onclick = sendMessage;
promptInput.addEventListener('keydown', e => {
    if (e.key === 'Enter' && !e.shiftKey) {
        e.preventDefault();
        sendMessage();
    }
});

document.getElementById('newChatBtn').onclick = () => {
    resetWelcome();
    loadSessions();
};

document.getElementById('addRagBtn').onclick = async () => {
    const text = ragInput.value.trim();
    if (!text) return;
    const res = await fetch('/api/knowledge', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ text })
    });
    const data = await res.json();
    ragCount.textContent = data.count;
    ragInput.value = '';
};

document.getElementById('clearRagBtn').onclick = async () => {
    await fetch('/api/knowledge', { method: 'DELETE' });
    ragCount.textContent = '0';
};

loadSessions();