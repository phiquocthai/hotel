package com.lotusstay.javafx.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public class Promotion {
    public Long id;
    public String code;
    public String name;
    public String discountType; // "PHAN_TRAM" or "SO_TIEN"
    public BigDecimal discountValue;
    public LocalDate startDate;
    public LocalDate endDate;
    public Boolean active;
    public String status;

    public String discountTypeDisplay() {
        if ("PHAN_TRAM".equalsIgnoreCase(discountType)) return "Phần trăm (%)";
        if ("SO_TIEN".equalsIgnoreCase(discountType)) return "Số tiền (VNĐ)";
        return discountType != null ? discountType : "—";
    }

    public String discountValueDisplay() {
        if (discountValue == null) return "0";
        if ("PHAN_TRAM".equalsIgnoreCase(discountType)) {
            return discountValue.stripTrailingZeros().toPlainString() + "%";
        }
        return String.format("%,d đ", discountValue.longValue());
    }

    public boolean isExpired() {
        if (endDate == null) return false;
        return endDate.isBefore(LocalDate.now());
    }

    public boolean isUpcoming() {
        if (startDate == null) return false;
        return startDate.isAfter(LocalDate.now());
    }

    public String statusDisplay() {
        if (isExpired()) return "Đã hết hạn";
        if (active != null && !active) return "Tạm ngưng";
        if (isUpcoming()) return "Sắp diễn ra";
        return status != null && !status.isBlank() ? status : "Đang áp dụng";
    }

    public String badgeClass() {
        if (isExpired()) return "badge-bao_tri";
        if (active != null && !active) return "badge-bao_tri";
        if (isUpcoming()) return "badge-dang_o";
        return "badge-trong";
    }

    @Override
    public String toString() {
        if (id == null) {
            return name != null && !name.isBlank() ? name : "— Không áp dụng khuyến mãi —";
        }
        String codePart = (code != null && !code.isBlank()) ? "[" + code + "] " : "";
        String namePart = name != null ? name : "";
        return codePart + namePart + " (Giảm " + discountValueDisplay() + ")";
    }
}
