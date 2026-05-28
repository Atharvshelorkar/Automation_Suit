package org.example.pages;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.Locator;

public class AccountsPage {
    private final Page page;
    public AccountsPage(Page page) { this.page = page; }

    // Attempts to find the first monetary value on the accounts overview page
    public String getFirstAccountBalance() {
        Locator money = page.locator("xpath=//table[contains(@class,'table') or @id='accountTable']//td[contains(text(),'$')]");
        if (money.count() > 0) {
            return money.first().textContent().trim();
        }
        // fallback: search for any $ on page
        String body = page.content();
        int idx = body.indexOf('$');
        if (idx >= 0) {
            // extract nearby text
            int start = Math.max(0, idx - 10);
            int end = Math.min(body.length(), idx + 20);
            return body.substring(start, end).replaceAll("<.*?>", "").trim();
        }
        return "Balance not found";
    }

    // Attempts to locate a 'Total' label and return its adjacent value
    public String getTotalAmount() {
        Locator totalCell = page.locator("xpath=//th[contains(translate(.,'TOTAL','total'),'total')]/following-sibling::td");
        if (totalCell.count() > 0) {
            return totalCell.first().textContent().trim();
        }
        Locator tdLabel = page.locator("xpath=//td[contains(translate(.,'TOTAL','total'),'total')]/following-sibling::td");
        if (tdLabel.count() > 0) {
            return tdLabel.first().textContent().trim();
        }
        // fallback to first account balance
        return getFirstAccountBalance();
    }
}
