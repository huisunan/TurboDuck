package io.github.hsn.turboduck.flow.api;

import io.github.hsn.turboduck.flow.api.dto.R;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public R<Void> handleException(Exception exception) {
        String message = exception.getMessage();
        if (message == null || message.isBlank()) {
            message = "internal server error";
        }
        return R.fail(500, message);
    }
}
