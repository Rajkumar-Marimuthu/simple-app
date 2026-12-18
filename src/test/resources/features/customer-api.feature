Feature: Customer API
  Customers can be created and retrieved through the authenticated API.

  Scenario: Create and retrieve a customer
    Given a customer with a unique email
    When I create the customer
    Then the customer is created successfully
    When I retrieve that customer
    Then the retrieved customer has the requested email

  Scenario: Customer email uniqueness ignores casing and surrounding spaces
    Given a customer with a unique email
    When I create the customer
    Then the customer is created successfully
    When another customer is created with the same email in different casing and with spaces
    Then the duplicate customer request is rejected as a conflict

  Scenario: Create a customer with the authenticated session CSRF token
    Given a customer with a unique email
    When I request a CSRF token
    Then the token response is successful and not cacheable
    When I submit the customer using that token and session
    Then the customer is created successfully
