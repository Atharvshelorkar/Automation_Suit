package org.example.pages;

import com.microsoft.playwright.Page;

public class RegisterPage {
    private final Page page;
    public RegisterPage(Page page) { this.page = page; }

    public void open() {
        page.navigate("https://parabank.parasoft.com/parabank/index.htm?ConnType=JDBC");
        page.click("text=Register");
    }

    public void register(String firstName, String lastName, String address, String city, String state, String zip, String phone, String ssn, String username, String password) {
        page.fill("input[name='customer.firstName']", firstName);
        page.fill("input[name='customer.lastName']", lastName);
        page.fill("input[name='customer.address.street']", address);
        page.fill("input[name='customer.address.city']", city);
        page.fill("input[name='customer.address.state']", state);
        page.fill("input[name='customer.address.zipCode']", zip);
        page.fill("input[name='customer.phoneNumber']", phone);
        page.fill("input[name='customer.ssn']", ssn);
        page.fill("input[name='customer.username']", username);
        page.fill("input[name='customer.password']", password);
        page.fill("input[name='repeatedPassword']", password);
        page.click("input[value='Register']");
    }

    public java.util.List<String> getValidationMessages() {
        java.util.List<String> messages = new java.util.ArrayList<>();
        // common validation classes
        com.microsoft.playwright.Locator byClass = page.locator(".error, .field-error, .validation-error");
        for (int i = 0; i < byClass.count(); i++) {
            String txt = byClass.nth(i).textContent();
            if (txt != null && !txt.trim().isEmpty()) messages.add(txt.trim());
        }
        // fallback: any visible text containing 'required'
        com.microsoft.playwright.Locator byText = page.locator("xpath=//*[contains(translate(.,'REQUIRED','required'),'required')]");
        for (int i = 0; i < byText.count(); i++) {
            String txt = byText.nth(i).textContent();
            if (txt != null) {
                txt = txt.trim();
                if (!txt.isEmpty() && !messages.contains(txt)) messages.add(txt);
            }
        }
        return messages;
    }
}
