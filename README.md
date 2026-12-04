# USIU-Africa Cafeteria Pre-Order & Menu System

A desktop application that lets students order cafeteria food ahead of time, pay by M-Pesa or cash, and collect it when it is ready. Kitchen staff, cashiers and administrators each get their own screen.

Group project for **APT3040 – Object-Oriented Programming**, United States International University – Africa (USIU-Africa).

---

## Features

| Role | What they can do |
|------|------------------|
| **Customer** | Register and log in, browse the menu (search, categories, daily specials), build a cart, pay by M-Pesa (simulated) or cash, modify or cancel an order, view history and receipts, edit or close their account, get a pop-up when an order is ready |
| **Kitchen staff** | See the live queue of paid orders, start preparing, mark orders ready |
| **Cashier** | Confirm cash payments, hand over ready orders, pay out refunds for cancelled paid orders |
| **Admin** | Full CRUD for menu items, categories, daily specials and users; sales reports with a bar chart and best sellers; all orders with search, printing and CSV export |

Other details: passwords are salted and hashed (PBKDF2), orders are saved in database transactions, and every screen refreshes by itself when an order changes.

## Tech stack

- Java 17, Swing (JFrame based UI)
- NetBeans **Java with Ant** project
- MySQL / MariaDB through XAMPP, accessed with JDBC (MySQL Connector/J)

## Object-oriented design

The code follows the analysis and design models from our presentation (use case, class and activity diagrams).

| OOP concept | Where it appears |
|-------------|------------------|
| **Inheritance** | `User` (abstract) → `Customer`, `KitchenStaff`, `Cashier`, `Admin`; `Payment` (abstract) → `MpesaPayment`, `CashPayment`; `CrudPanel` (abstract) → the admin screens |
| **Abstraction** | Abstract classes `User`, `Payment` and `CrudPanel`; the `OrderListener` and `Refreshable` interfaces |
| **Polymorphism** | Login opens a different window depending on the user's role; payments are processed through the `Payment` type; one `OrderActionPanel` class serves the kitchen and the cashier |
| **Encapsulation** | Private fields with getters and setters in the model classes |
| **Composition** | An `Order` contains a list of `OrderItem` objects |
| **Enums** | `Role`, `OrderStatus` (with allowed transitions), `PaymentMethod`, `PaymentStatus` |

Design patterns used: **Singleton** (`DBConnection`, `OrderEventBus`), **DAO** (`UserDAO`, `MenuDAO`, `OrderDAO`), **Factory** (`UserFactory`, `PaymentFactory`), **Observer** (`OrderEventBus`).

## Project structure

```
src/cafeteria/
├── Main.java            Starts the program
├── model/               Classes from the class diagram (User, Order, Payment, ...)
├── dao/                 Database access (DBConnection, UserDAO, MenuDAO, OrderDAO, SchemaInitializer)
├── ui/                  Swing screens (LoginFrame, CustomerFrame, KitchenFrame, AdminFrame, ...)
└── util/                Helpers (PasswordUtil, Validator, Money, CsvExporter, Receipt, OrderEventBus)
database/cafeteria_db.sql   Optional: the same tables as SchemaInitializer creates
nbproject/                  NetBeans project settings
```

## How to run

1. Open the **XAMPP Control Panel** and start **MySQL**.
2. Clone the repository:
   ```
   git clone <repository-url>
   ```
3. In NetBeans choose **File → Open Project** and select the project folder.
4. Add the MySQL driver: right-click **Libraries → Add Library… → MySQL JDBC Driver** (or add the `mysql-connector-j` JAR).
5. **Clean and Build**, then **Run** (main class: `cafeteria.Main`).

The first start creates the database `cafeteria_db`, all tables and demo data automatically.

Database settings (host, user, password) are in `src/cafeteria/dao/DBConnection.java`. The XAMPP default is user `root` with an empty password.

If NetBeans does not recognise the folder as a project, create a new **Java with Ant → Java Application** project, copy `src/cafeteria` into its `src` folder and set the main class to `cafeteria.Main`.

## Demo accounts

| Role | E-mail | Password |
|------|--------|----------|
| Admin | admin@usiu.ac.ke | Admin@123 |
| Kitchen | kitchen@usiu.ac.ke | Kitchen@123 |
| Cashier | cashier@usiu.ac.ke | Cashier@123 |
| Customer | student@usiu.ac.ke | Student@123 |

These are demo accounts for testing only. Change the passwords before using the system anywhere real.

## Try the full flow

1. Log in as the **customer**, add food from *Menu*, open *My cart*, choose M-Pesa (any number such as `0712345678`) or Cash, and place the order.
2. Log in as the **cashier** → *Cash payments* → confirm the cash.
3. Log in as the **kitchen** → *Start preparing* → *Mark ready*.
4. As the cashier → *Collection* → *Mark collected*.
5. Log in as **admin** → *Reports* to see sales, the chart and best sellers.

## Notes and limitations

- M-Pesa is **simulated** with a confirmation dialog. A real version would use the Safaricom Daraja API.
- Deleting a menu item or user that already appears in orders archives or switches it off instead of erasing it, so past orders stay correct.
- The program needs MySQL running. If it shows a "database problem" message, check XAMPP and the JDBC library.

## Screenshots

_Add screenshots here (login, menu, cart, kitchen queue, admin reports)._

## License

Created for coursework at USIU-Africa. [Add a license if you plan to share it publicly.]
