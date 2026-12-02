package cl.mpaz.usuarios.exception;

import org.springframework.http.HttpStatus;

// error controlado con su codigo HTTP (400, 401, 404, 409...)
public class ApiException extends RuntimeException {
    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
