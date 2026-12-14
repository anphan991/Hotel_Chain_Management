document.addEventListener('DOMContentLoaded', () => {
    const branchId = document.body.dataset.receptionBranch;
    if (!branchId || typeof SockJS === 'undefined' || typeof Stomp === 'undefined') return;

    const stack = document.createElement('div');
    stack.className = 'reception-notice-stack';
    stack.setAttribute('aria-live', 'polite');
    document.body.append(stack);
    let audioContext;
    let client;
    let retryTimer;

    document.addEventListener('pointerdown', () => {
        if (!audioContext && (window.AudioContext || window.webkitAudioContext)) {
            audioContext = new (window.AudioContext || window.webkitAudioContext)();
        }
    }, { once: true });

    function sound() {
        if (!audioContext || audioContext.state !== 'running') return;
        const oscillator = audioContext.createOscillator();
        const gain = audioContext.createGain();
        oscillator.type = 'sine';
        oscillator.frequency.value = 740;
        gain.gain.setValueAtTime(0.035, audioContext.currentTime);
        gain.gain.exponentialRampToValueAtTime(0.001, audioContext.currentTime + 0.18);
        oscillator.connect(gain).connect(audioContext.destination);
        oscillator.start();
        oscillator.stop(audioContext.currentTime + 0.18);
    }

    function showNotice(data) {
        if (data.type !== 'ONLINE_BOOKING_CONFIRMED') return;
        const toast = document.createElement('div');
        toast.className = 'reception-notice';
        toast.setAttribute('role', 'status');
        const heading = document.createElement('strong');
        heading.textContent = 'Có đơn đặt phòng mới';
        const body = document.createElement('span');
        body.textContent = `${data.bookingCode || ''} · ${data.customerName || 'Khách hàng'}`;
        const link = document.createElement('a');
        link.href = '/reception/bookings?status=CONFIRMED';
        link.textContent = 'Xem danh sách đơn';
        toast.append(heading, body, link);
        stack.prepend(toast);
        window.setTimeout(() => toast.remove(), 8000);
        sound();
    }

    function connect() {
        client = Stomp.over(new SockJS('/ws'));
        client.debug = null;
        client.connect({}, () => {
            window.clearTimeout(retryTimer);
            client.subscribe(`/topic/branch/${branchId}/notifications`, message => {
                try { showNotice(JSON.parse(message.body)); } catch (error) { /* Ignore malformed event. */ }
            });
        }, () => {
            window.clearTimeout(retryTimer);
            retryTimer = window.setTimeout(connect, 3000);
        });
    }
    connect();
    window.addEventListener('beforeunload', () => client?.disconnect());
});
