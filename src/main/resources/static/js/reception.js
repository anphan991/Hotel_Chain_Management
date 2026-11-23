document.addEventListener("DOMContentLoaded", () => {
    const body = document.body;
    const sidebar = document.getElementById("reception-sidebar");
    const openButton = document.querySelector("[data-reception-sidebar-open]");
    const closeButtons = document.querySelectorAll("[data-reception-sidebar-close]");

    const setSidebarOpen = (isOpen) => {
        body.classList.toggle("sidebar-open", isOpen);
        openButton?.setAttribute("aria-expanded", String(isOpen));
        if (isOpen) {
            sidebar?.querySelector("a, button")?.focus();
        } else {
            openButton?.focus();
        }
    };

    openButton?.addEventListener("click", () => setSidebarOpen(true));
    closeButtons.forEach((button) => button.addEventListener("click", () => setSidebarOpen(false)));
    document.addEventListener("keydown", (event) => {
        if (event.key === "Escape" && body.classList.contains("sidebar-open")) {
            setSidebarOpen(false);
        }
    });

    const clock = document.querySelector("[data-reception-clock]");
    const date = document.querySelector("[data-reception-date]");
    if (clock && date) {
        const formatter = new Intl.DateTimeFormat("vi-VN", {
            hour: "2-digit",
            minute: "2-digit",
            second: "2-digit",
            hour12: false
        });
        const dateFormatter = new Intl.DateTimeFormat("vi-VN", {
            weekday: "short",
            day: "2-digit",
            month: "2-digit",
            year: "numeric"
        });
        const updateClock = () => {
            const now = new Date();
            clock.textContent = formatter.format(now);
            date.textContent = dateFormatter.format(now);
        };
        updateClock();
        window.setInterval(updateClock, 1000);
    }
});
