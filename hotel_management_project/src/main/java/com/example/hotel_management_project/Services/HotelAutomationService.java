package com.example.hotel_management_project.Services;

public interface HotelAutomationService {
    /**
     * Chạy định kỳ toàn bộ tác vụ tự động hóa:
     * 1. Đồng bộ trả phòng & dọn phòng khi đã đến thời gian trả thực tế.
     * 2. Chuyển trạng thái khuyến mãi sang 'Đã hết hạn' (active = false) khi quá hạn kết thúc.
     * Lưu ý: Không tự động hủy đơn đặt phòng quá giờ (nhân viên gọi điện xác nhận và xử lý thủ công).
     */
    void runAutomations();

    /**
     * Đã vô hiệu hóa: không tự động hủy đơn đặt phòng quá giờ để nhân viên chủ động liên hệ và chờ khách.
     * @return luôn trả về 0
     */
    int autoCancelNoShowBookings();

    /**
     * Chuyển phòng sang 'Đang dọn' và đặt phòng sang 'Đã trả' khi đến ngày trả phòng
     * @return số lượng đơn đặt / phòng đã chuyển
     */
    int autoCheckoutAndCleanRooms();

    /**
     * Tự động chuyển khuyến mãi quá ngày kết thúc sang 'Đã hết hạn'
     * @return số lượng khuyến mãi đã chuyển
     */
    int autoExpirePromotions();
}

