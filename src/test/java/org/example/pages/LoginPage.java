package org.example.pages;

import com.microsoft.playwright.Page;

public class LoginPage {
    private final Page page;
    public LoginPage(Page page) { this.page = page; }

    public void open() {
        page.navigate("https://parabank.parasoft.com/parabank/index.htm?ConnType=JDBC");
    }

    public void login(String username, String password) {
        page.fill("input[name='username']", username);
        page.fill("input[name='password']", password);
        page.click("input[value='Log In']");
    }
}
