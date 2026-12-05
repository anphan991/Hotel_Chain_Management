package com.hotel.chain.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class BranchReportRequest {

    @NotNull(message = "Tháng không được để trống")
    @Min(value = 1, message = "Tháng phải nằm trong khoảng 1 - 12")
    @Max(value = 12, message = "Tháng phải nằm trong khoảng 1 - 12")
    private Integer month = LocalDate.now().getMonthValue();

    @NotNull(message = "Năm không được để trống")
    @Min(value = 2000, message = "Năm phải lớn hơn hoặc bằng 2000")
    @Max(value = 2100, message = "Năm không hợp lệ")
    private Integer year = LocalDate.now().getYear();
}
