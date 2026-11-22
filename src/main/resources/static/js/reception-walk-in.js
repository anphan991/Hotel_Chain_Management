document.addEventListener("DOMContentLoaded", () => {
    const form = document.querySelector("[data-walk-in-form]");
    if (!form) return;

    const roomSelect = form.querySelector("#roomId");
    const checkInInput = form.querySelector("#checkInDate");
    const checkOutInput = form.querySelector("#checkOutDate");
    const depositInput = form.querySelector("#depositAmount");
    const roomOutput = form.querySelector("[data-walk-in-room]");
    const nightsOutput = form.querySelector("[data-walk-in-nights]");
    const totalOutput = form.querySelector("[data-walk-in-total]");
    const depositOutput = form.querySelector("[data-walk-in-deposit]");
    const submitButton = form.querySelector("[data-walk-in-submit]");
    const submitSpinner = form.querySelector("[data-submit-spinner]");
    const submitIcon = form.querySelector("[data-submit-icon]");
    const submitLabel = form.querySelector("[data-submit-label]");
    const errorSummary = form.querySelector("[data-error-summary]");

    const currencyFormatter = new Intl.NumberFormat("vi-VN", {
        style: "currency",
        currency: "VND",
        maximumFractionDigits: 0
    });

    const calculateNights = () => {
        if (!checkInInput?.value || !checkOutInput?.value) return 0;
        const toUtcTimestamp = (value) => {
            const parts = value.split("-").map(Number);
            if (parts.length !== 3 || parts.some((part) => !Number.isInteger(part))) return null;
            return Date.UTC(parts[0], parts[1] - 1, parts[2]);
        };
        const checkIn = toUtcTimestamp(checkInInput.value);
        const checkOut = toUtcTimestamp(checkOutInput.value);
        if (checkIn === null || checkOut === null) return 0;
        return Math.max(0, Math.round((checkOut - checkIn) / 86400000));
    };

    const updateSummary = () => {
        const selectedOption = roomSelect?.selectedOptions?.[0];
        const nights = calculateNights();
        const parsedPrice = Number(selectedOption?.dataset?.price || 0);
        const price = Number.isFinite(parsedPrice) ? parsedPrice : 0;
        const roomNumber = selectedOption?.dataset?.roomNumber;
        const roomType = selectedOption?.dataset?.roomType;
        const parsedDeposit = Number(depositInput?.value || 0);
        const deposit = Number.isFinite(parsedDeposit) ? Math.max(0, parsedDeposit) : 0;

        if (nightsOutput) nightsOutput.textContent = String(nights);
        if (roomOutput) roomOutput.textContent = roomNumber ? `Phòng ${roomNumber} · ${roomType}` : "Chưa chọn";
        if (totalOutput) totalOutput.textContent = currencyFormatter.format(price * nights);
        if (depositOutput) depositOutput.textContent = currencyFormatter.format(deposit);
    };

    roomSelect?.addEventListener("change", updateSummary);
    depositInput?.addEventListener("input", updateSummary);
    updateSummary();

    if (errorSummary) {
        window.requestAnimationFrame(() => errorSummary.focus());
    }

    form.addEventListener("submit", () => {
        if (!form.checkValidity() || !submitButton) return;
        submitButton.disabled = true;
        submitSpinner?.classList.remove("d-none");
        submitIcon?.classList.add("d-none");
        if (submitLabel) submitLabel.textContent = "Đang tạo đơn...";
    });
});
