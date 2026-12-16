package com.example.hotel_management_project.Models.Enums;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

    USER_EXISTED(1001, "Người dùng đã tồn tại", HttpStatus.FOUND),
    USER_NOT_FOUND(1002, "Người dùng không tồn tại", HttpStatus.BAD_REQUEST),
    INVALID_PASSWORD(1003, "Tên tài khoản/Mật khẩu không hợp lệ", HttpStatus.BAD_REQUEST),
    INVALID_METHOD(1004, "HttpMethod không hợp lệ", HttpStatus.METHOD_NOT_ALLOWED),
    INVALID_KEY(9999, "Không xác định lỗi", HttpStatus.INTERNAL_SERVER_ERROR),
    UNAUTHENTICATED(2001, "Người dùng chưa xác thực", HttpStatus.UNAUTHORIZED),
    UNAUTHORIZED(2002, "Người dùng không có quyền truy cập", HttpStatus.FORBIDDEN),
    INVALID_TOKEN(2003, "Token không hợp lệ", HttpStatus.UNAUTHORIZED),
    INVALID_OTP(2004, "Mã OTP không hợp lệ", HttpStatus.BAD_REQUEST),
    EXPIRED_OTP(2005, "Mã OTP đã hết hạn", HttpStatus.BAD_REQUEST),

    // Staff
    STAFF_EXISTED(1011, "Nhân viên đã tồn tại", HttpStatus.BAD_REQUEST),
    STAFF_NOT_FOUND(1012, "Nhân viên không tồn tại", HttpStatus.BAD_REQUEST),
    STAFF_HAS_HISTORY(1013, "Nhân viên đã có dữ liệu phân ca hoặc hóa đơn, không thể xóa (vui lòng dùng chức năng Khóa)", HttpStatus.BAD_REQUEST),
    STAFF_FORBIDDEN_ACTION(1014, "Bạn không có quyền thao tác trên tài khoản Quản trị viên hoặc tự khóa/xóa chính mình", HttpStatus.FORBIDDEN),

    // Customer
    CUSTOMER_EXISTED(1021, "Khách hàng đã tồn tại", HttpStatus.BAD_REQUEST),
    CUSTOMER_NOT_FOUND(1022, "Khách hàng không tồn tại", HttpStatus.BAD_REQUEST),

    // Room Type
    ROOM_TYPE_EXISTED(1031, "Loại phòng đã tồn tại", HttpStatus.BAD_REQUEST),
    ROOM_TYPE_NOT_FOUND(1032, "Loại phòng không tồn tại", HttpStatus.BAD_REQUEST),
    ROOM_TYPE_IN_USE(1033, "Loại phòng này đang có phòng sử dụng, không thể xóa", HttpStatus.BAD_REQUEST),

    // Work Shift
    WORK_SHIFT_EXISTED(1041, "Ca làm việc đã tồn tại", HttpStatus.BAD_REQUEST),
    WORK_SHIFT_NOT_FOUND(1042, "Ca làm việc không tồn tại", HttpStatus.BAD_REQUEST),
    WORK_SHIFT_TIME_OVERLAPPED(1043, "Thời gian ca làm việc bị trùng lặp với ca đã có", HttpStatus.BAD_REQUEST),
    INVALID_WORK_SHIFT_TIME(1044, "Giờ kết thúc phải khác giờ bắt đầu", HttpStatus.BAD_REQUEST),
    WORK_SHIFT_INACTIVE(1045, "Ca làm việc này đã ngừng áp dụng, không thể phân ca", HttpStatus.BAD_REQUEST),
    STAFF_INACTIVE(1046, "Nhân viên đang bị khóa/ngừng hoạt động, không thể phân ca", HttpStatus.BAD_REQUEST),

    // Room
    ROOM_EXISTED(1051, "Phòng đã tồn tại", HttpStatus.BAD_REQUEST),
    ROOM_NOT_FOUND(1052, "Phòng không tồn tại", HttpStatus.BAD_REQUEST),
    ROOM_UNDER_MAINTENANCE(1053, "Phòng đang trong trạng thái bảo trì, không thể đặt hoặc nhận phòng", HttpStatus.BAD_REQUEST),
    ROOM_NOT_READY(1054, "Phòng chưa sẵn sàng để đặt hoặc nhận phòng (chỉ phòng Trống mới có thể thao tác)", HttpStatus.BAD_REQUEST),
    ROOM_ALREADY_OCCUPIED(1055, "Phòng hiện đang có khách lưu trú, không thể đặt hoặc nhận phòng", HttpStatus.BAD_REQUEST),
    ROOM_ALREADY_RESERVED(1056, "Phòng hiện đang được đặt trước, không thể đặt thêm cho khách khác", HttpStatus.BAD_REQUEST),

    // Booking
    BOOKING_EXISTED(1061, "Đơn đặt phòng đã tồn tại", HttpStatus.BAD_REQUEST),
    BOOKING_NOT_FOUND(1062, "Đơn đặt phòng không tồn tại", HttpStatus.BAD_REQUEST),
    EXCEED_MAX_GUESTS(1063, "Số lượng khách vượt quá số người tối đa cho phép của phòng", HttpStatus.BAD_REQUEST),
    INVALID_BOOKING_DATE(1064, "Ngày trả phòng dự kiến phải bằng hoặc sau ngày nhận phòng", HttpStatus.BAD_REQUEST),
    BOOKING_CANNOT_CANCEL_OR_CHECKIN(1065, "Trạng thái đơn đặt phòng hiện tại không thể thực hiện thao tác này", HttpStatus.BAD_REQUEST),
    BOOKING_HAS_INVOICES(1066, "Đơn đặt phòng đã phát sinh hóa đơn, không thể xóa (chỉ có thể hủy)", HttpStatus.BAD_REQUEST),

    // Service
    SERVICE_EXISTED(1071, "Dịch vụ đã tồn tại", HttpStatus.BAD_REQUEST),
    SERVICE_NOT_FOUND(1072, "Dịch vụ không tồn tại", HttpStatus.BAD_REQUEST),

    // Promotion
    PROMOTION_EXISTED(1081, "Khuyến mãi đã tồn tại", HttpStatus.BAD_REQUEST),
    PROMOTION_NOT_FOUND(1082, "Khuyến mãi không tồn tại", HttpStatus.BAD_REQUEST),
    INVALID_PROMOTION_DATE(1083, "Ngày kết thúc phải sau hoặc cùng ngày bắt đầu", HttpStatus.BAD_REQUEST),
    PROMOTION_EXPIRED(1084, "Khuyến mãi đã hết hạn sử dụng", HttpStatus.BAD_REQUEST),
    PROMOTION_NOT_ACTIVE(1085, "Khuyến mãi hiện không hoạt động", HttpStatus.BAD_REQUEST),

    // Payment Method
    PAYMENT_METHOD_EXISTED(1091, "Phương thức thanh toán đã tồn tại", HttpStatus.BAD_REQUEST),
    PAYMENT_METHOD_NOT_FOUND(1092, "Phương thức thanh toán không tồn tại", HttpStatus.BAD_REQUEST),

    // Shift Assignment
    SHIFT_ASSIGNMENT_NOT_FOUND(1101, "Phân ca làm việc không tồn tại", HttpStatus.BAD_REQUEST),
    SHIFT_ASSIGNMENT_EXISTED(1102, "Nhân viên đã được phân vào ca làm việc này trong ngày", HttpStatus.BAD_REQUEST),
    SHIFT_ASSIGNMENT_TIME_OVERLAP(1103, "Nhân viên đã có ca trực trùng hoặc chồng lấn khung giờ trong ngày", HttpStatus.BAD_REQUEST),
    SHIFT_ASSIGNMENT_INVALID_RANGE(1104, "Khoảng ngày phân ca không hợp lệ", HttpStatus.BAD_REQUEST),

    // Attendance
    ATTENDANCE_NOT_FOUND(1111, "Bản ghi chấm công không tồn tại", HttpStatus.BAD_REQUEST),
    ATTENDANCE_EXISTED(1112, "Ca làm việc này đã được chấm công", HttpStatus.BAD_REQUEST),
    INVALID_ATTENDANCE_TIME(1113, "Thời gian check-out phải sau thời gian check-in", HttpStatus.BAD_REQUEST),
    INVALID_ATTENDANCE_STATUS(1114, "Trạng thái chấm công không hợp lệ", HttpStatus.BAD_REQUEST),

    // Booking Service Detail
    BOOKING_SERVICE_DETAIL_NOT_FOUND(1121, "Chi tiết dịch vụ không tồn tại", HttpStatus.BAD_REQUEST),

    // Invoice
    INVOICE_NOT_FOUND(1131, "Hóa đơn không tồn tại", HttpStatus.BAD_REQUEST),
    INVOICE_ALREADY_PAID(1132, "Hóa đơn đã được thanh toán đầy đủ", HttpStatus.BAD_REQUEST),
    INVOICE_BOOKING_ALREADY_EXISTS(1133, "Đơn đặt phòng này đã được lập hóa đơn", HttpStatus.BAD_REQUEST),
    INVOICE_ALREADY_CANCELLED(1134, "Hóa đơn đã bị hủy, không thể thực hiện thao tác", HttpStatus.BAD_REQUEST),
    INVOICE_BOOKING_CANCELLED(1135, "Không thể lập hóa đơn cho đơn đặt phòng đã hủy", HttpStatus.BAD_REQUEST),
    INVOICE_BOOKING_NOT_CHECKED_IN(1136, "Đơn đặt phòng đang ở trạng thái Đặt trước (chưa nhận phòng), vui lòng Nhận phòng trước khi lập hóa đơn", HttpStatus.BAD_REQUEST),

    // Payment
    PAYMENT_NOT_FOUND(1141, "Giao dịch thanh toán không tồn tại", HttpStatus.BAD_REQUEST),
    PAYMENT_INVALID_AMOUNT(1142, "Số tiền thanh toán phải lớn hơn 0", HttpStatus.BAD_REQUEST);

    private int code;
    private String message;
    private HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getMessage() {
        return message;
    }
}
