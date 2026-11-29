package com.example.hotel_management_project.Models.Enums;

import lombok.Getter;

@Getter
public enum RoomStatus {
    TRONG("Trống"),
    DAT_TRUOC("Đặt trước"),
    DANG_DON("Đang dọn"),
    DANG_O("Đang ở"),
    DANG_BAO_TRI("Đang bảo trì");

    public static class Constants {
        public static final String TRONG = "Trống";
        public static final String DAT_TRUOC = "Đặt trước";
        public static final String DANG_DON = "Đang dọn";
        public static final String DANG_O = "Đang ở";
        public static final String DANG_BAO_TRI = "Đang bảo trì";
    }

    private final String label;

    RoomStatus(String label) {
        this.label = label;
    }

    public static RoomStatus fromLabel(String label) {
        if (label == null || label.isBlank()) {
            return TRONG;
        }
        String trimmed = label.trim();
        for (RoomStatus s : values()) {
            if (s.label.equalsIgnoreCase(trimmed) || s.name().equalsIgnoreCase(trimmed)) {
                return s;
            }
        }
        String lower = trimmed.toLowerCase();
        if (lower.contains("đặt trước") || lower.contains("dat truoc") || lower.equals("dat_truoc")) {
            return DAT_TRUOC;
        }
        if (lower.contains("bảo trì") || lower.equals("bao_tri")) {
            return DANG_BAO_TRI;
        }
        if (lower.contains("đang dọn") || lower.equals("dang_don")) {
            return DANG_DON;
        }
        if (lower.contains("đang ở") || lower.equals("dang_o")) {
            return DANG_O;
        }
        return TRONG;
    }
}
