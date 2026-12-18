package rojatech.simpleapp.customer.domain;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository {

  Customer saveNew(Customer customer);

  Optional<Customer> findById(UUID customerId);
}
