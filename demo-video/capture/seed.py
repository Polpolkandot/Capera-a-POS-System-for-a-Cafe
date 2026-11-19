"""Writes a believable demo café into target/demo-capture/data (never the real data/ folder).

Usage: python3 demo-video/capture/seed.py
Accounts (owner / owner1234, maria / 1234) are added by Capture.java through the app's own AccountStore.
"""
import csv, datetime as dt, random, shutil, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT = ROOT / "target" / "demo-capture" / "data"
PHOTOS = ROOT / "demo-video" / "assets" / "photos"  # optional product photos, e.g. spanish-latte.jpg

rnd = random.Random(7)  # fixed seed: the same demo every run
if OUT.parent.exists():
    shutil.rmtree(OUT.parent)
OUT.mkdir(parents=True)

def write(name, rows):
    with open(OUT / name, "w", newline="", encoding="utf-8") as f:
        csv.writer(f, lineterminator="\n").writerows(rows)

write("settings.csv", [["businessName", "CaPera"], ["theme", "ESPRESSO"], ["setupDone", "true"]])
write("categories.csv", [["COFFEE", "Coffee", "coffee"], ["NON_COFFEE", "Non-Coffee", "emoji_food_beverage"],
                         ["PASTRIES", "Pastries", "bakery_dining"], ["DESSERTS", "Desserts", "cake"]])

# sku, name, category, price, stock, low, description, photo file in PHOTOS
products = [
    ("COF-001", "Spanish Latte", "COFFEE", 165, 60, 10, "Espresso, milk and sweet condensed milk.", "spanish-latte"),
    ("COF-002", "Americano", "COFFEE", 120, 50, 10, "Double espresso shot over hot water.", "americano"),
    ("COF-003", "Cappuccino", "COFFEE", 150, 50, 10, "Espresso, steamed milk and thick foam.", "cappuccino"),
    ("COF-004", "Caramel Macchiato", "COFFEE", 170, 40, 10, "Vanilla, milk, espresso and caramel drizzle.", "caramel-macchiato"),
    ("NCF-001", "Matcha Latte", "NON_COFFEE", 160, 35, 8, "Japanese matcha whisked with milk.", "matcha-latte"),
    ("NCF-002", "Milk Tea", "NON_COFFEE", 130, 6, 8, "Black tea with milk and brown sugar.", "milk-tea"),
    ("PAS-001", "Croissant", "PASTRIES", 95, 20, 5, "Flaky butter croissant, served warm.", "croissant"),
    ("PAS-002", "Ensaymada", "PASTRIES", 75, 18, 5, "Soft brioche with butter, sugar and cheese.", "ensaymada"),
    ("DES-001", "Basque Cheesecake", "DESSERTS", 185, 12, 3, "Burnt Basque cheesecake slice.", "cheesecake"),
]
rows = []
for sku, name, cat, price, stock, low, desc, photo in products:
    image = ""
    for ext in ("jpg", "jpeg", "png"):
        src = PHOTOS / f"{photo}.{ext}"
        if src.exists():
            image = f"product-demo-{photo}.{ext}"  # stored the way the Upload button stores pictures
            shutil.copy(src, OUT / image)
            break
    rows.append([sku, name, cat, f"{price:.2f}", stock, low, "true", desc, image])
write("products.csv", rows)

write("options.csv", [
    ["Size", "ONE", "Regular", "0.00", "COFFEE;NON_COFFEE"], ["Size", "ONE", "Large", "30.00", "COFFEE;NON_COFFEE"],
    ["Temperature", "ONE", "Hot", "0.00", "COFFEE"], ["Temperature", "ONE", "Iced", "10.00", "COFFEE"],
    ["Sugar", "ONE", "100% sugar", "0.00", "NON_COFFEE"], ["Sugar", "ONE", "50% sugar", "0.00", "NON_COFFEE"],
    ["Add-ons", "MANY", "Extra shot", "40.00", "COFFEE"], ["Add-ons", "MANY", "Oat milk", "35.00", "COFFEE;NON_COFFEE"],
    ["Add-ons", "MANY", "Pearls", "25.00", "NON_COFFEE"],
])

# Orders: six past days for Reports, and today up to now for the open shift in Sales.
weights = {sku: w for sku, w in zip([p[0] for p in products], [9, 4, 3, 4, 5, 3, 3, 3, 2])}
hours = [7, 8, 8, 8, 9, 10, 11, 12, 12, 13, 14, 15, 15, 16, 17, 18, 19]
now = dt.datetime.now().replace(microsecond=0)
today_open = now.replace(hour=6, minute=30, second=0)
orders, lines, n = [], [], 0

def add_order(when, cashier):
    global n
    n += 1
    oid = f"ORD-{n:06d}"
    total = 0
    for _ in range(rnd.choice([1, 1, 2, 2, 3])):
        sku = rnd.choices(list(weights), weights=list(weights.values()))[0]
        p = next(p for p in products if p[0] == sku)
        unit, opts = p[3], ""
        if p[2] == "COFFEE" and rnd.random() < 0.6:
            unit += 40 if rnd.random() < 0.5 else 30
            opts = "Large, Iced" if unit - p[3] == 40 else "Large, Hot"
        qty = rnd.choice([1, 1, 1, 2])
        lines.append([oid, sku, p[1], f"{unit:.2f}", qty, opts])
        total += unit * qty
    cash = next(c for c in (total, 200, 500, 1000, 2000, total + 500) if c >= total)
    orders.append([oid, when.isoformat(), cashier, f"{cash:.2f}", "COMPLETED", rnd.choice(["DINE_IN", "TAKEOUT"]), "false"])

for back in range(6, 0, -1):
    day = (now - dt.timedelta(days=back)).date()
    for _ in range(rnd.randint(28, 40)):
        when = dt.datetime.combine(day, dt.time(rnd.choice(hours), rnd.randint(0, 59), rnd.randint(0, 59)))
        add_order(when, rnd.choice(["maria", "jun"]))
span = max(60, int((now - today_open).total_seconds()) - 600)
for t in sorted(rnd.sample(range(300, span), k=min(14, span // 300))):
    add_order(today_open + dt.timedelta(seconds=t), "maria")
orders.sort(key=lambda o: o[1])
write("orders.csv", orders)
write("order_lines.csv", lines)
write("shifts.csv", [["SHIFT-0001", "maria", today_open.isoformat(), "5000.00", "", "", "", ""]])
print(f"demo data: {len(orders)} orders in {OUT}", file=sys.stderr)
