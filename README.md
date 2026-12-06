# PawConnect — COE 418 Database Systems

A Java Swing + JDBC desktop application on top of the `pawconnect` MySQL database
(`sql/PawConnect.sql`). It lets non-expert shelter staff store, search and manipulate
the database, and gives expert users ready-made test queries and a SQL console.

## Setup (once)

1. **Get the code.** `git clone <repository URL>` (or download the ZIP from GitHub and unzip it).
2. **Create the database.** Open `sql/PawConnect.sql` in MySQL Workbench (MySQL 8.0.16+) and run
   the whole script (lightning-bolt button). It creates the schema, the sample data and the views.
3. **Open and run** — either editor works; the MySQL JDBC driver is already included in `lib/`.
   - **VS Code:** File > Open Folder > `PawConnect`. Install the *Extension Pack for Java* (Microsoft) if
     VS Code suggests it; it reads the Eclipse `.classpath`, so `src/` and the driver in `lib/` are picked
     up automatically. Open `src/pawconnect/Main.java` and click *Run* above `main`.
   - **Eclipse:** File > Import > General > Existing Projects into Workspace > select the `PawConnect`
     folder. Right-click `src/pawconnect/Main.java` > Run As > Java Application.
4. **MySQL login:** put your MySQL user and password in `db.properties` (default `root` / `root`).
   The app connects automatically; if that fails, a login window lets you correct the values.

Requires Java 17 or newer (the project is configured for Java 23).

## Screens

| Area | Screen | What it does |
|---|---|---|
| Overview | Dashboard | Counts (available, on hold, active adoptions, open applications, active alerts, volunteer hours), upcoming meet & greets, open applications, vaccinations due in 60 days |
| | Find an Animal | Search form (name LIKE, species, status, sex, age group, good with dogs/cats, arrival BETWEEN) combined with AND or OR; shows the generated SQL; side panel with medical, vaccination, bonding and application history |
| Adoptions | Animals, Adopters | Add / edit / delete |
| | Applications | Create applications, then workflow buttons: Mark under review, **Approve adoption**, Decline, Withdraw, **Record return** |
| | Meet & Greets, Bonded Pairs | Add / edit / delete (bonded pair IDs are ordered automatically to satisfy `animal_1_ID < animal_2_ID`) |
| | Adoption Alerts | Add / edit / delete, **Find matches** for one alert or all active alerts |
| Health | Medical Records, Vaccinations | Add / edit / delete |
| Volunteers | Volunteers, Activities, Volunteer Hours | Add / edit / delete (Volunteer Hours uses the composite key volunteer + activity) |
| Expert | Reports & Queries | 32 one-click queries from the script: selection/projection, AND/OR, LIKE, BETWEEN, IN, IS NULL, GROUP BY/HAVING, aggregates, nested (IN/NOT IN, ALL, ANY), NATURAL/OUTER/self joins, UNION, all six views, and the three integrity audits |
| | SQL Console | Run any single SQL statement (Ctrl+Enter) |

## Design notes (useful for the report)

- **Layers.** `pawconnect.db` (JDBC connection, queries, transactions, error translation),
  `pawconnect.logic` (business rules), `pawconnect.ui` (Swing screens). All user values go through
  `PreparedStatement` parameters, never string concatenation.
- **Generic data entry.** Each table is described once in `ui/crud/Specs.java` (columns, keys, field
  types, foreign-key dropdowns). `CrudPanel` and `FormDialog` generate the list, the form and the
  `INSERT` / `UPDATE` / `DELETE` statements from that description. Foreign keys are chosen from
  dropdowns, so users never type IDs; status columns use fixed lists matching the `CHECK` constraints.
- **IDs.** The schema has no `AUTO_INCREMENT` (IDs assigned explicitly, as in the lectures), so the
  app computes `MAX(id)+1` inside the insert transaction.
- **Adoption as a transaction.** `AdoptionService.approve` runs in one transaction: it locks the
  application and the animal with `SELECT ... FOR UPDATE`, checks the application is open, the animal
  isn't already adopted and has no active adoption, then sets the application to Approved (date, fee),
  the animal to Adopted, and optionally declines the animal's other open applications. Any failure
  rolls everything back. The lock stops two staff members adopting out the same animal at the same time.
  Returns work the same way (application gets return date/reason, animal becomes Available).
- **Bonded pairs.** Approving an adoption for an animal in a bonded pair shows a warning naming the partner.
- **Derived age.** Age is never stored. `AgeGroups` computes it from `date_of_birth`, or from
  `estimated_age` (months at arrival) plus the months since `arrival_date`. Groups: Young < 12 months,
  Adult 12–95 months, Senior ≥ 96 months. Unknown ages only match alerts with no age preference.
- **Alert matching.** SQL joins active alerts with the `AVAILABLE_ANIMALS` view on species and
  dog/cat friendliness; Java then filters by age group.
- **Constraint feedback.** MySQL error codes are translated into plain messages (duplicate key 1062,
  referenced row 1451, missing FK 1452, CHECK 3819, WITH CHECK OPTION 1369, and others), so the
  database constraints stay the final safeguard while users see what went wrong.

## Suggested demo (non-expert queries through the GUI)

1. Find an Animal → Species = Cat, Good with dogs → Search (conjunctive query); switch to OR (disjunctive).
2. Applications → select #4 (Rami → Pepper) → Approve adoption → Dashboard counts change.
3. Applications → select #3 (Lina → Cedar) → Record return → Cedar is Available again.
4. Adoption Alerts → Match all active alerts (Olive/Fig for Maya, Clover/Hazel for Sara, Sky for Karim…).
5. Volunteer Hours → Add the same volunteer + activity twice → duplicate-key message.
6. Animals → delete Cedar → refused because applications reference it (FK).
7. Bonded Pairs → Add Pepper + Pepper → rejected; Reports → run the integrity audits (0 rows).

Note: the demo changes are real (committed). Re-run `sql/PawConnect.sql` on a fresh schema to reset
the sample data (drop the `pawconnect` database first).
