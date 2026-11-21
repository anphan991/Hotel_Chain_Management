/**
 * UTEHotel Collection - Interactive Frontend Stack
 * Includes: Flatpickr Range Sync, Wishlist LocalStorage + Offcanvas Drawer,
 * Toast Notifications, Six Senses Sensory Switcher, HTMX Lifecycle Hooks, Scroll Reveal
 */
(function () {
    const WISHLIST_STORAGE_KEY = 'utehotel_wishlist_v1';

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

    // 2. Global Wishlist Manager (Client Interactive Drawer + Badge)
    window.UteWishlist = {
        getItems: function () {
            try {
                const raw = localStorage.getItem(WISHLIST_STORAGE_KEY);
                return raw ? JSON.parse(raw) : [];
            } catch (e) {
                return [];
            }
        },
        saveItems: function (items) {
            try {
                localStorage.setItem(WISHLIST_STORAGE_KEY, JSON.stringify(items));
            } catch (e) {}
            this.renderUI();
        },
        has: function (roomId) {
            const idStr = String(roomId);
            return this.getItems().some(function (item) { return String(item.id) === idStr; });
        },
        toggle: function (room) {
            const items = this.getItems();
            const idStr = String(room.id);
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
                window.showUteToast('Đã lưu vào Wishlist', room.name + ' đã được lưu vào danh sách yêu thích.', 'bi-heart-fill text-danger');
                return true;
            }
        },
        removeById: function (roomId) {
            const idStr = String(roomId);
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
                navIcon.className = items.length > 0 ? 'bi bi-heart-fill text-danger me-1' : 'bi bi-heart me-1';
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
                        '<div class="font-serif fs-5 text-dark mb-1">Chưa có phòng yêu thích</div>' +
                        '<p class="small mb-0">Nhấn biểu tượng trái tim trên bất kỳ hạng phòng hoặc biệt thự nào để lưu so sánh.</p>' +
                    '</div>';
                return;
            }

            drawer.innerHTML = items.map(function (item) {
                return (
                    '<div class="ute-card p-2 mb-3 d-flex gap-3 align-items-center">' +
                        '<img src="' + (item.image || 'https://images.unsplash.com/photo-1611892440504-42a792e24d32?auto=format&fit=crop&w=300&q=80') + '" ' +
                             'style="width: 78px; height: 68px; object-fit: cover; border-radius: 2px;" alt="Room">' +
                        '<div class="flex-grow-1 min-w-0">' +
                            '<div class="text-muted" style="font-size: 0.7rem;">' + item.branch + '</div>' +
                            '<a href="/rooms/' + item.id + '" class="font-serif text-dark text-decoration-none fw-semibold d-block text-truncate">' + item.name + '</a>' +
                            '<div class="small fw-bold" style="color: var(--ute-forest);">' + item.price + '</div>' +
                        '</div>' +
                        '<button type="button" class="btn btn-sm text-muted" onclick="window.UteWishlist.removeById(\'' + item.id + '\')" title="Remove">' +
                            '<i class="bi bi-x-lg"></i>' +
                        '</button>' +
                    '</div>'
                );
            }).join('');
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
                    const inDate = new Date(checkInInput.value);
                    inDate.setDate(inDate.getDate() + 1);
                    const nextDayIso = inDate.toISOString().split('T')[0];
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
                    minDate: minIn,
                    disableMobile: true,
                    onChange: function () {
                        syncMinCheckOut();
                        checkInInput.dispatchEvent(new Event('change'));
                    }
                });
                flatpickr(checkOutInput, {
                    dateFormat: 'Y-m-d',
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
        badge.textContent = nights + ' Đêm';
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

    document.addEventListener('DOMContentLoaded', function () {
        initDatePickers(document);
        bindWishlistButtons(document);
        initScrollReveal(document);
        window.UteWishlist.renderUI();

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
                            window.showUteToast('Newsletter Subscribed', body.message, 'bi-envelope-check-fill text-warning');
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
                        newsletterFeedback.textContent = 'Không thể kết nối máy chủ, vui lòng thử lại sau.';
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

        if (expButtons.length > 0 && expImg && expTitle) {
            expButtons.forEach(function (btn) {
                btn.addEventListener('click', function () {
                    expButtons.forEach(function (b) { b.classList.remove('active'); });
                    btn.classList.add('active');

                    expImg.style.opacity = '0.35';
                    setTimeout(function () {
                        expImg.src = btn.getAttribute('data-img') || expImg.src;
                        expKicker.textContent = btn.getAttribute('data-kicker') || '';
                        expTitle.textContent = btn.getAttribute('data-title') || '';
                        expDesc.textContent = btn.getAttribute('data-desc') || '';
                        expHighlight.textContent = btn.getAttribute('data-highlight') || '';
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
