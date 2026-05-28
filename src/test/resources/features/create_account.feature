Feature: Create account and sign in

  @create @smoke
  Scenario: User creates account, signs in and reads balance
    Given I open the Parabank registration page
    When I register a new user with random data
    Then I should be logged in
    And I print the account balance

  @accounts @smoke
  Scenario: View Accounts Overview total and logout
    Given I open the Parabank registration page
    When I register a new user with random data
    Then I should be logged in
    When I click Accounts Overview
    Then I print the total amount
    When I log out

  @validation @register
  Scenario: Submit empty registration and verify validation messages
    Given I open the Parabank registration page
    When I submit empty registration form
    Then I should see validation errors for every field
