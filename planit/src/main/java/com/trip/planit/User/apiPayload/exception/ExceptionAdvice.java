package com.trip.planit.User.apiPayload.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import com.trip.planit.User.apiPayload.exception.ApiResponse;
import com.trip.planit.User.apiPayload.code.ErrorReasonDTO;
import com.trip.planit.User.apiPayload.code.status.ErrorStatus;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;



@Slf4j
@RestControllerAdvice(annotations = {RestController.class})
public class ExceptionAdvice extends ResponseEntityExceptionHandler {

  @ExceptionHandler
  public ResponseEntity<Object> validation(ConstraintViolationException e, WebRequest request) {

    // Swagger 요청인지 체크
    if (request instanceof ServletWebRequest servletRequest) {
      String uri = servletRequest.getRequest().getRequestURI();
      log.info("[ExceptionAdvice] 예외 발생 요청 URI: {}", uri);

      if (uri.contains("/swagger") || uri.contains("/v3/api-docs")) {
        log.info("[ExceptionAdvice] Swagger 요청이므로 예외 처리 생략");
        return null;  // 또는 ResponseEntity.ok().build();
      }
    }

    String errorMessage = e.getConstraintViolations().stream()
        .map(constraintViolation -> constraintViolation.getMessage())
        .findFirst()
        .orElseThrow(() -> new RuntimeException("ConstraintViolationException 추출 도중 에러 발생"));

    return handleExceptionInternalConstraint(e, ErrorStatus.valueOf(errorMessage), HttpHeaders.EMPTY, request);
  }

  // 잘못된 UUID 형식
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<Object> handleUUIDFormatException(MethodArgumentTypeMismatchException e, WebRequest request) {
    return handleExceptionInternalFalse(
        e,
        ErrorStatus.INVALID_UUID,  // 커스텀 에러 코드 추가
        HttpHeaders.EMPTY,
        HttpStatus.BAD_REQUEST,
        request,
        "유효한 UUID 형식이 아닙니다."
    );
  }

  @Override
  public ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {

    Map<String, String> errors = new LinkedHashMap<>();

    e.getBindingResult().getFieldErrors().stream()
        .forEach(fieldError -> {
          String fieldName = fieldError.getField();
          String errorMessage = Optional.ofNullable(fieldError.getDefaultMessage()).orElse("");
          errors.merge(fieldName, errorMessage, (existingErrorMessage, newErrorMessage) -> existingErrorMessage + ", " + newErrorMessage);
        });

    return handleExceptionInternalArgs(e, HttpHeaders.EMPTY, ErrorStatus.valueOf("_BAD_REQUEST"), request, errors);
  }

  // 잘못된 요청 값(존재하지 않는 대상, 만료된 인증코드 등)은 400. 기존: 모두 500 으로 응답
  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Object> illegalArgument(IllegalArgumentException e, WebRequest request) {
    return handleExceptionInternalFalse(e, ErrorStatus._BAD_REQUEST, HttpHeaders.EMPTY, HttpStatus.BAD_REQUEST, request, e.getMessage());
  }

  // 조회 대상 없음은 404. 기존: 500
  @ExceptionHandler(jakarta.persistence.EntityNotFoundException.class)
  public ResponseEntity<Object> entityNotFound(jakarta.persistence.EntityNotFoundException e, WebRequest request) {
    return handleExceptionInternalFalse(e, ErrorStatus.NOT_FOUND_CUSTOM, HttpHeaders.EMPTY, HttpStatus.NOT_FOUND, request, e.getMessage());
  }

  @ExceptionHandler
  public ResponseEntity<Object> exception(Exception e, WebRequest request){
    // @ResponseStatus 가 붙은 예외(BadRequestException 400, NotFoundException 404, UnauthorizedException 401 등)는
    // 그 상태 코드를 따른다. 기존: 이 핸들러가 모든 예외를 500 으로 덮어써 어노테이션이 무시됐음
    org.springframework.web.bind.annotation.ResponseStatus rs = org.springframework.core.annotation.AnnotatedElementUtils
        .findMergedAnnotation(e.getClass(), org.springframework.web.bind.annotation.ResponseStatus.class);
    if (rs != null && rs.code() != HttpStatus.INTERNAL_SERVER_ERROR) {
      HttpStatus st = rs.code();
      ErrorStatus es = st == HttpStatus.NOT_FOUND ? ErrorStatus.NOT_FOUND_CUSTOM
          : st == HttpStatus.UNAUTHORIZED ? ErrorStatus._UNAUTHORIZED
          : st == HttpStatus.FORBIDDEN ? ErrorStatus._FORBIDDEN : ErrorStatus._BAD_REQUEST;
      return handleExceptionInternalFalse(e, es, HttpHeaders.EMPTY, st, request, e.getMessage());
    }
    log.error("Unhandled exception", e);
    return handleExceptionInternalFalse(e, ErrorStatus._INTERNAL_SERVER_ERROR, HttpHeaders.EMPTY, ErrorStatus._INTERNAL_SERVER_ERROR.getHttpStatus(), request, e.getMessage());
  }

  @ExceptionHandler(value = GeneralException.class)
  public ResponseEntity onThrowException(GeneralException generalException, HttpServletRequest request) {
    ErrorReasonDTO errorReasonHttpStatus = generalException.getErrorReasonHttpStatus();
    return handleExceptionInternal(generalException, errorReasonHttpStatus, null, request);
  }

  private ResponseEntity<Object> handleExceptionInternal(Exception e, ErrorReasonDTO reason, HttpHeaders headers, HttpServletRequest request) {
    ApiResponse<Object> body = ApiResponse.onFailure(reason.getStatus(), reason.getMessage(), null);

    WebRequest webRequest = new ServletWebRequest(request);
    return super.handleExceptionInternal(
        e,
        body,
        headers,
        HttpStatus.valueOf(reason.getStatus()),
        webRequest
    );
  }

  private ResponseEntity<Object> handleExceptionInternalFalse(Exception e, ErrorStatus errorStatus, HttpHeaders headers, HttpStatus status, WebRequest request, String errorPoint) {
    ApiResponse<Object> body = ApiResponse.onFailure(errorStatus.getHttpStatus().value(), errorStatus.getMessage(), errorPoint); // ✅ 수정됨
    return super.handleExceptionInternal(
        e,
        body,
        headers,
        status,
        request
    );
  }

  private ResponseEntity<Object> handleExceptionInternalArgs(Exception e, HttpHeaders headers, ErrorStatus errorStatus, WebRequest request, Map<String, String> errorArgs) {
    ApiResponse<Object> body = ApiResponse.onFailure(errorStatus.getHttpStatus().value(), errorStatus.getMessage(), errorArgs); // ✅ 수정됨
    return super.handleExceptionInternal(
        e,
        body,
        headers,
        errorStatus.getHttpStatus(),
        request
    );

  }

  private ResponseEntity<Object> handleExceptionInternalConstraint(Exception e, ErrorStatus errorStatus, HttpHeaders headers, WebRequest request) {
    ApiResponse<Object> body = ApiResponse.onFailure(errorStatus.getHttpStatus().value(), errorStatus.getMessage(), null); // ✅ 수정됨
    return super.handleExceptionInternal(e,
        body,
        headers,
        errorStatus.getHttpStatus(),
        request
    );
  }
}
