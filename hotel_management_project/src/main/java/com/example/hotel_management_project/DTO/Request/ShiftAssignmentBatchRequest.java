package com.example.hotel_management_project.DTO.Request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Set;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShiftAssignmentBatchRequest {

    @NotNull(message = "Mã nhân viên không được để trống")
    private Long staffId;

    @NotNull(message = "Mã ca làm việc không được để trống")
    private Long workShiftId;

    @NotNull(message = "Ngày bắt đầu không được để trống")
    private LocalDate fromDate;

    @NotNull(message = "Ngày kết thúc không được để trống")
    private LocalDate toDate;

    /**
     * Các thứ trong tuần theo chuẩn ISO-8601 (1 = Thứ 2 .. 7 = Chủ Nhật).
     * Nếu null hoặc rỗng: áp dụng tất cả các ngày trong khoảng [fromDate, toDate].
     */
    private Set<Integer> daysOfWeek;

    /**
     * Nếu true: tự động bỏ qua ngày đã có ca trùng / chồng lấn giờ thay vì hủy cả đợt phân ca.
     */
    @Builder.Default
    private Boolean skipExisting = Boolean.TRUE;
}

