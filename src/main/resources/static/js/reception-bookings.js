document.addEventListener("DOMContentLoaded", () => {
    const modal = document.querySelector("#booking-detail-modal");
    if (!modal) return;

    const currencyFormatter = new Intl.NumberFormat("vi-VN", {
        style: "currency",
        currency: "VND",
        maximumFractionDigits: 0
    });
    const dateFormatter = new Intl.DateTimeFormat("vi-VN", { timeZone: "UTC" });

    const setText = (selector, value) => {
        const element = modal.querySelector(selector);
        if (element) element.textContent = value || "--";
    };
    const formatDate = (value) => {
        if (!value) return "--";
        const parts = value.split("-").map(Number);
        if (parts.length !== 3 || parts.some((part) => !Number.isInteger(part))) return value;
        return dateFormatter.format(new Date(Date.UTC(parts[0], parts[1] - 1, parts[2])));
    };

    modal.addEventListener("show.bs.modal", (event) => {
        const data = event.relatedTarget?.dataset;
        if (!data) return;

        setText("[data-detail-booking-code]", data.bookingCode);
        setText("[data-detail-customer]", data.customerName);
        setText("[data-detail-phone]", data.customerPhone);
        setText("[data-detail-room]", `Phòng ${data.roomNumber} (${data.roomType})`);
        setText("[data-detail-check-in]", formatDate(data.checkIn));
        setText("[data-detail-check-out]", formatDate(data.checkOut));

        const deposit = Number(data.deposit || 0);
        setText("[data-detail-deposit]", currencyFormatter.format(Number.isFinite(deposit) ? deposit : 0));

        setText("[data-detail-vip-rank]", data.vipRank || "STANDARD");
        const serviceCredit = Number(data.serviceCredit || 0);
        setText("[data-detail-service-credit]", currencyFormatter.format(Number.isFinite(serviceCredit) ? serviceCredit : 0));
        const flexHours = Number(data.flexibleHours || 0);
        setText("[data-detail-flexible-hours]", flexHours > 0 ? `Linh hoạt ${flexHours} giờ` : "Tiêu chuẩn");
        setText("[data-detail-perks]", data.requestedPerks || "Tiêu chuẩn");

        const status = modal.querySelector("[data-detail-status]");
        if (status) {
            status.textContent = data.statusLabel || "--";
            status.className = `reception-status ${data.statusClass || ""}`.trim();
        }
    });
});
