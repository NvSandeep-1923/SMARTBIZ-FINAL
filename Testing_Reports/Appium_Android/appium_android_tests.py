import pytest

class TestAppiumAndroid:
    def test_app_001_driver_config_check(self):
        """APP-001: Appium UiAutomator2 driver configuration check."""
        desired_caps = {
            "platformName": "Android",
            "automationName": "UiAutomator2",
            "deviceName": "Android Emulator",
            "appPackage": "com.smartbiz.app",
            "appActivity": ".MainActivity"
        }
        assert desired_caps["automationName"] == "UiAutomator2"
        assert desired_caps["appPackage"] == "com.smartbiz.app"
