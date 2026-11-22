package com.lotusstay.javafx.model;

public class PaymentMethodItem {
    public Long id;
    public String name;
    public String qrImage;
    public String bankName;
    public String accountNumber;
    public String accountHolderName;
    public Boolean active;
    public String note;
    public String createdAt;
    public String modifiedAt;

    public String formattedCreatedAt() {
        return formatDateTime(createdAt);
    }

    public String formattedModifiedAt() {
        return formatDateTime(modifiedAt);
    }

    private static String formatDateTime(String raw) {
        if (raw == null || raw.isBlank()) return "—";
        try {
            String clean = raw.trim().replace(" ", "T");
            if (clean.length() > 19) {
                clean = clean.substring(0, 19);
            }
            java.time.LocalDateTime ldt = java.time.LocalDateTime.parse(clean);
            return ldt.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        } catch (Exception e1) {
            try {
                String sub = raw.trim();
                if (sub.length() >= 10) sub = sub.substring(0, 10);
                java.time.LocalDate ld = java.time.LocalDate.parse(sub);
                return ld.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"));
            } catch (Exception ignored) {}
        }
        return raw;
    }

    public String statusDisplay() {
        return (active != null && active) ? "Đang sử dụng" : "Tạm dừng";
    }

    public String badgeClass() {
        return (active != null && active) ? "badge-trong" : "badge-bao_tri";
    }

    @Override
    public String toString() {
        return name != null ? name : "";
    }
}
