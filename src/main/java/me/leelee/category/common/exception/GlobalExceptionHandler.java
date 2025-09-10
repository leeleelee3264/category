package me.leelee.category.common.exception;

import me.leelee.category.common.dto.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Objects;


@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleValidationException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse("입력값이 올바르지 않습니다");

        return ApiResponse.error(message);
    }

    @ExceptionHandler(GlobalException.NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ApiResponse<Void> handleCustomNotFoundException(GlobalException.NotFoundException e) {
        return ApiResponse.error(e.getMessage());
    }

    @ExceptionHandler(GlobalException.ConflictException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleCustomConflictException(GlobalException.ConflictException e) {
        return ApiResponse.error(e.getMessage());
    }

    @ExceptionHandler(GlobalException.BadRequestException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ApiResponse<Void> handleCustomBadRequestException(GlobalException.BadRequestException e) {
        return ApiResponse.error(e.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ApiResponse<Void> handleDataIntegrityViolationException(DataIntegrityViolationException e) {
        // 중복 키 에러의 경우 사용자에게 친화적인 메시지 제공
        if (e.getMessage() != null && e.getMessage().contains("Duplicate entry")) {
            return ApiResponse.error("이미 존재하는 데이터입니다. 다시 확인해주세요.");
        }
        // 그 외의 무결성 위반
        return ApiResponse.error("데이터 무결성 제약 조건을 위반했습니다.");
    }

    @ExceptionHandler(QueryTimeoutException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleQueryTimeoutException(QueryTimeoutException e) {
        return ApiResponse.error("요청 처리 시간이 초과되었습니다. 잠시 후 다시 시도해주세요.");
    }

    @ExceptionHandler(TransientDataAccessException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public ApiResponse<Void> handleTransientDataAccessException(TransientDataAccessException e) {
        return ApiResponse.error("일시적인 오류가 발생했습니다. 잠시 후 다시 시도해주세요.");
    }

    @ExceptionHandler(DataAccessException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ApiResponse<Void> handleDataAccessException(DataAccessException e) {

        return ApiResponse.error("데이터 처리 중 오류가 발생했습니다. 관리자에게 문의해주세요.");
    }

}
