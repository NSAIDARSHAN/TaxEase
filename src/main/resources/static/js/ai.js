/**
 * TaxEase AI Tax Assistant Client Module.
 * Connects directly to backend Grounded AI service with conversation persistence and markdown rendering.
 */

let activeConversationUuid = null;
let activeCalculationUuid = null;

document.addEventListener('DOMContentLoaded', () => {
    const urlParams = new URLSearchParams(window.location.search);
    const calcUuid = urlParams.get('calcUuid');
    if (calcUuid) {
        activeCalculationUuid = calcUuid;
        explainSpecificCalculation(calcUuid);
    }

    const form = document.getElementById('aiChatForm');
    if (form) {
        form.addEventListener('submit', handleSendMessage);
    }

    loadConversationThreads();
});

async function explainSpecificCalculation(uuid) {
    appendUserMessage("Please explain my saved tax calculation breakdown.");
    showLoadingIndicator();

    try {
        const res = await window.api.post(`/api/v1/ai/explain/calculation/${encodeURIComponent(uuid)}`, {});
        hideLoadingIndicator();
        if (res && res.data) {
            activeConversationUuid = res.data.conversationUuid;
            appendAssistantMessage(res.data.reply);
        }
    } catch (err) {
        hideLoadingIndicator();
        appendErrorMessage(err.message || 'Failed to analyze calculation breakdown');
    }
}

async function handleSendMessage(e) {
    if (e) e.preventDefault();
    const input = document.getElementById('aiMessageInput');
    const msg = input.value.trim();
    if (!msg) return;

    input.value = '';
    appendUserMessage(msg);
    showLoadingIndicator();

    try {
        const payload = {
            conversationUuid: activeConversationUuid,
            calculationUuid: activeCalculationUuid,
            financialYear: document.getElementById('aiFySelect')?.value || '2024-25',
            message: msg
        };

        const res = await window.api.post('/api/v1/ai/chat', payload);
        hideLoadingIndicator();

        if (res && res.data) {
            activeConversationUuid = res.data.conversationUuid;
            appendAssistantMessage(res.data.reply);
            loadConversationThreads();
        }
    } catch (err) {
        hideLoadingIndicator();
        appendErrorMessage(err.message || 'Failed to generate response. Please try again.');
    }
}

window.sendPrompt = function(promptText) {
    const input = document.getElementById('aiMessageInput');
    if (input) {
        input.value = promptText;
        handleSendMessage();
    }
};

function appendUserMessage(text) {
    const container = document.getElementById('chatMessages');
    if (!container) return;

    const div = document.createElement('div');
    div.className = 'chat-bubble user';
    div.innerHTML = `<strong>You:</strong><br>${escapeHtml(text).replace(/\n/g, '<br>')}`;
    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

function appendAssistantMessage(markdownText) {
    const container = document.getElementById('chatMessages');
    if (!container) return;

    const div = document.createElement('div');
    div.className = 'chat-bubble ai';
    div.innerHTML = `
        <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:0.5rem; border-bottom:1px solid var(--border-light); padding-bottom:0.25rem;">
            <strong style="color:var(--primary);">TaxEase AI Assistant</strong>
            <span class="badge badge-success" style="font-size:0.6875rem;">Verified Engine Grounded</span>
        </div>
        ${formatMarkdown(markdownText)}
    `;
    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

function appendErrorMessage(errorText) {
    const container = document.getElementById('chatMessages');
    if (!container) return;

    const div = document.createElement('div');
    div.className = 'chat-bubble ai';
    div.style.borderColor = 'var(--danger)';
    div.innerHTML = `
        <strong class="text-danger">Assistant Notice:</strong><br>
        ${escapeHtml(errorText)}
    `;
    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

function showLoadingIndicator() {
    const container = document.getElementById('chatMessages');
    if (!container) return;

    const div = document.createElement('div');
    div.id = 'aiTypingIndicator';
    div.className = 'chat-bubble ai';
    div.style.color = 'var(--text-muted)';
    div.style.fontSize = '0.8125rem';
    div.innerHTML = `
        <span style="margin-right:0.35rem;">Analyzing statutory rules</span>
        <span class="ai-typing-dot"></span>
        <span class="ai-typing-dot"></span>
        <span class="ai-typing-dot"></span>
    `;
    container.appendChild(div);
    container.scrollTop = container.scrollHeight;
}

function hideLoadingIndicator() {
    const el = document.getElementById('aiTypingIndicator');
    if (el) el.remove();
}

async function loadConversationThreads() {
    const container = document.getElementById('conversationThreadsList');
    if (!container) return;

    try {
        const res = await window.api.get('/api/v1/ai/conversations');
        if (res && res.data) {
            container.innerHTML = '';
            if (res.data.length === 0) {
                container.innerHTML = '<div class="text-muted" style="font-size:0.75rem; padding:0.5rem;">No previous conversations.</div>';
                return;
            }

            res.data.forEach(thread => {
                const btn = document.createElement('button');
                btn.className = `btn btn-sm btn-block ${thread.uuid === activeConversationUuid ? 'btn-primary' : 'btn-secondary'}`;
                btn.style.textAlign = 'left';
                btn.style.fontSize = '0.75rem';
                btn.style.padding = '0.35rem 0.5rem';
                btn.style.overflow = 'hidden';
                btn.style.textOverflow = 'ellipsis';
                btn.style.whiteSpace = 'nowrap';
                btn.textContent = thread.title || 'Conversation Session';
                btn.onclick = () => loadSpecificThread(thread.uuid);
                container.appendChild(btn);
            });
        }
    } catch (err) {
        console.error(err);
    }
}

async function loadSpecificThread(uuid) {
    try {
        const res = await window.api.get(`/api/v1/ai/conversations/${encodeURIComponent(uuid)}`);
        if (res && res.data) {
            activeConversationUuid = uuid;
            const container = document.getElementById('chatMessages');
            container.innerHTML = '';

            res.data.messages.forEach(m => {
                if (m.senderRole === 'USER') {
                    appendUserMessage(m.content);
                } else {
                    appendAssistantMessage(m.content);
                }
            });
            loadConversationThreads();
        }
    } catch (err) {
        window.showToast(err.message || 'Failed to load thread', 'danger');
    }
}

/**
 * Basic Markdown to Clean HTML Formatter for tax tables and lists.
 */
function formatMarkdown(text) {
    if (!text) return '';

    let html = escapeHtml(text);

    // Headers
    html = html.replace(/^### (.*$)/gim, '<h4 style="margin:0.5rem 0; font-size:0.9375rem; color:var(--text-main);">$1</h4>');
    html = html.replace(/^## (.*$)/gim, '<h3 style="margin:0.65rem 0; font-size:1rem; color:var(--primary);">$1</h3>');

    // Bold & Italics
    html = html.replace(/\*\*(.*?)\*\*/gim, '<strong>$1</strong>');
    html = html.replace(/\*(.*?)\*/gim, '<em>$1</em>');

    // Code blocks & formulas
    html = html.replace(/\$\$(.*?)\$\$/gim, '<div class="mono" style="background:var(--bg-subtle); padding:0.4rem 0.6rem; border-radius:3px; margin:0.35rem 0; font-size:0.8125rem;">$1</div>');
    html = html.replace(/`([^`]+)`/gim, '<span class="mono" style="background:var(--bg-subtle); padding:0.1rem 0.3rem; border-radius:2px;">$1</span>');

    // Line breaks
    html = html.replace(/\n\n/gim, '<br><br>');
    html = html.replace(/\n- /gim, '<br>• ');

    return html;
}

function escapeHtml(str) {
    if (!str) return '';
    return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
}
