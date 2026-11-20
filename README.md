# CaPera POS

A point-of-sale system for cafés, written in Java with JavaFX. Staff ring up orders and run the cash drawer; admins manage the menu, people, sales history and settings. Everything is saved locally as CSV files in the `data/` folder, so it runs without a database or internet connection.

*Legends are born this day.*

## Developers

![Our team](assets/team.png)

| # | Name | Role |
|---|---|---|
| 01 | Revel | Founder |
| 02 | Elijah | Founder |
| 03 | Sean | Founder |
| 04 | Rain | Founder |

---

## Contents

- [Running the app](#running-the-app)
- [Before and after](#before-and-after)
- [First-time setup](#first-time-setup)
- [Screens](#screens)
  - [Sign-in](#sign-in)
  - [Staff app](#staff-app): POS, Sales
  - [Admin app](#admin-app): Reports, History, Inventory, Accounts, Settings
- [Features in detail](#features-in-detail)
- [Data files](#data-files)
- [Project structure](#project-structure)
- [Tests](#tests)
- [Developers](#developers)

---

## Running the app

Requirements: **JDK 21** and **Maven**. JavaFX 21 is downloaded by Maven.

```bash
mvn javafx:run      # start the app
mvn test            # run the automated tests
```

The app reads and writes the `data/` folder in the directory you start it from.

**Trying the setup screens safely:**

```bash
mvn javafx:run -Djavafx.args=--preview-setup
```

This runs the real first-time setup against a throwaway folder, `target/setup-preview/`, which is emptied on every launch. Your `data/` folder is never opened, and the window title starts with "[Setup preview]". After finishing setup you can sign in with the accounts you just created and explore. `mvn clean` deletes the preview folder.

**First launch:** if there is no `data/settings.csv`, the [first-time setup](#first-time-setup) opens instead of the sign-in screen. On a brand-new install the only account is `admin` / `admin123`; setup makes you replace it with your own admin login.

---

## Before and after

**Before** is the project as of commit `0bb0698` ("Maangas"). **After** is the current version.

### At a glance

| Area | Before | After |
|---|---|---|
| **Accounts** | One app for everyone; per-account permission checkboxes (Tender, History, Catalog, Settings) | Two separate apps: **Staff** (POS + Sales) and **Admin** (Reports, History, Inventory, Accounts, Settings). The role decides access |
| **Default login** | `admin` / `admin123` stays forever | Setup replaces it with the owner's own admin login |
| **First run** | Straight to sign-in | Six-step setup: business, theme, accounts, menu, categories & products, tour |
| **Branding** | "CaPera" hard-coded | Business name and logo chosen in setup/Settings; shown in the top bar, window title, sign-in screen, receipts and shift reports |
| **Look** | One brown theme in a CSS stylesheet | Four themes: Espresso, Latte (light), Matcha, Midnight. They switch live. All styling is Java (inline `setStyle`); no CSS files |
| **Ordering** | Product + quantity only | Drink **options** (size, temperature, sugar, add-ons) with prices, an order **note**, and an **edit** dialog for any line in the order |
| **POS menu** | Categories wrap onto several rows; click to add | One scrollable row of categories, **search or scan a SKU + Enter** to add, low-stock / sold-out badge |
| **Cash drawer** | Fixed ₱5,000 float; "expected in drawer" for the day | **Shifts**: opening cash entered at the first sale, **Close Shift** with counted cash, over/short, and a printable shift report |
| **History** | Today only | Admins pick **any day**; staff see today's sales as "Sales" |
| **Reports** | None | **Reports** screen: any date range, net sales, orders, average ticket, discounts, best sellers, sales by category, busiest hours, CSV export |
| **Categories** | Five built into the code | Owners **add, rename, re-icon and remove** categories |
| **Inventory** | Add/edit products, export CSV | Also: category manager, suggested SKUs, **CSV import** (update + add), stock rules shared by every product option |
| **Data tools** | Export products only | Export all orders, export/import products, **one-click ZIP backup** |
| **Staff management** | Add / remove with permission checkboxes | Add / remove, **reset PIN**, role picker; you can't remove yourself or the last admin |
| **Receipts** | Item, quantity, price | Also options and notes, business name; separate **shift report** slip |
| **Touch use** | 32 px icon buttons | 44 px buttons and keyboard-friendly cards |
| **Tests** | 3 test classes | 8 test classes, 39 tests, covering money math, carts, shifts, reports, accounts, categories, import, settings and backups |

### Screen by screen

| Screen | Before | After |
|---|---|---|
| Setup | — | New: guided first-run wizard |
| Sign-in | "Sign In to CaPera" card, username, password with show/hide | Same card; shows the business's own name and logo and follows the theme |
| POS (staff) | Menu grid + current order | Options picker, edit dialog for order lines, notes, SKU scan, low-stock badge, single-row categories, bigger touch targets |
| Payment | Cash keypad, quick-cash chips, SC/PWD | Same, with options and notes listed per item |
| Sales (staff) | (History screen, shared) | Today's orders and receipts, live cash drawer, **Close Shift** |
| More (staff) | — | Profile with **profile picture** (hover it, click the pencil), today's sales and **change password**, theme cards, printer status, system info, Quick Guide (staff screens only) |
| Sign-in: forgot password | — | Staff send a **reset ticket**; admins see it at the top of Accounts ("Accounts (n)" in the nav) and reset or dismiss it |
| History (admin) | Today's orders, void, drawer audit | Any day via date picker, void, reprint; drawer card is read-only for admins |
| Reports (admin) | — | New |
| Inventory (admin) | Products table, add/edit, export | Plus category manager and SKU suggestions |
| Accounts (admin) | Part of the "More" screen | Its own screen with reset PIN |
| Settings (admin) | Part of the "More" screen (app info, printer) | Business name/logo, theme cards, printer, import/export/backup, System Info panel, Quick Guide, re-run setup |

---

## First-time setup

A full-window wizard with a step list on the left. Each step saves as you go, and nothing is deleted unless you choose to.

1. **Your Business**: business name and logo (PNG, JPG or GIF). The logo is copied into `data/` and shown in a circle.
2. **Look & Feel**: four theme cards, each with a small mock-up of the POS in that theme's colours. Clicking one restyles the whole app straight away.
3. **Accounts**: explains Staff vs Admin. Create your own admin login (this removes `admin`/`admin123`) and, optionally, the first staff account.
4. **Menu**: two cards to pick from:
   - *Keep the current menu* / *Start with the sample café menu*: shows the categories and first items with prices.
   - *Start with an empty menu*: only offered while no sales have been recorded, so history is never lost.
5. **Categories & Products** (optional): add, rename and re-icon categories; quick-add products with an automatic SKU.
6. **Tour**: the Quick Guide. Switch between the Staff and Admin app, pick a screen from the list on the left, and its details show on the right.

The last page opens with a "You're ready to open" banner beside the business logo, name and theme. Below it are counts of admin accounts, staff accounts, categories and products, and a "Before you open" box that appears only when there are no staff accounts or the menu is empty. It ends with a four-step first day for staff and for admins.

Setup can be run again from **Settings → Run First-Time Setup Again**.

---

## Screens

### Sign-in

A card over the coffee photo with the business logo, "Sign In to *business name*", username and password fields (with a show/hide-password eye button), and Enter-to-sign-in. It follows the chosen theme. Staff land on **POS**; admins land on **Reports**.

### Staff app

Navigation: **POS · Sales · Inventory · More**. Staff can sell and close the shift. They can view Inventory but cannot change it (it is marked VIEW ONLY). They also cannot change accounts or settings, and cannot void sales.

#### POS

- **Menu (left)**
  - Search box: type a name or SKU, or **scan a barcode** that types the SKU, then press Enter. An exact SKU match is added; otherwise the first result. The box clears for the next scan.
  - Amber **stock badge** (e.g. "1 low • 2 sold out"); hover to see which items.
  - **Category chips** in one row that scrolls sideways (mouse wheel works).
  - Product cards with picture, description, price, and "N left" / "Sold out" labels.
- **Options picker**: tapping a drink opens size, temperature, sugar and add-on chips with prices, a note field, and a running total ("Add to Order • ₱200.00").
- **Double-tap to quick add**: double-tapping a product card adds one to the Current Order straight away, with the first choice of each pick-one option and no add-ons.
- **Current Order (right)**
  - Dine-In / Takeout toggle and the next order number.
  - Each line shows its options and note, − / + quantity, ✎ **Edit** (or double-click), and × remove.
  - **Edit dialog**: product description, price, SKU and stock; change options, note and quantity (limited to the stock that's actually left). Editing a line into an exact copy of another merges the two.
  - **SC/PWD discount** checkbox (VAT-exempt, then 20 % off), subtotal, VAT 12 % (included) or the SC/PWD deductions, total, **Proceed to Checkout**.
- **Start Shift**: the first time POS opens with no open shift, staff enter the opening cash (default ₱5,000).

#### Payment

Total due, a badge saying whether the SC/PWD discount from the Current Order applies, cash entry with an on-screen keypad and quick-cash chips (exact, next ₱100 / ₱500 / ₱1,000), and a live change-due box. Completing payment replaces the form in the same tab with two panels of the same size side by side: totals and change due on the left, and the receipt preview on the right, which scrolls when the order is long. **Print Receipt** prints straight to the default printer, and **New Order** (Enter) starts the next sale.

#### Sales

- Today's net sales, orders, average ticket and voids.
- Transactions log with search; select an order to see its lines (with options and notes) and **reprint the receipt**.
- **Cash drawer • current shift**: who opened it and when, opening float, cash sales, SC/PWD discounts, **expected in drawer**.
- **Close Shift**: enter the counted cash; it shows *Balanced* / *Over ₱x* / *Short ₱x* live, saves the shift, and opens the printable **shift report**.

### Admin app

Navigation: **Reports · History · Inventory · Accounts · Settings**. Admins never ring up sales.

#### Reports

- Date presets (**Today, Last 7 Days, Last 30 Days, This Month**) or any From/To dates.
- Cards: net sales, orders (with voids), average ticket, discounts given.
- **Best Sellers** (top 10 by quantity, with revenue), **Sales by Category**, **Busiest Hours**, each with bar charts.
- **Export Orders CSV**: one row per item, including options, for the chosen range.

#### History

- **Date picker** for any past day (future days are disabled) and search by order ID or cashier.
- Order details, **reprint receipt**, and **Void Order**. Voided items go back into stock, and the order is kept and marked VOIDED.
- Read-only view of the current shift's drawer.

#### Inventory

- Stats: total items, live on POS, sold out, low stock (with names).
- Category chips with counts, search, and a table of products with price, stock, low-stock level, status and an **On POS** switch.
- **Add / Edit Product**: name, SKU (suggested automatically, e.g. `COF-012`), category, price, description, picture, stock, low-stock alert level, show on POS.
- **Categories** manager: rename inline, change icon, add new, remove (blocked while the category still has products).
- **Export CSV**.

#### Accounts

- Every account with role badge (ADMIN / STAFF); "You" marks your own.
- **Reset PIN** and **Remove**. You can't remove yourself, and the last admin can't be removed.
- **Add Someone**: username, password/PIN (at least 4 characters), role.

#### Settings

- **Name & Logo**: change the business name, choose or reset the logo.
- **Theme**: four compact theme cards; hover for a description.
- **Import, Export & Backup**: back up all data to a ZIP; export all orders; export products; **import products** from CSV (matching SKUs are updated, new SKUs added, unknown categories created, and bad rows listed with the reason).
- **Receipt printer**: default printer and status, with *Check again*.
- **System Info**: version (with Java and JavaFX), the data folder in use with order and shift counts, accounts and menu size, and today's sales and shift. Its header has **Quick Guide** (the tour cards in a pop-up) and **Run Setup Again**.
- **Receipt printer** stretches to line up with the left column and explains how to switch printers.

---

## Features in detail

### Money and tax

- Prices include **12 % VAT**; the VAT portion is shown on the cart, payment screen and receipt.
- **SC/PWD discount** (RA 9994 / RA 10754): the VAT is removed first, then 20 % is taken off the VAT-exclusive amount. The receipt lists both lines and blank *SC/PWD ID* and *Name* lines to fill in.
- All amounts use `BigDecimal` with two decimals, so there are no rounding surprises.

### Drink options

Options come from `data/options.csv` (group, pick-one or pick-many, name, price, which categories). The defaults:

| Group | Choices | Applies to |
|---|---|---|
| Size *(pick one)* | Regular, Large +₱30 | Coffee, Non-Coffee |
| Temperature *(pick one)* | Hot, Iced +₱10 | Coffee |
| Sugar *(pick one)* | 100 %, 50 %, No sugar | Non-Coffee |
| Add-ons *(pick any)* | Extra shot +₱40, Oat milk +₱35, Whipped cream +₱20, Pearls +₱25 | Varies |

The option price is added to the item price. Stock is counted per product, so a Large and a Regular Latte share the same stock limit. There is no in-app options editor yet; edit the CSV file to change them, and add a new category's ID to a row so its products get that option.

### Shifts and the cash drawer

A shift is opened with the cash counted into the drawer at the first sale and closed by staff with the cash counted at the end. **Expected cash = opening float + completed cash sales during the shift** (voided orders are not counted). The closing count, expected amount and over/short are saved, and the shift report can be printed or reprinted later.

### Themes

The project is **Java only**: there are no `.css` files. All styling is inline JavaFX styling (`setStyle`), applied by the `Styles` class inside `Main/POSCAFE.java`:

- Each style rule is one line of Java, e.g. `rule(is("btn-primary", ":hover"), "-fx-background-color: -accent-hover;")`, matched against a node's style classes, its state (hover, pressed, focused, selected, disabled) and its ancestors (an icon inside a selected chip).
- `Styles` styles every node when it appears, restyles it when its classes or state change, and watches every new window, including dialogs, drop-downs, the date picker and tooltips.
- Colours are variables (`-canvas`, `-card`, `-peach`, `-cream`, …). Each `Theme` in `POSCAFE.java` lists its colours in Java, and `Styles` declares them on every window's root, so switching themes only restyles the roots.
- Any style a screen sets itself with `setStyle` is kept and always wins over the rules.

### Receipts

Printed through the system's default printer and scaled to fit receipt paper. They include the business name, order number, type, date, cashier, each item with its options and notes, subtotal, VAT or SC/PWD lines, total, cash and change. Voided orders print with "*** VOIDED ***".

### Security

Passwords are stored as salted PBKDF2-SHA256 hashes (120,000 iterations), never as plain text. The factory `admin`/`admin123` login is removed during setup.

---

## Data files

All in `data/`, created automatically:

| File | Contents |
|---|---|
| `settings.csv` | Business name, logo file, theme, setup finished |
| `accounts.csv` | Username, salt, password hash, role |
| `categories.csv` | Category id, name, icon |
| `products.csv` | SKU, name, category id, price, stock, low-stock level, on POS, description, picture |
| `options.csv` | Drink option groups, choices, prices, categories |
| `orders.csv` | Order id, time, cashier, cash tendered, status, type, SC/PWD |
| `order_lines.csv` | Order id, SKU, name, unit price (including options), quantity, options and note |
| `shifts.csv` | Shift id, opened by/at, opening float, closed by/at, counted and expected cash |
| `logo-*.png/jpg` | The uploaded business logo |
| `avatar-*.png/jpg/gif` | Staff profile pictures (linked to accounts in `settings.csv`) |
| `product-*.png/jpg/gif` | Pictures uploaded for products (Inventory → Add/Edit Product → Upload…) |
| `reset_requests.csv` | Open "forgot password" tickets from staff: username, time, note |

Files from older versions still load: missing columns get sensible defaults, and the old permissions column in `accounts.csv` is ignored.

---

## Project structure

```
src/main/java/
  Main/POSCAFE.java          App start, navigation, shared UI helpers, CSV storage, Settings, Themes, dialogs;
                             also Styles (all styling, no CSS files), Icons (SVG icon shapes), ImageCropper,
                             ImageDropZone and PictureButton as nested classes
  Login/LogInScreen.java     Sign-in screen; Account, Role and AccountStore
  Setup/SetupScreen.java     First-time setup wizard and the Quick Guide
  Menu/MenuScreen.java       POS menu grid, search/scan, category chips, stock badge
  Checkout/CheckoutScreen.java  Current order, item options/edit dialog, payment, Start Shift; Cart, CartLine
  More/MoreScreen.java       More (staff): profile, password, theme, printer, system info
  History/HistoryScreen.java Sales (staff) / History (admin); Order, OrderLine, OrderStore, Shift, ShiftStore, ReceiptPrinter
  Reports/ReportsScreen.java Reports screen; SalesReport
  Inventory/InventoryScreen.java  Inventory screen, category manager; Product, Category(Store), Option(Store), InventoryStore
  Admin/AccountsScreen.java  Accounts screen
  Admin/SettingsScreen.java  Settings screen, theme picker, data tools, backups
src/main/resources/
  fonts/, products/          Plus Jakarta Sans font, product pictures
  icons/LICENSE.txt          Licence for the Material Symbols icon shapes in POSCAFE.Icons
src/test/java/               JUnit 5 tests
docs/OOP-PILLARS.docx        Presentation script: the four pillars of OOP, screen by screen, with file:line citations
```

---

## Tests

`mvn test` runs 39 JUnit tests:

| Test class | What it checks |
|---|---|
| `OrderStoreTest` | VAT, SC/PWD math, change, stock deducted on sale and returned on void, old CSV rows, options saved |
| `CartTest` | Option prices, merging lines, shared stock limits, editing lines, notes |
| `ShiftStoreTest` | Expected cash, over/short, one open shift, reload, negative amounts rejected |
| `SalesReportTest` | Best sellers, category and hourly totals, voids excluded, empty ranges |
| `AccountStoreTest` | Password checks, roles, old files, last-admin protection, replacing the default admin, PIN reset |
| `CategoryAndImportTest` | Custom categories, removal rules, empty/sample menu, SKU suggestions, CSV import and round-trip |
| `SettingsTest` | Business name, theme, logo, setup flag, every theme defines every colour, every icon the screens use exists, ZIP backup |
| `DataFileTest` | CSV quoting and parsing |


