/**
 * UTEHotel Collection - Client JavaScript
 * Heuristic #5 (Error Prevention), Six Senses Sensory Experience Switcher and Calm Reveal
 */
document.addEventListener('DOMContentLoaded', function () {
    // 1. Date range validation on all checkIn / checkOut input pairs
    const checkInInputs = document.querySelectorAll('input[name="checkIn"]');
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
                }
            }
        }

        checkInInput.addEventListener('change', syncMinCheckOut);
        syncMinCheckOut();
    });

    // 2. Newsletter subscription AJAX (PUB06)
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

    // 3. Six Senses Inspired Sensory Experience Tab Switcher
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

    // 4. Calm Scroll Reveal Animation
    const revealItems = document.querySelectorAll('.ute-reveal');
    if (revealItems.length > 0 && 'IntersectionObserver' in window) {
        const observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add('is-visible');
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12 });

        revealItems.forEach(function (el) {
            observer.observe(el);
        });
    } else {
        revealItems.forEach(function (el) { el.classList.add('is-visible'); });
    }
});
