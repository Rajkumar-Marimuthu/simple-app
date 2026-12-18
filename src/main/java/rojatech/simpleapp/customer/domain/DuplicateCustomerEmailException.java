package rojatech.simpleapp.customer.domain;

public class DuplicateCustomerEmailException extends RuntimeException {

  public DuplicateCustomerEmailException() {
    super("Customer email already exists");
  }
}
