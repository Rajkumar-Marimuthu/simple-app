package rojatech.simpleapp.customer.application;

import java.util.UUID;

import org.springframework.stereotype.Service;

import rojatech.simpleapp.customer.domain.Customer;
import rojatech.simpleapp.customer.domain.CustomerNotFoundException;
import rojatech.simpleapp.customer.domain.CustomerRepository;

@Service
public class CustomerService {

  private final CustomerRepository customerRepository;

  public CustomerService(CustomerRepository customerRepository) {
    this.customerRepository = customerRepository;
  }

  public Customer create(CreateCustomerCommand command) {
    Customer customer =
        new Customer(UUID.randomUUID(), command.name().trim(), command.email().trim());
    return customerRepository.saveNew(customer);
  }

  public Customer get(UUID customerId) {
    return customerRepository
        .findById(customerId)
        .orElseThrow(() -> new CustomerNotFoundException(customerId));
  }
}
