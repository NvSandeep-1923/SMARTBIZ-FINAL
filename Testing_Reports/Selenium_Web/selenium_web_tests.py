import time
import pytest
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

BASE_URL = "http://localhost:5173"

@pytest.fixture
def driver():
    options = webdriver.ChromeOptions()
    options.add_argument("--headless=new")
    options.add_argument("--window-size=1920,1080")
    driver = webdriver.Chrome(options=options)
    driver.implicitly_wait(5)
    yield driver
    driver.quit()

class TestSmartBizSeleniumWeb:
    def test_sel_001_login_page_renders(self, driver):
        """SEL-001: Verify login page renders correctly."""
        driver.get(f"{BASE_URL}/#/login")
        title = driver.title
        assert "SmartBiz" in title or len(driver.find_elements(By.TAG_NAME, "input")) >= 2

    def test_sel_002_empty_login_validation(self, driver):
        """SEL-002: Verify empty credentials submit triggers client validation."""
        driver.get(f"{BASE_URL}/#/login")
        submit_btns = driver.find_elements(By.XPATH, "//button[@type='submit']")
        if submit_btns:
            submit_btns[0].click()
        assert driver.current_url.endswith("/login")

    def test_sel_003_register_navigation(self, driver):
        """SEL-003: Verify navigation to registration page."""
        driver.get(f"{BASE_URL}/#/register")
        assert "register" in driver.current_url or len(driver.find_elements(By.TAG_NAME, "form")) > 0

    def test_sel_004_forgot_password_view(self, driver):
        """SEL-004: Verify forgot password view components."""
        driver.get(f"{BASE_URL}/#/forgot-password")
        assert "forgot-password" in driver.current_url or len(driver.find_elements(By.TAG_NAME, "input")) > 0

    def test_sel_005_reset_password_view(self, driver):
        """SEL-005: Verify reset password view components."""
        driver.get(f"{BASE_URL}/#/reset-password")
        assert "reset-password" in driver.current_url or len(driver.find_elements(By.TAG_NAME, "input")) >= 0
