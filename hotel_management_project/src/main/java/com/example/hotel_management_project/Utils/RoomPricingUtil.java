package com.example.hotel_management_project.Utils;

import com.example.hotel_management_project.Models.Entity.Booking;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Tiện ích tính số ngày/đêm lưu trú và tiền phòng chuẩn PMS khách sạn:
 * - Ngày bắt đầu tính từ Ngày nhận thực tế (nếu đã check-in), ngược lại dùng Ngày nhận dự kiến.
 * - Ngày kết thúc tính từ Ngày trả thực tế (nếu đã check-out), ngược lại dùng max(Dự kiến trả, Hôm nay).
 * - Tối thiểu 1 đêm cho mỗi lượt lưu trú (bao gồm khách nghỉ trong ngày).
 */
public final class RoomPricingUtil {

    private RoomPricingUtil() {
    }

    public static LocalDate effectiveStartDate(Booking booking) {
        if (booking == null) {
            return null;
        }
        if (booking.getActualCheckInTime() != null) {
            return booking.getActualCheckInTime().toLocalDate();
        }
        return booking.getCheckInDate();
    }

    public static LocalDate effectiveEndDate(Booking booking) {
        if (booking == null) {
            return null;
        }
        if (booking.getActualCheckOutTime() != null) {
            return booking.getActualCheckOutTime().toLocalDate();
        }
        LocalDate plannedOut = booking.getExpectedCheckOutDate();
        LocalDate today = LocalDate.now();
        if (plannedOut == null) {
            return today;
        }
        return today.isAfter(plannedOut) ? today : plannedOut;
    }

    public static long computeStayNights(Booking booking) {
        LocalDate start = effectiveStartDate(booking);
        LocalDate end = effectiveEndDate(booking);
        if (start == null || end == null) {
            return 1L;
        }
        return Math.max(1L, ChronoUnit.DAYS.between(start, end));
    }

    public static BigDecimal resolveNightlyRate(Booking booking) {
        if (booking != null && booking.getRoom() != null && booking.getRoom().getRoomType() != null
                && booking.getRoom().getRoomType().getBasePrice() != null) {
            return booking.getRoom().getRoomType().getBasePrice();
        }
        return BigDecimal.ZERO;
    }
}

