document.addEventListener('DOMContentLoaded', () => {
    const main = document.getElementById('reception-main');
    const branchId = main?.dataset.branchId;
    const grid = document.querySelector('[data-room-grid]');
    const connection = document.querySelector('[data-grid-connection]');
    const modalElement = document.getElementById('roomActionModal');
    if (!branchId || !grid || !modalElement) return;

    const modal = new bootstrap.Modal(modalElement);
    const title = document.getElementById('roomActionTitle');
    const description = modalElement.querySelector('[data-room-modal-description]');
    const actions = modalElement.querySelector('[data-room-modal-actions]');
    let retryTimer;
    let requestedRefresh = 0;
    let renderedRefresh = 0;

    function state(room) {
        if (room.status === 'MAINTENANCE') return 'maintenance';
        if (room.cleaningStatus === 'CLEANING') return 'cleaning';
        if (room.cleaningStatus === 'DIRTY') return 'dirty';
        return room.status.toLowerCase();
    }

    function element(tag, className, value) {
        const node = document.createElement(tag);
        if (className) node.className = className;
        if (value != null) node.textContent = value;
        return node;
    }

    function renderCard(room) {
        const card = element('button', `room-grid-card ${state(room)}`);
        card.type = 'button';
        card.dataset.roomAction = '';
        Object.assign(card.dataset, {
            roomId: room.id, number: room.number, roomType: room.roomType,
            status: room.status, cleaningStatus: room.cleaningStatus,
            guest: room.guestName || '', bookingId: room.bookingId || '', detailId: room.detailId || ''
        });
        card.setAttribute('aria-haspopup', 'dialog');
        card.setAttribute('aria-label', `Phòng ${room.number}, ${room.label}. Xem thao tác`);
        const top = element('span', 'room-grid-card-top');
        top.append(element('strong', '', room.number), element('span', 'room-grid-state', room.label));
        const foot = element('span', 'room-grid-card-foot', 'Xem thao tác ↗');
        card.append(top, element('span', 'room-grid-type', room.roomType),
            element('span', 'room-grid-guest', room.guestName || 'Chưa có khách lưu trú'), foot);
        return card;
    }

    function renderRooms(floors) {
        const sections = document.createDocumentFragment();
        const entries = Object.entries(floors).sort((a, b) => Number(a[0]) - Number(b[0]));
        for (const [floor, rooms] of entries) {
            const section = element('section', 'room-grid-floor');
            const heading = element('div', 'room-grid-floor-heading');
            heading.append(element('h3', '', `Tầng ${floor}`), element('span', '', `${rooms.length} phòng`));
            const cards = element('div', 'room-grid-cards');
            rooms.forEach(room => cards.append(renderCard(room)));
            section.append(heading, cards);
            sections.append(section);
        }
        if (!entries.length) sections.append(element('p', 'reception-empty-state', 'Chi nhánh chưa có phòng vật lý để hiển thị.'));
        grid.replaceChildren(sections);
    }

    async function refresh() {
        const refreshId = ++requestedRefresh;
        try {
            const response = await fetch('/reception/room-grid/data', { credentials: 'same-origin', cache: 'no-store' });
            if (!response.ok) throw new Error(`HTTP ${response.status}`);
            const floors = await response.json();
            if (refreshId > renderedRefresh) {
                renderRooms(floors);
                renderedRefresh = refreshId;
            }
        } catch (error) {
            if (refreshId === requestedRefresh) {
                connection.textContent = 'Chưa tải được trạng thái mới. Dữ liệu hiện tại vẫn được giữ lại.';
            }
        }
    }

    function addLink(label, href, primary = false) {
        const link = element('a', `btn ${primary ? 'reception-primary-button' : 'reception-secondary-button'}`, label);
        link.href = href;
        actions.append(link);
    }

    function addActionForm(actionUrl, buttonClass, label) {
        const form = document.createElement('form');
        form.method = 'post';
        form.action = actionUrl;
        const csrf = document.querySelector('meta[name="_csrf"]');
        if (csrf) {
            const input = document.createElement('input');
            input.type = 'hidden';
            input.name = '_csrf';
            input.value = csrf.content;
            form.append(input);
        }
        const submit = element('button', `btn ${buttonClass}`, label);
        submit.type = 'submit';
        form.append(submit);
        actions.append(form);
    }

    function showActions(card) {
        const data = card.dataset;
        title.textContent = `Phòng ${data.number}`;
        description.textContent = `${data.roomType} · ${card.querySelector('.room-grid-state').textContent}`
            + (data.guest ? ` · ${data.guest}` : '');
        actions.replaceChildren();
        if (data.status === 'AVAILABLE' && ['DIRTY', 'CLEANING'].includes(data.cleaningStatus)) {
            addActionForm(`/reception/room-grid/${encodeURIComponent(data.roomId)}/clean`, 'reception-primary-button', 'Đã dọn xong');
        } else if (data.status === 'OCCUPIED') {
            if (data.detailId) addLink('Thêm dịch vụ', `/reception/services/record?detailId=${encodeURIComponent(data.detailId)}`);
            if (data.bookingId) addLink('Check-out', `/reception/check-out/${encodeURIComponent(data.bookingId)}`, true);
        } else if (data.status === 'RESERVED') {
            if (data.bookingId) addLink('Check-in', `/reception/check-in/${encodeURIComponent(data.bookingId)}`, true);
            else addLink('Xem đơn đã đặt', '/reception/bookings?status=CONFIRMED', true);
        } else if (data.status === 'AVAILABLE' && data.cleaningStatus === 'CLEAN') {
            addLink('Đặt phòng tại quầy', '/reception/walk-in', true);
            addLink('Danh sách đơn check-in', '/reception/bookings?status=CONFIRMED');
            addActionForm(`/reception/room-grid/${encodeURIComponent(data.roomId)}/dirty`, 'reception-secondary-button', 'Báo cần dọn');
        } else {
            actions.append(element('p', 'text-muted mb-0', 'Phòng chưa sẵn sàng nhận khách.'));
        }
        modal.show();
    }

    grid.addEventListener('click', event => {
        const card = event.target.closest('[data-room-action]');
        if (card) showActions(card);
    });

    function connect() {
        if (typeof HotelWebSocket === 'undefined' || typeof SockJS === 'undefined' || typeof Stomp === 'undefined') {
            connection.textContent = 'Không thể kết nối cập nhật trực tiếp. Vui lòng tải lại trang khi cần.';
            return;
        }
        HotelWebSocket.connect(client => {
            window.clearTimeout(retryTimer);
            connection.textContent = 'Đã kết nối · Sơ đồ tự cập nhật';
            HotelWebSocket.subscribeRoomStatus(branchId, refresh);
            refresh();
        }, () => {
            connection.textContent = 'Mất kết nối cập nhật trực tiếp. Đang thử kết nối lại…';
            window.clearTimeout(retryTimer);
            retryTimer = window.setTimeout(connect, 3000);
        });
    }
    connect();
    window.setInterval(refresh, 60000);
    window.addEventListener('beforeunload', () => HotelWebSocket.disconnect());
});
