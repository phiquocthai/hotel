package com.example.hotel_management_project.Exceptions;

import com.example.hotel_management_project.DTO.CustomException;
import com.example.hotel_management_project.DTO.Response.ApiResponse;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.HashMap;
import java.util.stream.Collectors;

@ControllerAdvice
public class GlobalHandlerException {
    @ExceptionHandler(value = CustomException.class)
    public ResponseEntity<ApiResponse> handleCustomException(CustomException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(e.getErrorCode().getCode());
        String msg = (e.getMessage() != null && !e.getMessage().isBlank())
                ? e.getMessage()
                : e.getErrorCode().getMessage();
        response.setMessage(msg);
        return ResponseEntity.status(e.getErrorCode().getHttpStatus()).body(response);
    }

    @ExceptionHandler(value = HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse> handleNotReadable(HttpMessageNotReadableException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(400);
        response.setMessage("Dữ liệu gửi lên không đúng định dạng ngày/giờ hoặc kiểu dữ liệu hợp lệ.");
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(400);
        response.setMessage("Tham số '" + e.getName() + "' không đúng định dạng.");
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse> handleDataIntegrity(DataIntegrityViolationException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(400);
        response.setMessage("Dữ liệu vi phạm ràng buộc toàn vẹn hoặc bị trùng lặp trong hệ thống.");
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse> handleValidationException(MethodArgumentNotValidException e) {
        HashMap<String, String> errors = new HashMap<>();
        // e.getBindingResult().getFieldErrors():Lấy ds lỗi
        // .getField:Lấy tên trường bị lỗi
        // .getDefaultMessage():Lấy thông báo lỗi mặc định
        e.getBindingResult().getFieldErrors().forEach(error -> {
            errors.put(error.getField(), error.getDefaultMessage());
        });

        String errorMessage = errors.entrySet().stream()
                .map(entry -> entry.getKey() + ": " + entry.getValue())
                .collect(Collectors.joining(", "));
        ApiResponse response = new ApiResponse();
        response.setCode(400); // Bad Request
        response.setMessage(errorMessage);
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiResponse> handleMaxUploadSize(MaxUploadSizeExceededException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(400);
        response.setMessage("Dung lượng tệp tải lên vượt quá giới hạn cho phép (tối đa 10 MB).");
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = AccessDeniedException.class)
    public ResponseEntity<ApiResponse> handleAccessDenied(AccessDeniedException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(403);
        response.setMessage("Bạn không có quyền thực hiện thao tác này.");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(value = HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(405);
        response.setMessage("Phương thức HTTP '" + e.getMethod() + "' không được hỗ trợ cho đường dẫn này.");
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(response);
    }

    @ExceptionHandler(value = MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse> handleMissingParam(MissingServletRequestParameterException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(400);
        response.setMessage("Thiếu tham số bắt buộc: '" + e.getParameterName() + "'.");
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = NoResourceFoundException.class)
    public ResponseEntity<ApiResponse> handleNoResourceFound(NoResourceFoundException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(404);
        response.setMessage("Không tìm thấy đường dẫn hoặc tài nguyên yêu cầu.");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(value = IllegalArgumentException.class)
    public ResponseEntity<ApiResponse> handleIllegalArgumentException(IllegalArgumentException e) {
        ApiResponse response = new ApiResponse();
        response.setCode(400);
        response.setMessage(e.getMessage());
        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(value = Exception.class)
    public ResponseEntity<ApiResponse> handleUnexpectedException(Exception e) {
        ApiResponse response = new ApiResponse();
        response.setCode(500);
        String msg = (e.getMessage() != null && !e.getMessage().isBlank())
                ? e.getMessage()
                : "Đã xảy ra lỗi hệ thống nội bộ.";
        response.setMessage("Lỗi hệ thống: " + msg);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
