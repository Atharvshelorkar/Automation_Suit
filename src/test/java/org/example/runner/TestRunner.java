package org.example.runner;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;

/**
 * TestNG Cucumber runner equivalent to the provided example.
 *
 * Configure features, glue and plugins via the annotation below or via cucumber.properties.
 */
@CucumberOptions(
        features = "classpath:features",
        glue = "org.example.steps",
        plugin = {"pretty", "html:Reports/HTMLReport.html", "json:Reports/Jsonreport.json", "junit:Reports/JUnitreport.junit"}
)
public class TestRunner extends AbstractTestNGCucumberTests {

    static {
        if (System.getenv("HEADLESS") == null && System.getProperty("HEADLESS") == null) {
            System.setProperty("HEADLESS", "false");
        }
    }

}
