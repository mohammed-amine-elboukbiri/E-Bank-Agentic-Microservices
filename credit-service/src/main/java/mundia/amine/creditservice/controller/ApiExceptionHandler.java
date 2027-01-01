package mundia.amine.creditservice.controller;

import jakarta.validation.ConstraintViolationException;
import mundia.amine.creditservice.exception.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler
    public ProblemDetail handle(ConstraintViolationException e) {
        return problem(HttpStatus.BAD_REQUEST, e.getConstraintViolations().iterator().next().getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handle(UnauthenticatedException e) {
        return problem(HttpStatus.UNAUTHORIZED, e.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handle(ForbiddenException e) {
        return problem(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handle(CreditRequestNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler
    public ProblemDetail handle(AlreadyDecidedException e) {
        return problem(HttpStatus.CONFLICT, e.getMessage());
    }

    // Un autre conseiller a traite la demande au meme moment
    @ExceptionHandler
    public ProblemDetail handle(ObjectOptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "Cette demande vient d'être traitée par un autre conseiller");
    }

    private ProblemDetail problem(HttpStatus status, String message) {
        return ProblemDetail.forStatusAndDetail(status, message);
    }
}
