package com.example.hotel_management_project.Converter;

import com.example.hotel_management_project.DTO.Request.PaymentMethodRequest;
import com.example.hotel_management_project.DTO.Response.PaymentMethodResponse;
import com.example.hotel_management_project.Models.Entity.PaymentMethod;
import org.springframework.stereotype.Component;

@Component
public class PaymentMethodConverter {

    public PaymentMethod toPaymentMethodEntity(PaymentMethodRequest request) {
        return PaymentMethod.builder()
                .name(trimOrNull(request.getName()))
                .qrImage(trimOrNull(request.getQrImage()))
                .bankName(trimOrNull(request.getBankName()))
                .accountNumber(trimOrNull(request.getAccountNumber()))
                .accountHolderName(trimOrNull(request.getAccountHolderName()))
                .active(request.getActive() != null ? request.getActive() : true)
                .note(trimOrNull(request.getNote()))
                .build();
    }

    public PaymentMethodResponse toPaymentMethodResponse(PaymentMethod entity) {
        PaymentMethodResponse response = PaymentMethodResponse.builder()
                .id(entity.getId())
                .name(entity.getName())
                .qrImage(entity.getQrImage())
                .bankName(entity.getBankName())
                .accountNumber(entity.getAccountNumber())
                .accountHolderName(entity.getAccountHolderName())
                .active(entity.getActive())
                .note(entity.getNote())
                .createdAt(entity.getCreatedAt())
                .modifiedAt(entity.getModifiedAt())
                .build();

        return response;
    }

    public void updateEntity(PaymentMethodRequest request, PaymentMethod entity) {
        entity.setName(trimOrNull(request.getName()));
        entity.setQrImage(trimOrNull(request.getQrImage()));
        entity.setBankName(trimOrNull(request.getBankName()));
        entity.setAccountNumber(trimOrNull(request.getAccountNumber()));
        entity.setAccountHolderName(trimOrNull(request.getAccountHolderName()));
        entity.setNote(trimOrNull(request.getNote()));
        if (request.getActive() != null) {
            entity.setActive(request.getActive());
        }
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
