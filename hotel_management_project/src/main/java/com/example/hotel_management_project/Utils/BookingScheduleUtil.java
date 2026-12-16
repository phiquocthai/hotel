package com.example.hotel_management_project.Utils;

import com.example.hotel_management_project.DTO.Response.RoomResponse;
import com.example.hotel_management_project.Models.Entity.Booking;
import com.example.hotel_management_project.Models.Enums.BookingStatus;
import com.example.hotel_management_project.Models.Enums.RoomStatus;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

/**
 * Tiện ích xử lý nghiệp vụ lịch đặt phòng theo chuẩn PMS:
 * - Kiểm tra trùng khoảng ngày [Nhận, Trả) cho phép đặt nhiều lượt liên tiếp (back-to-back).
 * - Đồng bộ trạng thái vật lý hiện tại của phòng dựa trên ngày hôm nay.
 */
public final class BookingScheduleUtil {

    private static final DateTimeFormatter VN_DAY_MONTH = DateTimeFormatter.ofPattern("dd/MM");
    public static final DateTimeFormatter VN_FULL_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private BookingScheduleUtil() {
    }

    /**
     * Kiểm tra hai khoảng thời gian đặt phòng có giao/trùng nhau hay không.
     * Cho phép nối tiếp cùng ngày (VD: khách 1 trả 05/12, khách 2 nhận 05/12).
     */
    public static boolean isOverlapping(LocalDate in1, LocalDate out1, LocalDate in2, LocalDate out2) {
        if (in1 == null || out1 == null || in2 == null || out2 == null) {
            return true;
        }
        boolean sameDay1 = in1.equals(out1);
        boolean sameDay2 = in2.equals(out2);
        if (sameDay1 && sameDay2) {
            return in1.equals(in2);
        }
        if (sameDay1) {
            return !in1.isBefore(in2) && in1.isBefore(out2);
        }
        if (sameDay2) {
            return !in2.isBefore(in1) && in2.isBefore(out1);
        }
        return in1.isBefore(out2) && out1.isAfter(in2);
    }

    /**
     * Ngày bắt đầu chiếm phòng thực tế của một đơn đặt phòng.
     * Nếu đơn đang lưu trú và check-in sớm hơn ngày dự kiến, lấy ngày nhận thực tế.
     */
    public static LocalDate effectiveCheckInDate(Booking booking) {
        if (booking == null) {
            return null;
        }
        LocalDate plannedIn = booking.getCheckInDate();
        if (booking.getStatus() == BookingStatus.DANG_O && booking.getActualCheckInTime() != null) {
            LocalDate actualIn = booking.getActualCheckInTime().toLocalDate();
            if (plannedIn == null || actualIn.isBefore(plannedIn)) {
                return actualIn;
            }
        }
        return plannedIn;
    }

    /**
     * Tính trạng thái vật lý hiện tại của phòng dựa trên các đơn đang hoạt động và ngày hôm nay:
     * - Bảo trì giữ nguyên DANG_BAO_TRI.
     * - Có khách DANG_O -> DANG_O.
     * - Đang dọn -> giữ DANG_DON cho tới khi buồng phòng xác nhận xong.
     * - Có đơn DAT_TRUOC có ngày nhận <= hôm nay -> DAT_TRUOC.
     * - Chỉ có đơn đặt cho các ngày tương lai (> hôm nay) hoặc không có đơn -> TRONG.
     */
    public static RoomStatus computeRoomStatus(RoomStatus currentStatus, List<Booking> activeBookings, LocalDate today) {
        if (currentStatus == RoomStatus.DANG_BAO_TRI) {
            return RoomStatus.DANG_BAO_TRI;
        }
        LocalDate refToday = today != null ? today : LocalDate.now();
        boolean hasStaying = activeBookings != null && activeBookings.stream()
                .anyMatch(b -> b.getStatus() == BookingStatus.DANG_O);
        if (hasStaying) {
            return RoomStatus.DANG_O;
        }
        if (currentStatus == RoomStatus.DANG_DON) {
            return RoomStatus.DANG_DON;
        }
        boolean hasTodayOrDueReservation = activeBookings != null && activeBookings.stream()
                .anyMatch(b -> b.getStatus() == BookingStatus.DAT_TRUOC
                        && b.getCheckInDate() != null
                        && !b.getCheckInDate().isAfter(refToday));
        return hasTodayOrDueReservation ? RoomStatus.DAT_TRUOC : RoomStatus.TRONG;
    }

    /**
     * Gắn thông tin lịch đặt sắp tới vào RoomResponse để hiển thị trên Sơ đồ phòng & Danh sách phòng.
     */
    public static void applyUpcomingSchedule(RoomResponse response, List<Booking> roomActiveBookings, LocalDate today) {
        if (response == null) {
            return;
        }
        LocalDate refToday = today != null ? today : LocalDate.now();
        if (roomActiveBookings == null || roomActiveBookings.isEmpty()) {
            response.setUpcomingBookingsCount(0);
            response.setNextCheckInDate(null);
            response.setNextCheckOutDate(null);
            response.setUpcomingScheduleSummary(null);
            return;
        }

        List<Booking> reservedSorted = roomActiveBookings.stream()
                .filter(b -> b.getStatus() == BookingStatus.DAT_TRUOC)
                .sorted(Comparator.comparing(Booking::getCheckInDate, Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Booking::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        response.setUpcomingBookingsCount(reservedSorted.size());
        if (reservedSorted.isEmpty()) {
            response.setNextCheckInDate(null);
            response.setNextCheckOutDate(null);
            response.setUpcomingScheduleSummary(null);
            return;
        }

        Booking next = reservedSorted.get(0);
        response.setNextCheckInDate(next.getCheckInDate());
        response.setNextCheckOutDate(next.getExpectedCheckOutDate());

        String rangeStr = formatShortRange(next.getCheckInDate(), next.getExpectedCheckOutDate());
        if (reservedSorted.size() == 1) {
            String prefix = (next.getCheckInDate() != null && !next.getCheckInDate().isAfter(refToday))
                    ? "Nhận hôm nay: "
                    : "Sắp nhận: ";
            response.setUpcomingScheduleSummary(prefix + rangeStr);
        } else {
            response.setUpcomingScheduleSummary(reservedSorted.size() + " lịch đặt (" + rangeStr + ")");
        }
    }

    private static String formatShortRange(LocalDate in, LocalDate out) {
        String inStr = in != null ? in.format(VN_DAY_MONTH) : "?";
        String outStr = out != null ? out.format(VN_DAY_MONTH) : "?";
        return inStr + " → " + outStr;
    }
}

