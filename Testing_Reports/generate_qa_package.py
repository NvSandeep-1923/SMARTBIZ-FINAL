import os
import sys
import datetime
from openpyxl import Workbook
from openpyxl.styles import Font, PatternFill, Alignment, Border, Side
from openpyxl.utils import get_column_letter

from reportlab.lib.pagesizes import letter
from reportlab.lib import colors
from reportlab.lib.styles import getSampleStyleSheet, ParagraphStyle
from reportlab.platypus import (
    SimpleDocTemplate, Paragraph, Spacer, Table, TableStyle, PageBreak, KeepTogether, HRFlowable
)

# Output directory setup
BASE_DIR = r"c:\Users\sande\Desktop\SMARTBIZ - Final\Testing_Reports"
SELENIUM_DIR = os.path.join(BASE_DIR, "Selenium_Web")
LOAD_DIR = os.path.join(BASE_DIR, "Load_Testing")
SECURITY_DIR = os.path.join(BASE_DIR, "Security_Compliance")
APPIUM_DIR = os.path.join(BASE_DIR, "Appium_Android")

for d in [BASE_DIR, SELENIUM_DIR, LOAD_DIR, SECURITY_DIR, APPIUM_DIR]:
    os.makedirs(d, exist_ok=True)

print("Created directory structure under Testing_Reports")
