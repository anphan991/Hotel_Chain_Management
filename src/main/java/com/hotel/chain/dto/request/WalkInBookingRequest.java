package com.hotel.chain.dto.request;

import com.hotel.chain.entity.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class WalkInBookingRequest {

    @NotNull(message = "Vui lòng chọn ngày nhận phòng")
    @FutureOrPresent(message = "Ngày nhận phòng không được nằm trong quá khứ")
    private LocalDate checkInDate;

    @NotNull(message = "Vui lòng chọn ngày trả phòng")
    @Future(message = "Ngày trả phòng phải nằm trong tương lai")
    private LocalDate checkOutDate;

    @NotNull(message = "Vui lòng chọn một phòng đang trống")
    private Long roomId;

    @NotBlank(message = "Vui lòng nhập họ tên khách")
    @Size(max = 100, message = "Họ tên không được vượt quá 100 ký tự")
    private String fullName;

    @NotBlank(message = "Vui lòng nhập CCCD hoặc hộ chiếu")
    @Size(max = 25, message = "CCCD hoặc hộ chiếu không được vượt quá 25 ký tự")
    private String identityCard;

    @NotBlank(message = "Vui lòng nhập số điện thoại")
    @Pattern(regexp = "^[0-9+ .()-]{8,20}$", message = "Số điện thoại không đúng định dạng")
    private String phone;

    @Email(message = "Email không đúng định dạng")
    @Size(max = 100, message = "Email không được vượt quá 100 ký tự")
    private String email;

    @NotNull(message = "Vui lòng nhập số tiền cọc")
    @DecimalMin(value = "0", message = "Tiền cọc không được âm")
    private BigDecimal depositAmount = BigDecimal.ZERO;

    @NotNull(message = "Vui lòng chọn phương thức thu cọc")
    private PaymentMethod paymentMethod = PaymentMethod.CASH;

    @Size(max = 500, message = "Ghi chú không được vượt quá 500 ký tự")
    private String notes;

    public LocalDate getCheckInDate() {
        return checkInDate;
    }

    public void setCheckInDate(LocalDate checkInDate) {
        this.checkInDate = checkInDate;
    }

    public LocalDate getCheckOutDate() {
        return checkOutDate;
    }

    public void setCheckOutDate(LocalDate checkOutDate) {
        this.checkOutDate = checkOutDate;
    }

    public Long getRoomId() {
        return roomId;
    }

    public void setRoomId(Long roomId) {
        this.roomId = roomId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getIdentityCard() {
        return identityCard;
    }

    public void setIdentityCard(String identityCard) {
        this.identityCard = identityCard;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public BigDecimal getDepositAmount() {
        return depositAmount;
    }

    public void setDepositAmount(BigDecimal depositAmount) {
        this.depositAmount = depositAmount;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
