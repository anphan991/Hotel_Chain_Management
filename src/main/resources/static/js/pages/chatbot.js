(() => {
    const STORAGE_KEY = 'ute_chatbot_history_v1';
    const DEFAULT_IMG = 'https://images.unsplash.com/photo-1590490360182-c33d577b3427?auto=format&fit=crop&w=400&q=80';
    const WELCOME_MSG =
        'Kính chào Quý khách đến với **UTEHotel Collection**! Em là trợ lý ảo Concierge AI.\n'
        + 'Quý khách cần tìm phòng nghỉ, xem bảng giá hay hỏi quy định nhận/trả phòng ạ?';
    const INITIAL_QUICK_REPLIES = [
        'Giờ nhận & trả phòng?',
        'Tìm phòng ở Đà Nẵng',
        'Tìm phòng ở Hà Nội',
        'Chính sách hoàn cọc 48h'
    ];

    const fab = document.getElementById('uteChatFab');
    const fabIcon = document.getElementById('uteChatFabIcon');
    const panel = document.getElementById('uteChatPanel');
    const closeBtn = document.getElementById('uteChatCloseBtn');
    const resetBtn = document.getElementById('uteChatResetBtn');
    const messagesEl = document.getElementById('uteChatMessages');
    const quickRepliesEl = document.getElementById('uteChatQuickReplies');
    const form = document.getElementById('uteChatForm');
    const input = document.getElementById('uteChatInput');
    const sendBtn = document.getElementById('uteChatSendBtn');

    if (!fab || !panel || !messagesEl) return;

    let isSending = false;
    let history = loadHistory();

    function loadHistory() {
        try {
            const raw = sessionStorage.getItem(STORAGE_KEY);
            return raw ? JSON.parse(raw) : [];
        } catch (e) {
            return [];
        }
    }

    function saveHistory() {
        try {
            sessionStorage.setItem(STORAGE_KEY, JSON.stringify(history.slice(-16)));
        } catch (e) {
            // bỏ qua nếu trình duyệt chặn sessionStorage
        }
    }

    function escapeHtml(str) {
        return String(str === undefined || str === null ? '' : str)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function formatBotText(text) {
        return escapeHtml(text)
            .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
            .replace(/\n/g, '<br>');
    }

    function formatVnd(price) {
        if (price === undefined || price === null) return 'Liên hệ';
        return new Intl.NumberFormat('vi-VN').format(Number(price)) + ' đ/đêm';
    }

    function safeUrl(url, fallback) {
        // Chỉ cho phép đường dẫn nội bộ hoặc https để tránh javascript: URL
        if (typeof url === 'string' && (url.startsWith('/') || url.startsWith('https://'))) return url;
        return fallback;
    }

    function scrollToBottom() {
        messagesEl.scrollTop = messagesEl.scrollHeight;
    }

    function appendMessage(role, text, suggestedRooms) {
        const row = document.createElement('div');
        row.className = 'ute-msg-row ' + (role === 'user' ? 'is-user' : 'is-bot');

        const bubble = document.createElement('div');
        bubble.className = 'ute-msg-bubble';
        if (role === 'user') {
            bubble.textContent = text;
        } else {
            bubble.innerHTML = formatBotText(text);
        }
        row.appendChild(bubble);

        if (role !== 'user' && Array.isArray(suggestedRooms) && suggestedRooms.length > 0) {
            const roomsWrap = document.createElement('div');
            roomsWrap.className = 'ute-chat-rooms';

            suggestedRooms.forEach((room) => {
                const imgUrl = safeUrl(room.primaryImageUrl, DEFAULT_IMG);
                const detailUrl = safeUrl(room.detailUrl, '/rooms/' + room.id);
                const card = document.createElement('div');
                card.className = 'ute-room-mini-card';
                card.innerHTML =
                    '<img class="ute-room-mini-thumb" src="' + escapeHtml(imgUrl) + '" alt="' + escapeHtml(room.typeName) + '">'
                    + '<div class="ute-room-mini-info">'
                    + '<div>'
                    + '<div class="ute-room-mini-name" title="' + escapeHtml(room.typeName) + '">' + escapeHtml(room.typeName) + '</div>'
                    + '<div class="ute-room-mini-meta"><i class="bi bi-geo-alt me-1"></i>' + escapeHtml(room.branchName)
                    + (room.maxCapacity ? ' · ' + escapeHtml(room.maxCapacity) + ' khách' : '') + '</div>'
                    + '</div>'
                    + '<div class="ute-room-mini-footer">'
                    + '<span class="ute-room-mini-price">' + escapeHtml(formatVnd(room.effectivePrice)) + '</span>'
                    + '<a class="ute-room-mini-btn" href="' + escapeHtml(detailUrl) + '">Xem phòng <i class="bi bi-arrow-right-short"></i></a>'
                    + '</div>'
                    + '</div>';
                const img = card.querySelector('img');
                img.addEventListener('error', () => { img.src = DEFAULT_IMG; });
                roomsWrap.appendChild(card);
            });

            row.appendChild(roomsWrap);
        }

        messagesEl.appendChild(row);
        scrollToBottom();
    }

    function renderQuickReplies(replies) {
        quickRepliesEl.innerHTML = '';
        if (!Array.isArray(replies) || replies.length === 0) return;
        replies.forEach((label) => {
            const btn = document.createElement('button');
            btn.type = 'button';
            btn.className = 'ute-quick-chip';
            btn.textContent = label;
            btn.addEventListener('click', () => sendMessage(label));
            quickRepliesEl.appendChild(btn);
        });
    }

    function showTypingIndicator() {
        const row = document.createElement('div');
        row.className = 'ute-msg-row is-bot';
        row.id = 'uteTypingIndicator';
        row.innerHTML =
            '<div class="ute-msg-bubble"><div class="ute-typing-dots" aria-label="Đang soạn trả lời">'
            + '<span></span><span></span><span></span></div></div>';
        messagesEl.appendChild(row);
        scrollToBottom();
    }

    function removeTypingIndicator() {
        const el = document.getElementById('uteTypingIndicator');
        if (el) el.remove();
    }

    function togglePanel(forceOpen) {
        const open = typeof forceOpen === 'boolean' ? forceOpen : !panel.classList.contains('is-open');
        panel.classList.toggle('is-open', open);
        panel.setAttribute('aria-hidden', String(!open));
        fabIcon.className = open ? 'bi bi-x-lg' : 'bi bi-chat-dots-fill';
        if (open) {
            setTimeout(() => input.focus(), 180);
            scrollToBottom();
        }
    }

    function initConversation() {
        messagesEl.innerHTML = '';
        if (history.length === 0) {
            appendMessage('model', WELCOME_MSG, []);
        } else {
            history.forEach((item) => appendMessage(item.role, item.text, item.suggestedRooms || []));
        }
        renderQuickReplies(INITIAL_QUICK_REPLIES);
    }

    async function sendMessage(text) {
        const trimmed = (text || '').trim();
        if (!trimmed || isSending) return;

        isSending = true;
        sendBtn.disabled = true;
        input.value = '';

        appendMessage('user', trimmed, []);
        const payloadHistory = history.slice(-6).map((h) => ({ role: h.role, text: h.text }));
        history.push({ role: 'user', text: trimmed });
        saveHistory();

        showTypingIndicator();

        try {
            const res = await fetch('/api/chatbot/chat', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ message: trimmed, history: payloadHistory })
            });
            if (!res.ok) throw new Error('HTTP ' + res.status);

            const data = await res.json();
            removeTypingIndicator();

            const replyText = data.reply || 'Dạ em chưa rõ yêu cầu, Quý khách vui lòng diễn đạt lại giúp em ạ.';
            const rooms = Array.isArray(data.suggestedRooms) ? data.suggestedRooms : [];

            appendMessage('model', replyText, rooms);
            history.push({ role: 'model', text: replyText, suggestedRooms: rooms });
            saveHistory();

            if (Array.isArray(data.quickReplies) && data.quickReplies.length > 0) {
                renderQuickReplies(data.quickReplies);
            }
        } catch (err) {
            removeTypingIndicator();
            appendMessage('model',
                'Dạ hiện kết nối trợ lý AI đang tạm gián đoạn. Quý khách vui lòng thử lại sau ít giây hoặc gọi hotline chi nhánh để được hỗ trợ ngay ạ!', []);
        } finally {
            isSending = false;
            sendBtn.disabled = false;
            input.focus();
        }
    }

    fab.addEventListener('click', () => togglePanel());
    closeBtn.addEventListener('click', () => togglePanel(false));
    resetBtn.addEventListener('click', () => {
        history = [];
        sessionStorage.removeItem(STORAGE_KEY);
        initConversation();
    });
    form.addEventListener('submit', (e) => {
        e.preventDefault();
        sendMessage(input.value);
    });

    initConversation();
})();
