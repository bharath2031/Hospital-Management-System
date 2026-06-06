/**
 * Chatbot Logic
 */

let isChatOpen = false;

function toggleChatbot() {
    const window = document.querySelector('.chatbot-window');
    isChatOpen = !isChatOpen;
    
    if (isChatOpen) {
        window.classList.add('open');
        // Load history if first time opening
        if (document.querySelectorAll('.message').length <= 1) {
            loadChatHistory();
        }
        setTimeout(() => document.getElementById('chatInput').focus(), 300);
    } else {
        window.classList.remove('open');
    }
}

async function loadChatHistory() {
    try {
        const history = await api.get('/patient/chat/history');
        if (history && history.length > 0) {
            const container = document.getElementById('chatMessages');
            // Keep the initial welcome message
            const welcomeMsg = container.firstElementChild.outerHTML;
            
            let html = welcomeMsg;
            history.forEach(msg => {
                const roleClass = msg.role === 'USER' ? 'user' : 'assistant';
                html += `
                    <div class="message ${roleClass}">
                        <div class="message-bubble">${escapeHtml(msg.message)}</div>
                    </div>
                `;
            });
            
            container.innerHTML = html;
            scrollToBottom();
        }
    } catch (error) {
        console.error('Error loading chat history:', error);
    }
}

async function sendChatMessage(e) {
    e.preventDefault();
    
    const input = document.getElementById('chatInput');
    const message = input.value.trim();
    if (!message) return;
    
    const container = document.getElementById('chatMessages');
    const btn = document.getElementById('chatSubmitBtn');
    
    // Add user message to UI
    container.insertAdjacentHTML('beforeend', `
        <div class="message user">
            <div class="message-bubble">${escapeHtml(message)}</div>
        </div>
    `);
    
    input.value = '';
    scrollToBottom();
    
    // Disable input while processing
    input.disabled = true;
    btn.disabled = true;
    
    // Add typing indicator
    const indicatorId = 'typing-' + Date.now();
    container.insertAdjacentHTML('beforeend', `
        <div class="message assistant" id="${indicatorId}">
            <div class="message-bubble">
                <div class="typing-indicator">
                    <div class="typing-dot"></div>
                    <div class="typing-dot"></div>
                    <div class="typing-dot"></div>
                </div>
            </div>
        </div>
    `);
    scrollToBottom();
    
    try {
        const response = await api.post('/patient/chat', { message });
        
        // Remove typing indicator
        document.getElementById(indicatorId).remove();
        
        // Format response (handle markdown-like bold text)
        let formattedReply = escapeHtml(response.reply);
        formattedReply = formattedReply.replace(/\*\*(.*?)\*\*/g, '<strong>$1</strong>');
        formattedReply = formattedReply.replace(/\n/g, '<br>');
        
        // Add assistant message
        container.insertAdjacentHTML('beforeend', `
            <div class="message assistant">
                <div class="message-bubble">${formattedReply}</div>
            </div>
        `);
    } catch (error) {
        document.getElementById(indicatorId).remove();
        container.insertAdjacentHTML('beforeend', `
            <div class="message assistant">
                <div class="message-bubble" style="background: rgba(239, 68, 68, 0.1); color: var(--color-danger);">
                    Sorry, I encountered an error connecting to the server.
                </div>
            </div>
        `);
    } finally {
        input.disabled = false;
        btn.disabled = false;
        input.focus();
        scrollToBottom();
    }
}

function scrollToBottom() {
    const container = document.getElementById('chatMessages');
    container.scrollTop = container.scrollHeight;
}

function escapeHtml(unsafe) {
    return unsafe
         .replace(/&/g, "&amp;")
         .replace(/</g, "&lt;")
         .replace(/>/g, "&gt;")
         .replace(/"/g, "&quot;")
         .replace(/'/g, "&#039;");
}
