package com.testsigma.automator.drivers.web;

import com.testsigma.automator.constants.TSCapabilityType;
import com.testsigma.automator.drivers.WebDriverCapability;
import com.testsigma.automator.exceptions.AutomatorException;
import com.testsigma.automator.utilities.PathUtil;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.extern.log4j.Log4j2;
import org.json.JSONObject;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.remote.DesiredCapabilities;
import org.openqa.selenium.remote.RemoteWebDriver;
import io.github.bonigarcia.wdm.WebDriverManager;

import java.net.MalformedURLException;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@Log4j2
public class EdgeDriver extends WebDriver {

  public EdgeDriver() {
    super();
  }

  @Override
  protected void createDriverInstance(DesiredCapabilities desiredCapabilities) throws AutomatorException {
    EdgeOptions edgeOptions = new EdgeOptions();

    // Add headless mode if enabled
    if (settings.getHeadless() != null && settings.getHeadless()) {
      log.info("Running Edge in headless mode");
      edgeOptions.addArguments("--headless=new");
      edgeOptions.addArguments("--disable-gpu");
      edgeOptions.addArguments("--no-sandbox");
    }

    edgeOptions = edgeOptions.merge(desiredCapabilities);

    if (remoteServerURL != null) {
      remoteWebDriver = new RemoteWebDriver(remoteServerURL, edgeOptions);
    } else {
      remoteWebDriver = new org.openqa.selenium.edge.EdgeDriver(edgeOptions);
    }
  }

  @Override
  protected void setTestsigmaLabCapabilities() throws AutomatorException {
    super.setTestsigmaLabCapabilities();
  }

  @Override
  public void setHybridCapabilities() throws AutomatorException, MalformedURLException {
    super.setHybridCapabilities();
  }

  @Override
  protected void setBrowserSpecificCapabilities(List<WebDriverCapability> additionalCapabilitiesList)
      throws AutomatorException {
    JSONObject proxyOptions = new JSONObject();
    proxyOptions.put("proxyType", "system");
    capabilities.add(new WebDriverCapability(TSCapabilityType.AVOID_PROXY, proxyOptions));
  }

  @Override
  protected void setupWebDriverManager() {
    log.debug("Edge browser version from EnvironmentsSettings = " + settings.getBrowserVersion());

    WebDriverManager edgeDriver = WebDriverManager.edgedriver();
    String edgeDriverLocation = PathUtil.getInstance().getRootPath() + "/web-drivers";
    log.debug("edgeDriverLocation = " + edgeDriverLocation);
    edgeDriver.cachePath(edgeDriverLocation).setup();

    log.info("Downloaded EdgeDriver version = " + edgeDriver.getDownloadedDriverVersion());
    log.info("EdgeDriver downloaded location = " + edgeDriver.getDownloadedDriverPath());
  }
}
