package rojatech.simpleapp.customer.infrastructure;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Repository;

import rojatech.simpleapp.customer.domain.Customer;
import rojatech.simpleapp.customer.domain.CustomerRepository;
import rojatech.simpleapp.customer.domain.DuplicateCustomerEmailException;

@Repository
public class InMemoryCustomerRepository implements CustomerRepository {

  private final Map<UUID, Customer> customersById = new ConcurrentHashMap<>();
  private final Map<String, UUID> customerIdsByEmail = new ConcurrentHashMap<>();

  @Override
  public synchronized Customer saveNew(Customer customer) {
    String normalizedEmail = normalizeEmail(customer.email());
    if (customerIdsByEmail.containsKey(normalizedEmail)) {
      throw new DuplicateCustomerEmailException();
    }

    customerIdsByEmail.put(normalizedEmail, customer.id());
    customersById.put(customer.id(), customer);
    return customer;
  }

  @Override
  public Optional<Customer> findById(UUID customerId) {
    return Optional.ofNullable(customersById.get(customerId));
  }

  private String normalizeEmail(String email) {
    return email.trim().toLowerCase(Locale.ROOT);
  }
}
