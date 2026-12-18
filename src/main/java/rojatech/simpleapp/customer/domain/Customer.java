package rojatech.simpleapp.customer.domain;

import java.util.UUID;

public record Customer(UUID id, String name, String email) {}
