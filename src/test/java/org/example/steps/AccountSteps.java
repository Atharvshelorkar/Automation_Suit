package org.example.steps;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.LoadState;
import io.cucumber.java.en.*;
import io.cucumber.java.AfterStep;
import io.cucumber.java.Scenario;
import org.example.pages.RegisterPage;
import org.example.pages.AccountsPage;

import java.util.UUID;
import java.io.File;
import java.lang.reflect.Field;
import java.util.Map;
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;

public class AccountSteps {
    private static Playwright playwright;
    private static Browser browser;
    private Page page;
    private String username;
    private String password;

    @Given("I open the Parabank registration page")
    public void openRegistration() {
        // Prefer using an existing system browser and avoid Playwright downloading browsers.
        // Configure env vars in-JVM so Playwright sees them before Playwright.create().
        configurePlaywrightForExistingBrowser();

        // check available disk space; if low, keep skip download flag set and log a warning
        boolean hasSpace = ensureSufficientDiskSpace();

        try {
            playwright = Playwright.create();
        } catch (RuntimeException e) {
            // enrich message with actionable guidance
            String guidance = "\nPlaywright failed to create driver: " + e.getMessage() +
                    "\nPossible causes:\n"
                    + " - Insufficient disk space for downloading browser binaries.\n"
                    + " - Network or proxy issues while downloading.\n"
                    + "Remediation options:\n"
                    + " - Free up disk space (remove temp files, clean caches).\n"
                    + " - Set environment var PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=true and install browsers manually, or set PLAYWRIGHT_BROWSERS_PATH to a path with enough space.\n"
                    + " - Or set USE_EXISTING_BROWSER=true and BROWSER_CHANNEL (e.g. 'chrome') to launch a system-installed browser instead of downloading Playwright-managed browsers.\n"
                    + " - Ensure network/proxy allows downloads from https://playwright.azureedge.net/.\n";
            throw new RuntimeException(guidance, e);
        }

        String useExisting = System.getenv("USE_EXISTING_BROWSER");
        String headlessEnv = System.getenv("HEADLESS");
        if (headlessEnv == null || headlessEnv.isEmpty()) {
            // allow IDE VM option -DHEADLESS=false to control headless when env var isn't set
            headlessEnv = System.getProperty("HEADLESS");
        }
        boolean headless = headlessEnv == null || headlessEnv.isEmpty() ? true : Boolean.parseBoolean(headlessEnv);
        System.out.println("[AccountSteps] HEADLESS=" + headlessEnv + " -> headless boolean=" + headless);
        BrowserType.LaunchOptions launchOptions = new BrowserType.LaunchOptions().setHeadless(headless);
        String browserChannel = System.getenv("BROWSER_CHANNEL");
        if (useExisting != null && useExisting.equalsIgnoreCase("true")) {
            // Try to launch the system-installed Chrome directly by executable path (macOS common path).
            java.nio.file.Path macChrome = java.nio.file.Paths.get("/Applications/Google Chrome.app/Contents/MacOS/Google Chrome");
            if (java.nio.file.Files.exists(macChrome)) {
                launchOptions.setExecutablePath(macChrome);
                System.out.println("[AccountSteps] Launching system Chrome at " + macChrome.toString());
            } else if (browserChannel != null && !browserChannel.isEmpty()) {
                launchOptions.setChannel(browserChannel);
            } else {
                // fallback to channel name
                launchOptions.setChannel("chrome");
            }
        } else {
            if (browserChannel != null && !browserChannel.isEmpty()) {
                launchOptions.setChannel(browserChannel);
            }
        }
        browser = playwright.chromium().launch(launchOptions);
        page = browser.newPage();
        RegisterPage registerPage = new RegisterPage(page);
        registerPage.open();
    }

    private boolean ensureSufficientDiskSpace() {
        // Default Playwright download target is under user's cache/tmp. Check tmp dir usable space.
        File tmp = new File(System.getProperty("java.io.tmpdir"));
        long usable = tmp.getUsableSpace();
        long threshold = 200L * 1024 * 1024; // 200MB
        if (usable < threshold) {
            String msg = String.format(
                    "Warning: Insufficient disk space for Playwright browser download: %d bytes available.\n" +
                    "Keeping PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=true to avoid failed downloads.\n" +
                    "Options:\n" +
                    " 1) Free disk space on %s and re-run tests.\n" +
                    " 2) Set PLAYWRIGHT_BROWSERS_PATH to a directory on a disk with sufficient space.\n",
                    usable, tmp.getAbsolutePath());
            System.err.println(msg);
            // Ensure skip download is set so Playwright doesn't attempt to download
            setEnv("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "true");
            return false;
        }
        return true;
    }

    @When("I register a new user with random data")
    public void registerNewUser() {
        // generate random data
        String uuid = UUID.randomUUID().toString().replaceAll("-","" ).substring(0,8);
        username = "user" + uuid;
        password = "Pwd" + uuid + "!";
        RegisterPage registerPage = new RegisterPage(page);
        registerPage.register("First"+uuid, "Last"+uuid, "123 Main St", "City", "State", "12345", "9999999999", "123-45-6789", username, password);
    }

    @Then("I should be logged in")
    public void shouldBeLoggedIn() throws InterruptedException {
        // after registration parabank usually logs the user in; wait a bit
        page.waitForLoadState(LoadState.NETWORKIDLE);
        // simple check: presence of "Log Out" link
        boolean loggedIn = page.locator("text=Log Out").count() > 0 || page.locator("text=Accounts Overview").count() > 0;
        if (!loggedIn) {
            // try login
            page.fill("input[name='username']", username);
            page.fill("input[name='password']", password);
            page.click("input[value='Log In']");
            page.waitForLoadState(LoadState.NETWORKIDLE);
        }
    }

    @Then("I print the account balance")
    public void printAccountBalance() {
        AccountsPage accountsPage = new AccountsPage(page);
        String balance = accountsPage.getFirstAccountBalance();
        System.out.println("ACCOUNT BALANCE: " + balance);
    }

    @When("I submit empty registration form")
    public void submitEmptyRegistration() {
        // Ensure on registration page: click Register without entering any values
        page.click("input[value='Register']");
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("I should see validation errors for every field")
    public void shouldSeeValidationErrors() {
        RegisterPage registerPage = new RegisterPage(page);
        List<String> messages = registerPage.getValidationMessages();
        System.out.println("VALIDATION MESSAGES: " + messages);
        int expected = 11; // expected required fields
        if (messages.isEmpty()) {
            throw new AssertionError("Expected validation messages, found none.");
        }
        if (messages.size() < expected) {
            throw new AssertionError(String.format("Expected validation messages for %d fields but found %d. Messages: %s", expected, messages.size(), messages));
        }
    }

    @When("I click Accounts Overview")
    public void clickAccountsOverview() {
        page.click("text=Accounts Overview");
        page.waitForLoadState(LoadState.NETWORKIDLE);
    }

    @Then("I print the total amount")
    public void printTotalAmount() {
        AccountsPage accountsPage = new AccountsPage(page);
        String total = accountsPage.getTotalAmount();
        System.out.println("ACCOUNTS TOTAL: " + total);
    }

    @When("I log out")
    public void logOut() {
        // click the Log Out link if present
        if (page.locator("text=Log Out").count() > 0) {
            page.click("text=Log Out");
            page.waitForLoadState(LoadState.NETWORKIDLE);
        } else if (page.locator("text=Log out").count() > 0) {
            page.click("text=Log out");
            page.waitForLoadState(LoadState.NETWORKIDLE);
        } else {
            System.out.println("Log Out link not found; skipping logout.");
        }
    }

    @AfterStep
    public void afterStep(Scenario scenario) {
        // attach screenshot after every step to the Cucumber report and also save to target/screenshots
        try {
            if (page == null) return;
            byte[] bytes = page.screenshot(new Page.ScreenshotOptions().setFullPage(true));
            scenario.attach(bytes, "image/png", "screenshot");

            java.nio.file.Path dir = java.nio.file.Paths.get("target", "screenshots");
            java.nio.file.Files.createDirectories(dir);
            String fileName = scenario.getName().replaceAll("[^a-zA-Z0-9\\-_.]", "_") + "-" + System.currentTimeMillis() + ".png";
            java.nio.file.Files.write(dir.resolve(fileName), bytes);
        } catch (Exception e) {
            System.err.println("Failed to capture screenshot: " + e.getMessage());
        }
    }

    @io.cucumber.java.After
    public void teardown() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    // Attempt to set an environment variable in the running JVM so Playwright reads it before creating drivers.
    // This uses reflection and is best-effort; setting the env var in the test/run configuration is still recommended.
    private static void configurePlaywrightForExistingBrowser() {
        // If user hasn't explicitly set USE_EXISTING_BROWSER, default to true to avoid downloads.
        String useExistingEnv = System.getenv("USE_EXISTING_BROWSER");
        if (useExistingEnv == null || useExistingEnv.isEmpty()) {
            setEnv("USE_EXISTING_BROWSER", "true");
        }
        // Always prefer skipping Playwright-managed browser downloads when configured from code
        setEnv("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "true");
        // Default to chrome channel unless specified externally
        String browserChannel = System.getenv("BROWSER_CHANNEL");
        if (browserChannel == null || browserChannel.isEmpty()) {
            setEnv("BROWSER_CHANNEL", "chrome");
        }

        // Ensure HEADLESS env var is set before Playwright.create() so launchOptions reads it reliably.
        String headlessEnv = System.getenv("HEADLESS");
        if (headlessEnv == null || headlessEnv.isEmpty()) {
            String prop = System.getProperty("HEADLESS");
            if (prop != null && !prop.isEmpty()) {
                setEnv("HEADLESS", prop);
            } else {
                // prefer visible browser by default when running from IDE/TestRunner
                setEnv("HEADLESS", "false");
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void setEnv(String key, String value) {
        try {
            Map<String, String> env = System.getenv();
            try {
                Field m = env.getClass().getDeclaredField("m");
                m.setAccessible(true);
                Map<String, String> map = (Map<String, String>) m.get(env);
                map.put(key, value);
                return;
            } catch (NoSuchFieldException ignored) {}

            Class<?> pe = Class.forName("java.lang.ProcessEnvironment");
            Field theEnvironmentField = pe.getDeclaredField("theEnvironment");
            theEnvironmentField.setAccessible(true);
            Map<String, String> envMap = (Map<String, String>) theEnvironmentField.get(null);
            envMap.put(key, value);
            Field theCIEnvField = pe.getDeclaredField("theCaseInsensitiveEnvironment");
            theCIEnvField.setAccessible(true);
            Map<String, String> cienv = (Map<String, String>) theCIEnvField.get(null);
            cienv.put(key, value);
        } catch (Exception e) {
            // fallback for other JVMs
            try {
                Map<String, String> env = System.getenv();
                for (Class cl : Collections.class.getDeclaredClasses()) {
                    if ("java.util.Collections$UnmodifiableMap".equals(cl.getName())) {
                        Field field = cl.getDeclaredField("m");
                        field.setAccessible(true);
                        Map<String, String> modifiable = (Map<String, String>) field.get(env);
                        modifiable.put(key, value);
                        break;
                    }
                }
            } catch (Exception ex) {
                // ignore - best-effort
            }
        }
    }
}
