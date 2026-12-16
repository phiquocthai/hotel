package com.example.hotel_management_project.Models.Enums;

import lombok.Getter;

@Getter
public enum BookingStatus {
    DAT_TRUOC("Đặt trước"),
    DANG_O("Đang ở"),
    DA_TRA("Đã trả"),
    DA_HUY("Đã hủy");

    private final String label;

    BookingStatus(String label) {
        this.label = label;
    }

    /**
     * Tìm enum từ label tiếng Việt hoặc mã enum (hỗ trợ cả tên hiển thị trên UI).
     * @throws IllegalArgumentException nếu không tìm thấy
     */
    public static BookingStatus fromLabel(String label) {
        if (label == null || label.isBlank()) {
            throw new IllegalArgumentException("Không tìm thấy trạng thái đặt phòng: " + label);
        }
        String norm = label.trim().toLowerCase();
        for (BookingStatus s : values()) {
            if (s.label.equalsIgnoreCase(norm) || s.name().equalsIgnoreCase(norm)) {
                return s;
            }
        }
        if (norm.contains("lưu trú") || norm.contains("luu tru") || norm.contains("đang ở") || norm.contains("dang o") || norm.contains("sử dụng")) {
            return DANG_O;
        }
        if (norm.contains("đặt trước") || norm.contains("dat truoc") || norm.contains("chờ xác nhận") || norm.contains("đã xác nhận")) {
            return DAT_TRUOC;
        }
        if (norm.contains("đã trả") || norm.contains("da tra")) {
            return DA_TRA;
        }
        if (norm.contains("hủy") || norm.contains("huy")) {
            return DA_HUY;
        }
        throw new IllegalArgumentException("Không tìm thấy trạng thái đặt phòng: " + label);
    }
}
