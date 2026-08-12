import os
import re

directory = r"C:\Users\91789\OneDrive\Desktop\SMARTBIZ - APP\app\src\main\java\com\smartbiz\app\ui\screens"

# Regex to match a literal $ sign followed by a number or string representation of a price, 
# but carefully avoiding Kotlin string interpolations like $var or ${var} unless they represent money.
# Actually, it's easier to just do it selectively based on the grep output.

files = [
    r"owner\CustomerListScreen.kt",
    r"customer\CustomerDashboardScreen.kt",
    r"billing\POSBillingScreen.kt",
    r"owner\InventoryScreen.kt",
    r"owner\OwnerDashboardScreen.kt",
    r"owner\ReportsScreen.kt"
]

for file in files:
    path = os.path.join(directory, file)
    with open(path, 'r', encoding='utf-8') as f:
        content = f.read()

    # Replacements
    # "$1,250.00" -> "₹1,250.00"
    content = re.sub(r'"\$([0-9,.]+)"', r'"₹\1"', content)
    # "$${String.format..." -> "₹${String.format..."
    content = re.sub(r'"\$\$\{', r'"₹${', content)
    # "$${product.price}" -> "₹${product.price}"
    content = re.sub(r'"\$\$\{', r'"₹${', content) # same as above
    content = re.sub(r'-\$0.00', r'-₹0.00', content)
    # "$totalOrders" is fine. "₹$totalValue" -> wait, "$$totalValue" -> "₹$totalValue"
    content = re.sub(r'"\$\$([a-zA-Z0-9_]+)"', r'"₹$\1"', content)

    with open(path, 'w', encoding='utf-8') as f:
        f.write(content)
print("Done")
