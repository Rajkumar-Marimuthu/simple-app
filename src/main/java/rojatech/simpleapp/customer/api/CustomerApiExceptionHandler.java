package rojatech.simpleapp.customer.api;

import java.net.URI;

import jakarta.servlet.http.HttpServletRequest;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import rojatech.simpleapp.customer.domain.CustomerNotFoundException;
import rojatech.simpleapp.customer.domain.DuplicateCustomerEmailException;

@RestControllerAdvice
public class CustomerApiExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ProblemDetail> handleValidation(
      MethodArgumentNotValidException exception, HttpServletRequest request) {
    return problem(HttpStatus.BAD_REQUEST, "Request validation failed.", request);
  }

  @ExceptionHandler({
    HttpMessageNotReadableException.class,
    MethodArgumentTypeMismatchException.class
  })
  public ResponseEntity<ProblemDetail> handleMalformedRequest(
      Exception exception, HttpServletRequest request) {
    return problem(HttpStatus.BAD_REQUEST, "The request is invalid.", request);
  }

  @ExceptionHandler(CustomerNotFoundException.class)
  public ResponseEntity<ProblemDetail> handleNotFound(
      CustomerNotFoundException exception, HttpServletRequest request) {
    return problem(HttpStatus.NOT_FOUND, "The requested customer was not found.", request);
  }

  @ExceptionHandler(DuplicateCustomerEmailException.class)
  public ResponseEntity<ProblemDetail> handleDuplicateEmail(
      DuplicateCustomerEmailException exception, HttpServletRequest request) {
    return problem(HttpStatus.CONFLICT, "A customer with this email already exists.", request);
  }

  private ResponseEntity<ProblemDetail> problem(
      HttpStatus status, String detail, HttpServletRequest request) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setInstance(URI.create(request.getRequestURI()));
    return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(problem);
  }
}
