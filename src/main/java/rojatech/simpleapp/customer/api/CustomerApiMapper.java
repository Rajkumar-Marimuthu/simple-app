package rojatech.simpleapp.customer.api;

import org.springframework.stereotype.Component;

import rojatech.simpleapp.api.generated.model.CreateCustomerRequest;
import rojatech.simpleapp.customer.application.CreateCustomerCommand;
import rojatech.simpleapp.customer.domain.Customer;

@Component
public class CustomerApiMapper {

  public CreateCustomerCommand toCreateCommand(CreateCustomerRequest request) {
    return new CreateCustomerCommand(request.getName(), request.getEmail());
  }

  public rojatech.simpleapp.api.generated.model.Customer toApiCustomer(Customer customer) {
    return new rojatech.simpleapp.api.generated.model.Customer(
        customer.id(), customer.name(), customer.email());
  }
}
