document.addEventListener('DOMContentLoaded', () => {
    const board = document.querySelector('[data-housekeeping-board]');
    if (!board) return;

    const branchId = board.dataset.branchId;
    const listContainer = board.querySelector('[data-housekeeping-list]');
    const connection = board.querySelector('[data-housekeeping-connection]');
    if (!branchId || !listContainer || !connection) return;

    const labels = {
        floor: board.dataset.labelFloor || 'Tầng {0}',
        room: board.dataset.labelRoom || 'Phòng {0}',
        complete: board.dataset.labelComplete || 'Hoàn tất dọn phòng',
        completeRoom: board.dataset.labelCompleteRoom || 'Hoàn tất dọn phòng {0}',
        empty: board.dataset.labelEmpty || 'Hiện không có phòng nào chờ dọn.',
        dirty: board.dataset.labelDirty || 'Cần dọn',
        cleaning: board.dataset.labelCleaning || 'Đang dọn',
        connected: board.dataset.liveConnected || 'Đã kết nối · Danh sách tự động cập nhật khi có phòng mới',
        reconnecting: board.dataset.liveReconnecting || 'Mất kết nối cập nhật trực tiếp. Đang thử kết nối lại…',
        error: board.dataset.liveError || 'Không thể kết nối cập nhật trực tiếp. Vui lòng tải lại trang khi cần.'
    };

    let retryTimer;
    let roomSubscription = null;
    let requestedRefresh = 0;
    let renderedRefresh = 0;

    function formatTemplate(template, value) {
        return template.replace('{0}', value != null ? String(value) : '');
    }

    function el(tag, className, text) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (text != null) node.textContent = text;
        return node;
    }

    function renderCard(room) {
        const col = el('li', 'col');
        const article = el('article', 'card h-100 shadow-sm');
        const body = el('div', 'card-body d-flex flex-column p-3 p-lg-4');

        const top = el('div', 'd-flex justify-content-between align-items-center mb-1 gap-2');
        const floor = el('p', 'text-muted mb-0', formatTemplate(labels.floor, room.floor));
        const isDirty = room.cleaningStatus === 'DIRTY';
        const badge = el('span', `badge ${isDirty ? 'bg-warning text-dark' : 'bg-info text-dark'}`,
            isDirty ? labels.dirty : labels.cleaning);
        top.append(floor, badge);

        const title = el('h2', 'h4 mb-1', formatTemplate(labels.room, room.number));
        const roomType = el('p', 'mb-3', room.roomType || '');

        const form = el('form', 'mt-auto');
        form.method = 'post';
        form.action = `/housekeeping/rooms/${encodeURIComponent(room.id)}/clean`;

        const csrf = document.querySelector('meta[name="_csrf"]');
        if (csrf) {
            const input = document.createElement('input');
            input.type = 'hidden';
            input.name = '_csrf';
            input.value = csrf.content;
            form.append(input);
        }

        const btn = el('button', 'btn btn-dark w-100 py-2', labels.complete);
        btn.type = 'submit';
        btn.style.minHeight = '44px';
        btn.setAttribute('aria-label', formatTemplate(labels.completeRoom, room.number));
        form.append(btn);

        body.append(top, title, roomType, form);
        article.append(body);
        col.append(article);
        return col;
    }

    function renderRooms(rooms) {
        if (!Array.isArray(rooms) || rooms.length === 0) {
            const empty = el('p', 'border rounded bg-white p-4 mb-0', labels.empty);
            listContainer.replaceChildren(empty);
            return;
        }
        const ul = el('ul', 'row row-cols-1 row-cols-md-2 row-cols-xl-3 g-3 list-unstyled mb-0');
        rooms.forEach(room => ul.append(renderCard(room)));
        listContainer.replaceChildren(ul);
    }

    async function refresh() {
        const refreshId = ++requestedRefresh;
        try {
            const response = await fetch('/housekeeping/rooms/data', {
                credentials: 'same-origin',
                cache: 'no-store'
            });
            if (!response.ok) throw new Error(`HTTP ${response.status}`);
            const rooms = await response.json();
            if (refreshId > renderedRefresh) {
                renderRooms(rooms);
                renderedRefresh = refreshId;
                if (window.UteNotifications && typeof window.UteNotifications.refreshHousekeepingNotifications === 'function') {
                    window.UteNotifications.refreshHousekeepingNotifications();
                }
            }
        } catch (err) {
            if (refreshId === requestedRefresh) {
                connection.textContent = labels.reconnecting;
            }
        }
    }

    function connect() {
        if (typeof HotelWebSocket === 'undefined' || typeof SockJS === 'undefined' || typeof Stomp === 'undefined') {
            connection.textContent = labels.error;
            return;
        }
        HotelWebSocket.connect(() => {
            window.clearTimeout(retryTimer);
            connection.textContent = labels.connected;
            if (roomSubscription) {
                try { roomSubscription.unsubscribe(); } catch (e) { /* ignore */ }
            }
            roomSubscription = HotelWebSocket.subscribeRoomStatus(branchId, refresh);
            refresh();
        }, () => {
            connection.textContent = labels.reconnecting;
            window.clearTimeout(retryTimer);
            retryTimer = window.setTimeout(connect, 3000);
        });
    }

    connect();
    window.setInterval(refresh, 60000);
    window.addEventListener('beforeunload', () => {
        if (roomSubscription) {
            try { roomSubscription.unsubscribe(); } catch (e) { /* ignore */ }
            roomSubscription = null;
        }
    });
});
