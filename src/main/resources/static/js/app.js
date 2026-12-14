/**
 * UTEHotel Collection - Interactive Frontend Stack
 * Includes: Flatpickr Range Sync, Wishlist LocalStorage + Offcanvas Drawer,
 * Toast Notifications, Six Senses Sensory Switcher, HTMX Lifecycle Hooks, Scroll Reveal
 */
(function () {
    const WISHLIST_STORAGE_KEY = 'utehotel_wishlist_v1';

    function isEnLocale() {
        return (((document.documentElement && document.documentElement.lang) || '').toLowerCase()).startsWith('en');
    }

    function txRoomNameLocale(name) {
        if (!isEnLocale() || !name) return name || '';
        return String(name)
            .replace('(Hà Nội)', '(Ha Noi)')
            .replace('(Đà Nẵng)', '(Da Nang)')
            .replace('(TP.HCM)', '(Ho Chi Minh City)')
            .replace('(TP. Hồ Chí Minh)', '(Ho Chi Minh City)');
    }

    function txBranchNameLocale(name) {
        if (!isEnLocale() || !name) return name || '';
        return String(name)
            .replace('Hà Nội', 'Ha Noi')
            .replace('Đà Nẵng', 'Da Nang')
            .replace('Sài Gòn', 'Saigon')
            .replace('TP. Hồ Chí Minh', 'Ho Chi Minh City')
            .replace('TP.HCM', 'Ho Chi Minh City');
    }

    // 1. Toast Notification Helper
    window.showUteToast = function (title, message, iconClass) {
        const container = document.getElementById('uteToastContainer');
        if (!container) return;

        const toastEl = document.createElement('div');
        toastEl.className = 'toast align-items-center border-0 shadow-lg rounded-1 mb-2 show';
        toastEl.style.backgroundColor = '#191816';
        toastEl.style.color = '#FAF8F4';
        toastEl.setAttribute('role', 'alert');

        const icon = iconClass || 'bi-check-circle-fill text-warning';
        toastEl.innerHTML =
            '<div class="d-flex p-3 align-items-center">' +
                '<i class="bi ' + icon + ' fs-5 me-3"></i>' +
                '<div class="toast-body p-0 flex-grow-1">' +
                    '<div class="fw-semibold small">' + title + '</div>' +
                    '<div class="small text-white-50">' + message + '</div>' +
                '</div>' +
                '<button type="button" class="btn-close btn-close-white ms-2" data-bs-dismiss="toast"></button>' +
            '</div>';

        container.appendChild(toastEl);
        setTimeout(function () {
            toastEl.classList.remove('show');
            setTimeout(function () { toastEl.remove(); }, 250);
        }, 3400);
    };

    function escapeWishlistHtml(value) {
        if (value == null) return '';
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    // 2. Global Wishlist Manager (DB AJAX Sync cho thành viên + Guest Preview Drawer)
    window.UteWishlist = {
        serverItems: [],
        serverLoaded: false,
        pendingIds: {},

        isAuthenticated: function () {
            return resolveCurrentAuthUser() !== 'guest';
        },
        canUseServerWishlist: function () {
            if (!this.isAuthenticated()) return false;
            const flag = document.body ? document.body.getAttribute('data-can-customer-wishlist') : null;
            return flag === 'true';
        },
        readGuestItems: function () {
            try {
                const raw = localStorage.getItem(WISHLIST_STORAGE_KEY);
                const parsed = raw ? JSON.parse(raw) : [];
                return Array.isArray(parsed) ? parsed : [];
            } catch (e) {
                return [];
            }
        },
        mapServerItem: function (dto) {
            return {
                id: dto.roomTypeId,
                name: txRoomNameLocale(dto.typeName) || 'UTEHotel Room',
                branch: txBranchNameLocale(dto.branchName) || 'UTEHotel Collection',
                price: (Math.round(Number(dto.effectivePrice) || 0).toLocaleString('en-US') + (isEnLocale() ? ' đ/night' : ' đ/đêm')),
                image: dto.primaryImageUrl || ''
            };
        },
        refreshFromServer: async function () {
            if (!this.canUseServerWishlist()) {
                this.serverItems = [];
                this.serverLoaded = false;
                this.renderUI();
                return;
            }
            try {
                const guestIds = this.readGuestItems()
                    .map(function (item) { return Number(item && item.id); })
                    .filter(function (id) { return Number.isInteger(id) && id > 0; });

                const uniqueGuestIds = guestIds.filter(function (id, index) {
                    return guestIds.indexOf(id) === index;
                });

                const res = uniqueGuestIds.length > 0
                    ? await fetch('/api/customer/wishlist/sync', {
                        method: 'POST',
                        credentials: 'same-origin',
                        headers: {
                            'Content-Type': 'application/json',
                            'Accept': 'application/json'
                        },
                        body: JSON.stringify({ roomTypeIds: uniqueGuestIds })
                    })
                    : await fetch('/api/customer/wishlist', {
                        credentials: 'same-origin',
                        headers: { 'Accept': 'application/json' }
                    });

                if (res.status === 401 || res.status === 403 || !res.ok) return;
                const body = await res.json();
                if (body && body.success && Array.isArray(body.data)) {
                    if (uniqueGuestIds.length > 0) {
                        try {
                            localStorage.removeItem(WISHLIST_STORAGE_KEY);
                        } catch (e) {}
                    }
                    this.serverItems = body.data.map(this.mapServerItem);
                    this.serverLoaded = true;
                    this.renderUI();
                }
            } catch (e) {}
        },
        getItems: function () {
            if (this.isAuthenticated()) {
                return Array.isArray(this.serverItems) ? this.serverItems : [];
            }
            return this.readGuestItems();
        },
        saveItems: function (items) {
            if (this.isAuthenticated()) {
                this.serverItems = items;
                this.renderUI();
                return;
            }
            try {
                localStorage.setItem(WISHLIST_STORAGE_KEY, JSON.stringify(items));
            } catch (e) {}
            this.renderUI();
        },
        has: function (roomId) {
            const idStr = String(roomId);
            return this.getItems().some(function (item) { return String(item.id) === idStr; });
        },
        toggle: async function (room) {
            if (!room || !room.id) return false;
            const idStr = String(room.id);
            if (this.pendingIds[idStr]) {
                return this.has(idStr);
            }

            if (this.isAuthenticated() && !this.canUseServerWishlist()) {
                window.showUteToast(
                    isEnLocale() ? 'Customer Feature Only' : 'Chức năng Khách hàng',
                    isEnLocale() ? 'Internal staff accounts do not support personal wishlists.' : 'Tài khoản nhân sự nội bộ không hỗ trợ lưu Wishlist cá nhân.',
                    'bi-info-circle text-warning'
                );
                return false;
            }

            if (this.canUseServerWishlist()) {
                this.pendingIds[idStr] = true;
                try {
                    const res = await fetch('/api/customer/wishlist/toggle', {
                        method: 'POST',
                        credentials: 'same-origin',
                        headers: {
                            'Content-Type': 'application/json',
                            'Accept': 'application/json'
                        },
                        body: JSON.stringify({ roomTypeId: Number(room.id) })
                    });
                    if (res.status === 401) {
                        window.showUteToast(
                            isEnLocale() ? 'Sign In Required' : 'Vui lòng đăng nhập',
                            isEnLocale() ? 'Your session has expired. Please sign in again to save to your wishlist.' : 'Phiên đăng nhập đã hết hạn, hãy đăng nhập lại để lưu Wishlist.',
                            'bi-person-lock text-warning'
                        );
                        return false;
                    }
                    if (res.status === 403) {
                        window.showUteToast(
                            isEnLocale() ? 'Permission Denied' : 'Không có quyền thao tác',
                            isEnLocale() ? 'Only customer accounts can save rooms to a wishlist.' : 'Chỉ tài khoản khách hàng mới có thể lưu Wishlist.',
                            'bi-shield-lock text-warning'
                        );
                        return false;
                    }
                    const body = await res.json();
                    if (!res.ok || !body || !body.success || !body.data) {
                        throw new Error((body && body.message) || 'Không thể cập nhật danh sách yêu thích.');
                    }
                    const data = body.data;
                    const filtered = (this.serverItems || []).filter(function (it) { return String(it.id) !== idStr; });
                    if (data.inWishlist) {
                        const mapped = data.item ? this.mapServerItem(data.item) : {
                            id: Number(room.id),
                            name: room.name || 'UTEHotel Room',
                            branch: room.branch || 'UTEHotel Collection',
                            price: room.price || '',
                            image: room.image || ''
                        };
                        filtered.unshift(mapped);
                        this.serverItems = filtered;
                        this.serverLoaded = true;
                        this.renderUI();
                        window.showUteToast(
                            isEnLocale() ? 'Saved to Wishlist' : 'Đã lưu vào Wishlist',
                            mapped.name + (isEnLocale() ? ' has been saved to your account.' : ' đã được lưu vào tài khoản.'),
                            'bi-heart-fill text-danger'
                        );
                    } else {
                        this.serverItems = filtered;
                        this.serverLoaded = true;
                        this.renderUI();
                        window.showUteToast(
                            isEnLocale() ? 'Removed from Wishlist' : 'Đã xóa khỏi Wishlist',
                            (room.name || (isEnLocale() ? 'Room type' : 'Hạng phòng')) + (isEnLocale() ? ' has been removed from saved rooms.' : ' đã được gỡ khỏi danh sách lưu.'),
                            'bi-heart text-warning'
                        );
                    }
                    document.dispatchEvent(new CustomEvent('ute:wishlist-changed', {
                        detail: {
                            roomTypeId: Number(room.id),
                            inWishlist: Boolean(data.inWishlist),
                            totalCount: typeof data.totalCount === 'number' ? data.totalCount : this.serverItems.length
                        }
                    }));
                    return Boolean(data.inWishlist);
                } catch (err) {
                    window.showUteToast('Không thể cập nhật Wishlist', err.message || 'Vui lòng thử lại sau.', 'bi-exclamation-triangle text-warning');
                    return this.has(idStr);
                } finally {
                    delete this.pendingIds[idStr];
                }
            }

            const items = this.getItems();
            const idx = items.findIndex(function (item) { return String(item.id) === idStr; });
            if (idx >= 0) {
                const removed = items.splice(idx, 1)[0];
                this.saveItems(items);
                window.showUteToast('Đã xóa khỏi Wishlist', (removed.name || 'Hạng phòng') + ' đã được gỡ khỏi danh sách lưu.', 'bi-heart text-warning');
                return false;
            } else {
                items.unshift({
                    id: room.id,
                    name: room.name || 'UTEHotel Room',
                    branch: room.branch || 'UTEHotel Collection',
                    price: room.price || '',
                    image: room.image || ''
                });
                this.saveItems(items);
                window.showUteToast('Đã lưu tạm vào Wishlist', room.name + ' (Đăng nhập để đồng bộ vào tài khoản).', 'bi-heart-fill text-danger');
                return true;
            }
        },
        removeById: function (roomId) {
            const idStr = String(roomId);
            if (this.canUseServerWishlist()) {
                const existing = (this.serverItems || []).find(function (item) { return String(item.id) === idStr; });
                return this.toggle(existing || { id: Number(roomId), name: 'Hạng phòng' });
            }
            if (this.isAuthenticated()) {
                return false;
            }
            const items = this.getItems().filter(function (item) { return String(item.id) !== idStr; });
            this.saveItems(items);
        },
        renderUI: function () {
            const items = this.getItems();
            const badge = document.getElementById('navWishlistBadge');
            const navIcon = document.getElementById('navWishlistIcon');
            if (badge) {
                badge.textContent = items.length;
                if (items.length > 0) {
                    badge.classList.remove('d-none');
                } else {
                    badge.classList.add('d-none');
                }
            }
            if (navIcon) {
                navIcon.className = items.length > 0 ? 'bi bi-heart-fill text-danger' : 'bi bi-heart';
            }

            // Sync all wishlist buttons on page
            document.querySelectorAll('[data-wishlist-id]').forEach(function (btn) {
                const rid = btn.getAttribute('data-wishlist-id');
                const active = items.some(function (i) { return String(i.id) === String(rid); });
                const icon = btn.querySelector('i');
                if (btn.classList.contains('btn-card-icon')) {
                    btn.classList.toggle('is-wishlisted', active);
                }
                if (icon) {
                    icon.className = active ? 'bi bi-heart-fill text-danger' : 'bi bi-heart';
                }
            });

            // Populate Offcanvas Drawer
            const drawer = document.getElementById('wishlistDrawerItems');
            if (!drawer) return;

            if (items.length === 0) {
                drawer.innerHTML =
                    '<div class="text-center py-5 text-muted">' +
                        '<i class="bi bi-heart fs-1 d-block mb-2" style="color: var(--ute-bronze);"></i>' +
                        '<div class="font-serif fs-5 text-dark mb-1">' + (isEnLocale() ? 'No saved rooms yet' : 'Chưa có phòng yêu thích') + '</div>' +
                        '<p class="small mb-0">' + (isEnLocale() ? 'Click the heart icon on any room or villa to save and compare.' : 'Nhấn biểu tượng trái tim trên bất kỳ hạng phòng hoặc biệt thự nào để lưu so sánh.') + '</p>' +
                    '</div>';
                return;
            }

            drawer.innerHTML = items.map(function (item) {
                const safeId = escapeWishlistHtml(item.id);
                const safeName = escapeWishlistHtml(item.name);
                const safeBranch = escapeWishlistHtml(item.branch);
                const safePrice = escapeWishlistHtml(item.price);
                const safeImg = escapeWishlistHtml(item.image || 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=300&q=80');
                return (
                    '<div class="ute-card p-2 mb-3 d-flex gap-3 align-items-center">' +
                        '<img src="' + safeImg + '" ' +
                             'style="width: 78px; height: 68px; object-fit: cover; border-radius: 2px;" alt="Room">' +
                        '<div class="flex-grow-1 min-w-0">' +
                            '<div class="text-muted" style="font-size: 0.7rem;">' + safeBranch + '</div>' +
                            '<a href="/rooms/' + safeId + '" class="font-serif text-dark text-decoration-none fw-semibold d-block text-truncate">' + safeName + '</a>' +
                            '<div class="small fw-bold" style="color: var(--ute-forest);">' + safePrice + '</div>' +
                        '</div>' +
                        '<button type="button" class="btn btn-sm text-muted" onclick="window.UteWishlist.removeById(\'' + safeId + '\')" title="Xóa">' +
                            '<i class="bi bi-x-lg"></i>' +
                        '</button>' +
                    '</div>'
                );
            }).join('');
        }
    };

    // 2B. Global Booked Rooms Manager (Phòng Đã Đặt Chờ Thanh Toán 1 Lần)
    const LEGACY_BOOKED_STORAGE_KEY = 'utehotel_booked_codes_v1';
    const AUTH_USER_TRACK_KEY = 'utehotel_last_auth_user_v1';

    function resolveCurrentAuthUser() {
        const raw = document.body ? document.body.getAttribute('data-auth-user') : null;
        return (raw && raw.trim()) ? raw.trim() : 'guest';
    }

    function getScopedBookedStorageKey() {
        return LEGACY_BOOKED_STORAGE_KEY + '_' + resolveCurrentAuthUser();
    }

    function syncAuthUserTransition() {
        try {
            localStorage.removeItem(LEGACY_BOOKED_STORAGE_KEY);
            const currentUser = resolveCurrentAuthUser();
            const previousUser = localStorage.getItem(AUTH_USER_TRACK_KEY);
            if (previousUser !== currentUser) {
                localStorage.setItem(AUTH_USER_TRACK_KEY, currentUser);
                if (currentUser === 'guest') {
                    localStorage.removeItem(LEGACY_BOOKED_STORAGE_KEY + '_guest');
                }
            }
        } catch (e) {}
    }

    function escapeHtml(text) {
        if (text == null) return '';
        return String(text)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;');
    }

    function formatIsoToVn(isoStr) {
        if (!isoStr || !isoStr.includes('-')) return isoStr || '';
        const parts = isoStr.split('-');
        return parts[2] + '-' + parts[1] + '-' + parts[0];
    }

    function formatMoneyVnd(val) {
        const num = Math.round(Number(val) || 0);
        return num.toLocaleString('en-US') + ' đ';
    }

    window.UteBookedRooms = {
        summary: { items: [], bookingCodes: [], roomCount: 0, totalAmount: 0, totalDeposit: 0 },

        getCodes: function () {
            try {
                const raw = localStorage.getItem(getScopedBookedStorageKey());
                const parsed = raw ? JSON.parse(raw) : [];
                return Array.isArray(parsed) ? parsed : [];
            } catch (e) {
                return [];
            }
        },

        setCodes: function (codes) {
            try {
                const unique = Array.from(new Set((codes || []).filter(Boolean)));
                localStorage.setItem(getScopedBookedStorageKey(), JSON.stringify(unique));
            } catch (e) {}
        },

        setSummaryFromBooking: function (bookingDto) {
            if (!bookingDto) return;
            const codes = bookingDto.allSessionBookingCodes && bookingDto.allSessionBookingCodes.length > 0
                ? bookingDto.allSessionBookingCodes
                : (bookingDto.bookingCode ? [bookingDto.bookingCode] : []);
            const items = bookingDto.allSessionItems && bookingDto.allSessionItems.length > 0
                ? bookingDto.allSessionItems
                : (bookingDto.bookedItems || []);
            this.setCodes(codes);
            this.summary = {
                items: items,
                bookingCodes: codes,
                roomCount: items.length,
                totalAmount: bookingDto.combinedTotalAmount != null ? bookingDto.combinedTotalAmount : bookingDto.totalAmount,
                totalDeposit: bookingDto.combinedDepositAmount != null ? bookingDto.combinedDepositAmount : bookingDto.depositAmount
            };
            this.renderUI();
        },

        getPaymentUrl: function () {
            const codes = this.summary.bookingCodes && this.summary.bookingCodes.length > 0
                ? this.summary.bookingCodes
                : this.getCodes();
            if (!codes || codes.length === 0) return '/rooms';
            const primary = codes[0];
            if (codes.length === 1) {
                return '/booking/payment?bookingCode=' + encodeURIComponent(primary);
            }
            return '/booking/payment?bookingCode=' + encodeURIComponent(primary)
                + '&bookingCodes=' + encodeURIComponent(codes.join(','));
        },

        getReviewUrl: function () {
            const items = (this.summary && Array.isArray(this.summary.items)) ? this.summary.items : [];
            if (items.length === 0) {
                return '/booking/checkout?view=review';
            }
            const lastItem = items[items.length - 1];
            const params = new URLSearchParams();
            if (lastItem.branchId != null) params.set('branchId', lastItem.branchId);
            if (lastItem.roomTypeId != null) params.set('roomTypeId', lastItem.roomTypeId);
            if (lastItem.checkInDate) params.set('checkIn', lastItem.checkInDate);
            if (lastItem.checkOutDate) params.set('checkOut', lastItem.checkOutDate);
            if (lastItem.numGuests != null) params.set('numGuests', lastItem.numGuests);
            params.set('view', 'review');
            return '/booking/checkout?' + params.toString();
        },

        refreshFromServer: async function () {
            try {
                const codes = this.getCodes();
                const params = new URLSearchParams();
                codes.forEach(function (c) { params.append('codes', c); });
                const url = '/api/bookings/session-items' + (params.toString() ? '?' + params.toString() : '');
                const res = await fetch(url);
                if (!res.ok) return this.summary;
                const body = await res.json();
                if (body && body.success && body.data) {
                    this.summary = body.data;
                    this.setCodes(body.data.bookingCodes || []);
                    this.renderUI();
                    document.dispatchEvent(new CustomEvent('ute:booked-rooms-updated', { detail: this.summary }));
                }
            } catch (e) {}
            return this.summary;
        },

        removeItem: async function (bookingCode, detailId) {
            try {
                const codes = this.getCodes();
                const params = new URLSearchParams();
                codes.forEach(function (c) { params.append('codes', c); });
                const url = '/api/bookings/' + encodeURIComponent(bookingCode) + '/items/' + encodeURIComponent(detailId)
                    + (params.toString() ? '?' + params.toString() : '');
                const res = await fetch(url, { method: 'DELETE' });
                const body = await res.json();
                if (res.ok && body.success && body.data) {
                    this.summary = body.data;
                    this.setCodes(body.data.bookingCodes || []);
                    this.renderUI();
                    document.dispatchEvent(new CustomEvent('ute:booked-rooms-updated', { detail: this.summary }));
                    window.showUteToast(
                        isEnLocale() ? 'Itinerary Updated' : 'Đã cập nhật lịch trình',
                        isEnLocale() ? 'Room removed from your pending itinerary.' : 'Phòng đã được bỏ khỏi danh sách chờ xác nhận.',
                        'bi-info-circle text-warning'
                    );
                }
            } catch (e) {}
        },

        renderUI: function () {
            const items = (this.summary && this.summary.items) ? this.summary.items : [];
            const badge = document.getElementById('navBookedBadge');
            const navIcon = document.getElementById('navBookedIcon');
            if (badge) {
                badge.textContent = items.length;
                badge.classList.toggle('d-none', items.length === 0);
            }
            if (navIcon) {
                navIcon.className = items.length > 0 ? 'bi bi-calendar2-check-fill' : 'bi bi-calendar2-check';
                navIcon.style.color = items.length > 0 ? 'var(--ute-forest)' : '';
            }

            const drawer = document.getElementById('bookedDrawerItems');
            const footer = document.getElementById('bookedDrawerFooter');
            if (!drawer) return;

            if (items.length === 0) {
                if (footer) footer.classList.add('d-none');
                drawer.innerHTML =
                    '<div class="text-center py-5 text-muted">' +
                        '<i class="bi bi-calendar2-check fs-1 d-block mb-2" style="color: var(--ute-bronze);"></i>' +
                        '<div class="font-serif fs-5 text-dark mb-1">' + (isEnLocale() ? 'No pending rooms yet' : 'Chưa có phòng đang chờ xác nhận') + '</div>' +
                        '<p class="small mb-3">' + (isEnLocale() ? 'After submitting booking details, pending rooms appear here. Completed bookings are in My Bookings.' : 'Sau khi bạn điền thông tin ở bước đặt phòng, các phòng chờ xác nhận sẽ hiển thị tại đây. Các đơn đã hoàn tất nằm trong mục Đơn đã đặt.') + '</p>' +
                        '<div class="d-grid gap-2 px-3">' +
                            '<a href="/booking/my-bookings" class="btn btn-ute-forest btn-sm">' + (isEnLocale() ? 'View My Bookings' : 'Xem đơn đã đặt') + '</a>' +
                            '<a href="/rooms" class="btn btn-ute-outline btn-sm">' + (isEnLocale() ? 'Search Available Rooms' : 'Tìm phòng trống ngay') + '</a>' +
                        '</div>' +
                    '</div>';
                return;
            }

            drawer.innerHTML = items.map(function (item) {
                const nightUnit = isEnLocale() ? (item.totalNights === 1 ? 'night' : 'nights') : 'đêm';
                const dateLabel = formatIsoToVn(item.checkInDate) + ' - ' + formatIsoToVn(item.checkOutDate) + ' (' + item.totalNights + ' ' + nightUnit + ')';
                return (
                    '<div class="ute-card p-2 mb-3">' +
                        '<div class="d-flex gap-3 align-items-start">' +
                            '<img src="' + escapeHtml(item.imageUrl || 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=300&q=80') + '" ' +
                                 'style="width: 78px; height: 74px; object-fit: cover; border-radius: 2px;" alt="Room">' +
                            '<div class="flex-grow-1 min-w-0">' +
                                '<div class="d-flex justify-content-between align-items-start gap-1">' +
                                    '<span class="ute-member-badge" style="font-size: 0.64rem; padding: 0.15rem 0.45rem;">' + (isEnLocale() ? 'Room ' : 'Phòng ') + escapeHtml(item.roomNumber) + '</span>' +
                                    '<button type="button" class="btn btn-sm p-0 text-muted" onclick="window.UteBookedRooms.removeItem(\'' + escapeHtml(item.bookingCode) + '\',' + item.detailId + ')" title="' + (isEnLocale() ? 'Remove this room' : 'Bỏ phòng này') + '">' +
                                        '<i class="bi bi-x-lg"></i>' +
                                    '</button>' +
                                '</div>' +
                                '<div class="font-serif text-dark fw-semibold text-truncate mt-1">' + escapeHtml(txRoomNameLocale(item.roomTypeName)) + '</div>' +
                                '<div class="text-muted" style="font-size: 0.72rem;">' + escapeHtml(txBranchNameLocale(item.branchName)) + '</div>' +
                                '<div class="text-secondary" style="font-size: 0.72rem;">' + dateLabel + '</div>' +
                                '<div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-1 pt-1 border-top" style="font-size: 0.76rem;">' +
                                    '<span class="text-muted">' + (isEnLocale() ? 'Code: ' : 'Mã: ') + '<strong>' + escapeHtml(item.bookingCode) + '</strong></span>' +
                                    '<strong style="color: var(--ute-forest);">' + (isEnLocale() ? 'Advance deposit: ' : 'Trả trước: ') + formatMoneyVnd(item.lineDeposit) + '</strong>' +
                                '</div>' +
                            '</div>' +
                        '</div>' +
                    '</div>'
                );
            }).join('');

            if (footer) {
                footer.classList.remove('d-none');
                const totalEl = document.getElementById('bookedDrawerTotalAmount');
                const depositEl = document.getElementById('bookedDrawerDepositAmount');
                const payAllBtn = document.getElementById('bookedDrawerPayAllBtn');
                const reviewBtn = document.getElementById('bookedDrawerReviewBtn');
                if (totalEl) totalEl.textContent = formatMoneyVnd(this.summary.totalAmount);
                if (depositEl) depositEl.textContent = formatMoneyVnd(this.summary.totalDeposit);
                if (payAllBtn) payAllBtn.href = this.getPaymentUrl();
                if (reviewBtn) reviewBtn.href = this.getReviewUrl();
            }
        }
    };

    // 3. Initialize Flatpickr and Date Sync on Forms
    function initDatePickers(root) {
        const scope = root || document;
        const checkInInputs = scope.querySelectorAll('input[name="checkIn"]');

        checkInInputs.forEach(function (checkInInput) {
            const form = checkInInput.closest('form');
            if (!form) return;
            const checkOutInput = form.querySelector('input[name="checkOut"]');
            if (!checkOutInput) return;

            function syncMinCheckOut() {
                if (checkInInput.value) {
                    const parts = checkInInput.value.split('-');
                    let nextDayIso = checkInInput.value;
                    if (parts.length === 3) {
                        const localNext = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]) + 1);
                        const yyyy = localNext.getFullYear();
                        const mm = String(localNext.getMonth() + 1).padStart(2, '0');
                        const dd = String(localNext.getDate()).padStart(2, '0');
                        nextDayIso = yyyy + '-' + mm + '-' + dd;
                    }
                    checkOutInput.min = nextDayIso;
                    if (checkOutInput.value && checkOutInput.value <= checkInInput.value) {
                        checkOutInput.value = nextDayIso;
                        if (checkOutInput._flatpickr) {
                            checkOutInput._flatpickr.setDate(nextDayIso, true);
                        }
                    }
                    if (checkOutInput._flatpickr) {
                        checkOutInput._flatpickr.set('minDate', nextDayIso);
                    }
                }
                updateNightsBadge(form, checkInInput.value, checkOutInput.value);
            }

            checkInInput.addEventListener('change', syncMinCheckOut);
            checkOutInput.addEventListener('change', function () {
                updateNightsBadge(form, checkInInput.value, checkOutInput.value);
            });

            if (typeof flatpickr !== 'undefined' && !checkInInput._flatpickr) {
                const minIn = checkInInput.getAttribute('min') || 'today';
                flatpickr(checkInInput, {
                    dateFormat: 'Y-m-d',
                    altInput: true,
                    altFormat: 'd-m-Y',
                    altInputClass: checkInInput.className || 'form-control',
                    minDate: minIn,
                    disableMobile: true,
                    onChange: function () {
                        syncMinCheckOut();
                        checkInInput.dispatchEvent(new Event('change'));
                    }
                });
                flatpickr(checkOutInput, {
                    dateFormat: 'Y-m-d',
                    altInput: true,
                    altFormat: 'd-m-Y',
                    altInputClass: checkOutInput.className || 'form-control',
                    minDate: checkOutInput.getAttribute('min') || 'today',
                    disableMobile: true,
                    onChange: function () {
                        updateNightsBadge(form, checkInInput.value, checkOutInput.value);
                        checkOutInput.dispatchEvent(new Event('change'));
                    }
                });
            }

            syncMinCheckOut();
        });
    }

    function updateNightsBadge(form, checkInVal, checkOutVal) {
        const badge = form.querySelector('[data-nights-badge]');
        if (!badge || !checkInVal || !checkOutVal) return;
        const d1 = new Date(checkInVal);
        const d2 = new Date(checkOutVal);
        const nights = Math.max(1, Math.round((d2 - d1) / (1000 * 60 * 60 * 24)));
        badge.textContent = nights + ' ' + (isEnLocale() ? (nights === 1 ? 'night' : 'nights') : 'đêm');
    }

    // 4. Bind Wishlist Button Clicks
    function bindWishlistButtons(root) {
        const scope = root || document;
        scope.querySelectorAll('[data-wishlist-id]').forEach(function (btn) {
            if (btn.dataset.wishlistBound === 'true') return;
            btn.dataset.wishlistBound = 'true';
            btn.addEventListener('click', function (e) {
                e.preventDefault();
                e.stopPropagation();
                window.UteWishlist.toggle({
                    id: btn.getAttribute('data-wishlist-id'),
                    name: btn.getAttribute('data-room-name') || 'UTEHotel Room',
                    branch: btn.getAttribute('data-room-branch') || 'UTEHotel Collection',
                    price: btn.getAttribute('data-room-price') || '',
                    image: btn.getAttribute('data-room-image') || ''
                });
            });
        });
    }

    // 5. Scroll Reveal Observer
    function initScrollReveal(root) {
        const scope = root || document;
        const revealItems = scope.querySelectorAll('.ute-reveal');
        if (revealItems.length > 0 && 'IntersectionObserver' in window) {
            const observer = new IntersectionObserver(function (entries) {
                entries.forEach(function (entry) {
                    if (entry.isIntersecting) {
                        entry.target.classList.add('is-visible');
                        observer.unobserve(entry.target);
                    }
                });
            }, { threshold: 0.1 });
            revealItems.forEach(function (el) { observer.observe(el); });
        } else {
            revealItems.forEach(function (el) { el.classList.add('is-visible'); });
        }
    }

    // 5. Personal Real-Time Booking Notifications (/user/queue/notifications - UC-10)
    window.UteNotifications = {
        maxItems: 20,
        subscription: null,

        getStorageKey: function () {
            return 'utehotel_notifications_v1_' + resolveCurrentAuthUser();
        },
        getDismissedKey: function () {
            return 'utehotel_notifications_dismissed_v1_' + resolveCurrentAuthUser();
        },
        readDismissedIds: function () {
            if (resolveCurrentAuthUser() === 'guest') return [];
            try {
                const raw = localStorage.getItem(this.getDismissedKey());
                const parsed = raw ? JSON.parse(raw) : [];
                return Array.isArray(parsed) ? parsed : [];
            } catch (e) {
                return [];
            }
        },
        writeDismissedIds: function (ids) {
            if (resolveCurrentAuthUser() === 'guest') return;
            try {
                localStorage.setItem(this.getDismissedKey(), JSON.stringify((ids || []).slice(0, 50)));
            } catch (e) {}
        },
        readItems: function () {
            if (resolveCurrentAuthUser() === 'guest') return [];
            try {
                const raw = localStorage.getItem(this.getStorageKey());
                const parsed = raw ? JSON.parse(raw) : [];
                return Array.isArray(parsed) ? parsed : [];
            } catch (e) {
                return [];
            }
        },
        writeItems: function (items) {
            if (resolveCurrentAuthUser() === 'guest') return;
            try {
                localStorage.setItem(this.getStorageKey(), JSON.stringify((items || []).slice(0, this.maxItems)));
            } catch (e) {}
        },
        resolveSafeUrl: function (rawUrl) {
            if (typeof rawUrl === 'string' && rawUrl.startsWith('/') && !rawUrl.startsWith('//')) {
                return rawUrl;
            }
            return '/customer/bookings';
        },
        resolveIconMeta: function (eventType) {
            switch (eventType) {
                case 'BOOKING_CONFIRMED':
                    return { toastIcon: 'bi-check-circle-fill text-success', listIcon: 'bi-check-circle-fill text-success' };
                case 'BOOKING_CHECKED_IN':
                    return { toastIcon: 'bi-door-open-fill text-info', listIcon: 'bi-door-open-fill text-primary' };
                case 'BOOKING_CHECKED_OUT':
                    return { toastIcon: 'bi-stars text-warning', listIcon: 'bi-stars text-warning' };
                case 'BOOKING_CANCELLED':
                    return { toastIcon: 'bi-x-circle-fill text-danger', listIcon: 'bi-x-circle-fill text-danger' };
                case 'ROOM_NEEDS_CLEANING':
                    return { toastIcon: 'bi-brush-fill text-warning', listIcon: 'bi-brush-fill text-warning' };
                default:
                    return { toastIcon: 'bi-bell-fill text-warning', listIcon: 'bi-bell-fill text-secondary' };
            }
        },
        translateNotification: function (title, message) {
            if (!isEnLocale()) {
                return { title: title || '', message: message || '' };
            }
            const titleMap = {
                'Đặt phòng đã xác nhận': 'Booking Confirmed',
                'Đơn đặt phòng đã hủy': 'Booking Cancelled',
                'Nhận phòng thành công': 'Checked In',
                'Hoàn tất trả phòng': 'Check-out Completed'
            };
            let t = titleMap[title] || title || '';
            t = t.replace(/^Phòng (.+) cần dọn dẹp$/, 'Room $1 Needs Cleaning');
            let m = message || '';
            m = m.replace(
                /^Đơn (\S+) đã thanh toán trước thành công và sẵn sàng đón tiếp\.$/,
                'Booking $1 advance payment succeeded and is ready for your stay.'
            );
            m = m.replace(
                /^Đơn (\S+) đã được hủy\. Khoản trả trước ([0-9.,]+) đ đủ điều kiện hoàn 100%\.$/,
                'Booking $1 has been cancelled. Advance payment of $2 VND is eligible for a 100% refund.'
            );
            m = m.replace(
                /^Đơn (\S+) đã hủy theo yêu cầu\.$/,
                'Booking $1 has been cancelled per request.'
            );
            m = m.replace(
                /^Lựa chọn đặt phòng (\S+) đã được hủy thành công\.$/,
                'Room selection $1 has been cancelled successfully.'
            );
            m = m.replace(
                /^Quý khách đã nhận phòng cho đơn (\S+)\. Chúc quý khách kỳ nghỉ trọn vẹn!$/,
                'You are checked in for booking $1. Enjoy a wonderful stay!'
            );
            m = m.replace(
                /^Đơn (\S+) đã hoàn tất thanh toán\. Kính mời quý khách gửi đánh giá trải nghiệm!$/,
                'Booking $1 has been settled. We invite you to share a review of your stay!'
            );
            m = m.replace(
                /^(.+) \(Tầng (\d+)\) đang chờ buồng phòng xử lý\.$/,
                '$1 (Floor $2) is awaiting housekeeping.'
            );
            return { title: t, message: m };
        },
        handleIncoming: function (payload) {
            if (!payload || resolveCurrentAuthUser() === 'guest') return;
            const entryId = payload.notificationId || (String(Date.now()) + '_' + Math.random().toString(36).slice(2, 7));
            const entry = {
                id: entryId,
                eventType: payload.eventType || 'BOOKING_EVENT',
                title: payload.title || (isEnLocale() ? 'Notification from UTEHotel' : 'Thông báo từ UTEHotel'),
                message: payload.message || '',
                bookingCode: payload.bookingCode || '',
                targetUrl: this.resolveSafeUrl(payload.targetUrl),
                timestamp: payload.timestamp || new Date().toISOString(),
                read: false
            };
            const dismissed = this.readDismissedIds().filter(function (id) { return id !== entryId; });
            this.writeDismissedIds(dismissed);
            const items = this.readItems().filter(function (it) { return it.id !== entryId; });
            items.unshift(entry);
            this.writeItems(items);
            this.renderUI();

            const translated = this.translateNotification(entry.title, entry.message);
            const iconMeta = this.resolveIconMeta(entry.eventType);
            window.showUteToast(
                escapeWishlistHtml(translated.title),
                escapeWishlistHtml(translated.message),
                iconMeta.toastIcon
            );
        },
        markAllRead: function () {
            const items = this.readItems().map(function (it) {
                it.read = true;
                return it;
            });
            this.writeItems(items);
            this.renderUI();
        },
        clearAll: function () {
            const cleaningIds = this.readItems()
                .map(function (it) { return it.id; })
                .filter(function (id) { return typeof id === 'string' && id.indexOf('cleaning_') === 0; });
            if (cleaningIds.length > 0) {
                const merged = Array.from(new Set(this.readDismissedIds().concat(cleaningIds)));
                this.writeDismissedIds(merged);
            }
            this.writeItems([]);
            this.renderUI();
        },
        refreshHousekeepingNotifications: function () {
            if (document.body.getAttribute('data-is-housekeeper') !== 'true') return;
            const self = this;
            fetch('/housekeeping/notifications', { credentials: 'same-origin', cache: 'no-store' })
                .then(function (resp) { return resp.ok ? resp.json() : []; })
                .then(function (serverAlerts) {
                    if (!Array.isArray(serverAlerts)) return;
                    const activeIds = new Set(serverAlerts.map(function (a) { return a.notificationId; }).filter(Boolean));
                    const nextDismissed = self.readDismissedIds().filter(function (id) { return activeIds.has(id); });
                    self.writeDismissedIds(nextDismissed);
                    const dismissedSet = new Set(nextDismissed);

                    const existing = self.readItems().filter(function (it) {
                        return !(typeof it.id === 'string' && it.id.indexOf('cleaning_') === 0 && !activeIds.has(it.id));
                    });
                    const existingMap = new Map(existing.map(function (it) { return [it.id, it]; }));
                    const added = [];
                    serverAlerts.forEach(function (payload) {
                        const nid = payload.notificationId;
                        if (!nid || dismissedSet.has(nid) || existingMap.has(nid)) return;
                        added.push({
                            id: nid,
                            eventType: payload.eventType || 'ROOM_NEEDS_CLEANING',
                            title: payload.title || '',
                            message: payload.message || '',
                            bookingCode: '',
                            targetUrl: self.resolveSafeUrl(payload.targetUrl),
                            timestamp: payload.timestamp || '',
                            read: false
                        });
                    });
                    if (added.length > 0 || existing.length !== self.readItems().length) {
                        self.writeItems(added.concat(existing));
                        self.renderUI();
                    }
                })
                .catch(function () {});
        },
        formatTimestamp: function (isoStr) {
            if (!isoStr) return '';
            const d = new Date(isoStr);
            if (Number.isNaN(d.getTime())) return '';
            return d.toLocaleString(isEnLocale() ? 'en-GB' : 'vi-VN', {
                day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit'
            });
        },
        renderUI: function () {
            const badge = document.getElementById('navNotificationBadge');
            const icon = document.getElementById('navNotificationIcon');
            const listEl = document.getElementById('navNotificationList');
            const items = this.readItems();
            const unreadCount = items.filter(function (it) { return !it.read; }).length;

            if (badge) {
                badge.textContent = unreadCount > 99 ? '99+' : String(unreadCount);
                badge.classList.toggle('d-none', unreadCount === 0);
            }
            if (icon) {
                icon.className = unreadCount > 0 ? 'bi bi-bell-fill text-warning' : 'bi bi-bell';
            }
            if (!listEl) return;

            if (items.length === 0) {
                listEl.innerHTML = '<div class="px-3 py-4 text-center small text-muted">' + (isEnLocale() ? 'No new notifications yet.' : 'Chưa có thông báo mới.') + '</div>';
                return;
            }

            const self = this;
            listEl.innerHTML = items.map(function (it) {
                const iconMeta = self.resolveIconMeta(it.eventType);
                const bgStyle = it.read ? '' : 'background-color: #FAF6EE;';
                const safeHref = escapeWishlistHtml(self.resolveSafeUrl(it.targetUrl));
                const timeText = self.formatTimestamp(it.timestamp);
                const translated = self.translateNotification(it.title, it.message);
                return '<a href="' + safeHref + '" class="d-block px-3 py-2 border-bottom text-decoration-none notification-dropdown-item" ' +
                       'style="' + bgStyle + ' border-color: var(--ute-border) !important;" data-notif-id="' + escapeWishlistHtml(it.id) + '">' +
                           '<div class="d-flex align-items-start gap-2">' +
                               '<i class="bi ' + iconMeta.listIcon + ' mt-1"></i>' +
                               '<div class="flex-grow-1 small">' +
                                   '<div class="fw-semibold text-dark">' + escapeWishlistHtml(translated.title) + '</div>' +
                                   '<div class="text-secondary" style="font-size: 0.78rem; line-height: 1.4;">' + escapeWishlistHtml(translated.message) + '</div>' +
                                   (timeText ? ('<div class="text-muted mt-1" style="font-size: 0.7rem;">' + escapeWishlistHtml(timeText) + '</div>') : '') +
                               '</div>' +
                           '</div>' +
                       '</a>';
            }).join('');

            listEl.querySelectorAll('.notification-dropdown-item').forEach(function (link) {
                link.addEventListener('click', function () {
                    const id = link.getAttribute('data-notif-id');
                    const updated = self.readItems().map(function (it) {
                        if (it.id === id) it.read = true;
                        return it;
                    });
                    self.writeItems(updated);
                });
            });
        },
        init: function () {
            if (resolveCurrentAuthUser() === 'guest') return;
            this.renderUI();
            this.refreshHousekeepingNotifications();

            const self = this;
            const markReadBtn = document.getElementById('navNotificationMarkReadBtn');
            const clearBtn = document.getElementById('navNotificationClearBtn');
            if (markReadBtn) {
                markReadBtn.addEventListener('click', function (e) {
                    e.stopPropagation();
                    self.markAllRead();
                });
            }
            if (clearBtn) {
                clearBtn.addEventListener('click', function (e) {
                    e.stopPropagation();
                    self.clearAll();
                });
            }

            if (typeof HotelWebSocket !== 'undefined' && typeof HotelWebSocket.connect === 'function') {
                HotelWebSocket.connect(function () {
                    if (!self.subscription && typeof HotelWebSocket.subscribeUserNotifications === 'function') {
                        self.subscription = HotelWebSocket.subscribeUserNotifications(function (payload) {
                            self.handleIncoming(payload);
                        });
                    }
                });
            }
        }
    };

    document.addEventListener('DOMContentLoaded', function () {
        syncAuthUserTransition();
        document.querySelectorAll('[data-lang-switch]').forEach(function (link) {
            link.addEventListener('click', function (e) {
                const targetLang = link.getAttribute('data-lang-switch');
                if (!targetLang) return;
                e.preventDefault();
                const currentUrl = new URL(window.location.href);
                currentUrl.searchParams.set('lang', targetLang);
                window.location.href = currentUrl.toString();
            });
        });
        document.querySelectorAll('form[action$="/logout"]').forEach(function (logoutForm) {
            logoutForm.addEventListener('submit', function () {
                try {
                    localStorage.removeItem(LEGACY_BOOKED_STORAGE_KEY + '_guest');
                    localStorage.removeItem(LEGACY_BOOKED_STORAGE_KEY);
                } catch (e) {}
            });
        });
        initDatePickers(document);
        bindWishlistButtons(document);
        initScrollReveal(document);
        window.UteWishlist.renderUI();
        window.UteWishlist.refreshFromServer();
        window.UteBookedRooms.renderUI();
        window.UteBookedRooms.refreshFromServer();
        window.UteNotifications.init();

        const reviewDrawerBtn = document.getElementById('bookedDrawerReviewBtn');
        if (reviewDrawerBtn) {
            reviewDrawerBtn.addEventListener('click', function (e) {
                if (window.location.pathname === '/booking/checkout'
                    && window.UteBookedRooms
                    && window.UteBookedRooms.summary
                    && Array.isArray(window.UteBookedRooms.summary.items)
                    && window.UteBookedRooms.summary.items.length > 0) {
                    e.preventDefault();
                    const offcanvasEl = document.getElementById('bookedRoomsOffcanvas');
                    if (offcanvasEl && typeof bootstrap !== 'undefined') {
                        const instance = bootstrap.Offcanvas.getInstance(offcanvasEl);
                        if (instance) instance.hide();
                    }
                    document.dispatchEvent(new CustomEvent('ute:open-booking-review', {
                        detail: window.UteBookedRooms.summary
                    }));
                }
            });
        }

        // Sticky Navbar shadow on scroll
        const navbar = document.querySelector('.ute-navbar');
        if (navbar) {
            window.addEventListener('scroll', function () {
                navbar.classList.toggle('is-scrolled', window.scrollY > 16);
            }, { passive: true });
        }

        // Newsletter subscription AJAX (PUB06)
        const newsletterForm = document.getElementById('newsletterForm');
        const newsletterFeedback = document.getElementById('newsletterFeedback');
        if (newsletterForm && newsletterFeedback) {
            newsletterForm.addEventListener('submit', function (e) {
                e.preventDefault();
                const emailInput = document.getElementById('newsletterEmail');
                const email = emailInput ? emailInput.value.trim() : '';

                fetch('/api/public/newsletter/subscribe', {
                    method: 'POST',
                    headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ email: email })
                })
                    .then(function (res) { return res.json(); })
                    .then(function (body) {
                        newsletterFeedback.classList.remove('d-none', 'text-danger', 'text-warning', 'text-success');
                        if (body.success) {
                            newsletterFeedback.classList.add('text-warning');
                            newsletterFeedback.innerHTML = '<i class="bi bi-check-circle-fill me-1"></i>' + body.message;
                            window.showUteToast(isEnLocale() ? 'Newsletter Subscribed' : 'Đăng ký bản tin thành công', body.message, 'bi-envelope-check-fill text-warning');
                            newsletterForm.reset();
                        } else {
                            newsletterFeedback.classList.add('text-danger');
                            const errMsg = (body.errors && body.errors.length > 0) ? body.errors[0].message : body.message;
                            newsletterFeedback.innerHTML = '<i class="bi bi-exclamation-triangle-fill me-1"></i>' + errMsg;
                        }
                    })
                    .catch(function () {
                        newsletterFeedback.classList.remove('d-none');
                        newsletterFeedback.classList.add('text-danger');
                        newsletterFeedback.textContent = isEnLocale() ? 'Unable to connect to the server. Please try again later.' : 'Không thể kết nối máy chủ, vui lòng thử lại sau.';
                    });
            });
        }

        // Six Senses Inspired Sensory Experience Tab Switcher
        const expButtons = document.querySelectorAll('.experience-tab-btn');
        const expImg = document.getElementById('expDisplayImg');
        const expKicker = document.getElementById('expDisplayKicker');
        const expTitle = document.getElementById('expDisplayTitle');
        const expDesc = document.getElementById('expDisplayDesc');
        const expHighlight = document.getElementById('expDisplayHighlight');
        const expBranchesLink = document.getElementById('expDisplayBranchesLink');
        const expParticipatingBranches = document.getElementById('expParticipatingBranches');

        function renderExperienceBranchChips(expKey) {
            if (!expParticipatingBranches) return;
            const map = window.__UTE_EXPERIENCE_BRANCHES__ || {};
            const items = Array.isArray(map[expKey]) ? map[expKey] : [];
            const frag = document.createDocumentFragment();
            items.forEach(function (item) {
                const a = document.createElement('a');
                a.href = item.url || '/branches';
                a.className = 'badge text-decoration-none fw-normal px-2 py-1';
                a.style.backgroundColor = 'var(--ute-ivory)';
                a.style.color = 'var(--ute-forest)';
                a.style.border = '1px solid var(--ute-border)';

                const pinIcon = document.createElement('i');
                pinIcon.className = 'bi bi-geo-alt me-1';
                const label = document.createElement('span');
                label.textContent = item.branchName || '';
                const arrowIcon = document.createElement('i');
                arrowIcon.className = 'bi bi-arrow-up-right ms-1';

                a.appendChild(pinIcon);
                a.appendChild(label);
                a.appendChild(arrowIcon);
                frag.appendChild(a);
            });
            expParticipatingBranches.replaceChildren(frag);
        }

        if (expButtons.length > 0 && expImg && expTitle) {
            expButtons.forEach(function (btn) {
                btn.addEventListener('click', function () {
                    expButtons.forEach(function (b) { b.classList.remove('active'); });
                    btn.classList.add('active');

                    const expKey = btn.getAttribute('data-exp-key') || '';
                    const ctaHref = btn.getAttribute('data-cta-href');

                    expImg.style.opacity = '0.35';
                    setTimeout(function () {
                        expImg.src = btn.getAttribute('data-img') || expImg.src;
                        expKicker.textContent = btn.getAttribute('data-kicker') || '';
                        expTitle.textContent = btn.getAttribute('data-title') || '';
                        expDesc.textContent = btn.getAttribute('data-desc') || '';
                        expHighlight.textContent = btn.getAttribute('data-highlight') || '';
                        if (expBranchesLink && ctaHref) {
                            expBranchesLink.href = ctaHref;
                        }
                        if (expKey) {
                            renderExperienceBranchChips(expKey);
                        }
                        expImg.style.opacity = '1';
                    }, 140);
                });
            });
        }
    });

    // 6. HTMX Progress Bar and Re-initialization Hooks
    document.body.addEventListener('htmx:beforeRequest', function () {
        const loader = document.getElementById('htmx-progress-bar');
        if (loader) loader.classList.add('is-loading');
    });

    document.body.addEventListener('htmx:afterSettle', function (evt) {
        const loader = document.getElementById('htmx-progress-bar');
        if (loader) {
            loader.style.width = '100%';
            setTimeout(function () {
                loader.classList.remove('is-loading');
                loader.style.width = '0%';
            }, 220);
        }
        initDatePickers(evt.detail.elt);
        bindWishlistButtons(evt.detail.elt);
        initScrollReveal(evt.detail.elt);
        window.UteWishlist.renderUI();
    });
})();
