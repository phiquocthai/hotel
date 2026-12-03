package com.example.hotel_management_project.DTO.Request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class BookingServiceDetailBatchRequest {

    @NotNull(message = "Mã đặt phòng không được để trống")
    private Long bookingId;

    @NotEmpty(message = "Danh sách dịch vụ không được để trống")
    @Valid
    private List<Item> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        @NotNull(message = "Mã dịch vụ không được để trống")
        private Long serviceId;

        @NotNull(message = "Số lượng không được để trống")
        @Min(value = 1, message = "Số lượng phải lớn hơn hoặc bằng 1")
        private Integer quantity;

        private LocalDateTime usedAt;
    }
}

