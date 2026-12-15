package cn.yanzhou.api.error;

import cn.yanzhou.domain.exception.BusinessException;
import java.util.Map;
import org.springframework.dao.DataAccessException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class ApiExceptionHandler {
  @ExceptionHandler(BusinessException.class)
  public ResponseEntity<Map<String, String>> business(BusinessException error) {
    return ResponseEntity.status(error.status()).body(Map.of("message", error.getMessage()));
  }

  @ExceptionHandler({
    IllegalArgumentException.class,
    java.time.DateTimeException.class,
    DataAccessException.class,
    MaxUploadSizeExceededException.class
  })
  public ResponseEntity<Map<String, String>> invalid(Exception error) {
    return ResponseEntity.badRequest()
        .body(
            Map.of(
                "message",
                error instanceof MaxUploadSizeExceededException
                    ? "单个文件不能超过 12 MB"
                    : "请核对格式、长度和重复数据后重试"));
  }
}
