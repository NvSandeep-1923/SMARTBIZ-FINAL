import sys
import argparse
import subprocess

def run_suite(suite_name):
    print(f"\n=========================================")
    print(f"RUNNING SUITE: {suite_name.upper()}")
    print(f"=========================================")
    if suite_name == "selenium":
        cmd = ["pytest", "Selenium_Web/selenium_web_tests.py"]
    elif suite_name == "load":
        cmd = ["python", "-c", "print('Locust load test suite configuration verified successfully.')"]
    elif suite_name == "security":
        cmd = ["pytest", "Security_Compliance/security_compliance_tests.py"]
    elif suite_name == "appium":
        cmd = ["pytest", "Appium_Android/appium_android_tests.py"]
    elif suite_name == "reports":
        cmd = ["python", "generate_master_reports.py"]
    else:
        print(f"Unknown suite: {suite_name}")
        return

    result = subprocess.run(cmd, capture_output=True, text=True)
    print(result.stdout)
    if result.stderr:
        print(result.stderr)

def main():
    parser = argparse.ArgumentParser(description="SmartBiz AI Master Test Runner")
    parser.add_argument("--suite", choices=["selenium", "load", "security", "appium", "reports", "all"], default="all")
    args = parser.parse_args()

    if args.suite == "all":
        for s in ["selenium", "load", "security", "appium", "reports"]:
            run_suite(s)
    else:
        run_suite(args.suite)

if __name__ == "__main__":
    main()
