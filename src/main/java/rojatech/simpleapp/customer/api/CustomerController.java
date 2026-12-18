package rojatech.simpleapp.customer.api;

import java.net.URI;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import rojatech.simpleapp.api.generated.CustomersApi;
import rojatech.simpleapp.api.generated.model.CreateCustomerRequest;
import rojatech.simpleapp.api.generated.model.Customer;
import rojatech.simpleapp.customer.application.CustomerService;

@RestController
public class CustomerController implements CustomersApi {

  private final CustomerService customerService;
  private final CustomerApiMapper customerApiMapper;

  public CustomerController(CustomerService customerService, CustomerApiMapper customerApiMapper) {
    this.customerService = customerService;
    this.customerApiMapper = customerApiMapper;
  }

  @Override
  public ResponseEntity<Customer> createCustomer(CreateCustomerRequest request, String csrfToken) {
    var customer = customerService.create(customerApiMapper.toCreateCommand(request));
    URI location =
        ServletUriComponentsBuilder.fromCurrentRequestUri()
            .path("/{customerId}")
            .buildAndExpand(customer.id())
            .toUri();
    return ResponseEntity.created(location).body(customerApiMapper.toApiCustomer(customer));
  }

  @Override
  public ResponseEntity<Customer> getCustomer(UUID customerId) {
    return ResponseEntity.ok(customerApiMapper.toApiCustomer(customerService.get(customerId)));
  }
}
