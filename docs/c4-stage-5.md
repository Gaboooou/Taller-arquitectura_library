## A1. Level 1: System Context

```plantuml
@startuml
!include <C4/C4_Context>

title Level 1: System Context Diagram for Project Library

Person(librarian, "Librarian", "Manages the book catalog, members, loans, overdue fees, and reservations.")
Person(operator, "Operator", "Queries registered member records from the command line.")

System(librarySystem, "Project Library", "Tracks books, registered members, active and overdue loans, and reservations.")

Rel(librarian, librarySystem, "Manages books, members, loans, and reservations")
Rel(operator, librarySystem, "Lists and looks up members")

SHOW_LEGEND()
@enduml
```
Project Library has two human roles and uses **no external systems**. The **Librarian** manages books, members, loans, and reservations, while the **Operator** queries member records from the terminal.

- **`MemberClientApp`**: It is **part of the library system** (an internal CLI container) because it lives in the same codebase, shares `member.proto`, and ships in the same distribution.
- **SQLite**: It is **part of the library system** (an internal data store) because the embedded `sqlite-jdbc` driver accesses a dedicated local file owned solely by this application, without an independent server.

---

## A2. Level 2: Container

```plantuml
@startuml
!include <C4/C4_Container>

title Level 2: Container Diagram for Project Library

Person(librarian, "Librarian", "Manages books, members, loans, and reservations.")
Person(operator, "Operator", "Runs the command-line client to inspect members.")

System_Boundary(librarySystem, "Project Library") {
    Container(browserUi, "Browser UI", "HTML, Bulma CSS, Vanilla JS", "Single-page web UI with tabs for books, members, loans, and reservations.")
    Container(cliClient, "Member CLI Client", "Java 21, gRPC Stub (MemberClientApp)", "Command-line tool that lists all members and fetches members by ID.")

    Container_Boundary(appJvm, "Library Application JVM (App)") {
        Container(restServer, "Javalin REST Server", "Java 21, Javalin 7.2.3 (Jetty 12)", "Serves static SPA files from classpath /public and exposes the REST API.")
        Container(grpcServer, "Member gRPC Server", "Java 21, gRPC Netty 1.85.1", "Exposes unary MemberService RPCs.")
    }

    ContainerDb(sqliteDb, "SQLite Database", "SQLite 3 (database.db)", "Persists books, members, loans, and reservations tables.")
}

Rel(librarian, browserUi, "Uses tabs and forms to manage library records", "HTTP / Web Browser")
Rel(restServer, browserUi, "Serves static SPA files (index.html, app.js) from /public", "HTTP, port 7070")
Rel(browserUi, restServer, "Calls REST endpoints for books, members, loans, and reservations", "HTTP and JSON, port 7070")
Rel(operator, cliClient, "Executes with optional member IDs", "CLI / stdio")
Rel(cliClient, grpcServer, "Calls ListMembers and GetMember", "gRPC and protobuf, port 50051")
Rel(restServer, sqliteDb, "Reads and writes books, members, loans, and reservations", "JDBC / SQL (ORMLite)")
Rel(grpcServer, sqliteDb, "Reads and writes members", "JDBC / SQL (ORMLite)")

SHOW_LEGEND()
@enduml
```

`Javalin REST Server` serves static SPA assets (`/public`) and JSON endpoints, sharing one JVM with gRPC.

- **Shared JVM/DB benefit:** Both servers share `MemberService` in memory with immediate SQLite consistency and one deployment unit.
- **Shared JVM/DB cost:** Resource contention or a JVM crash stops both APIs, and neither scales independently.

| C4 container | Compose service |
|---|---|
| Browser UI | None (host browser) |
| Javalin REST Server | `library` service |
| Member gRPC Server | `library` service |
| SQLite Database | `library-data` volume |
| Member CLI Client | `member-client` service (`tools` profile) |

---

## A3. Level 3: Component

```plantuml
@startuml
!include <C4/C4_Component>

title Level 3: Component Diagram for Library Application JVM

Container(browserUi, "Browser UI", "HTML, Bulma CSS, Vanilla JS", "Single-page web interface.")
Container(cliClient, "Member CLI Client", "Java 21, gRPC Stub (MemberClientApp)", "Command-line gRPC client.")
ContainerDb(sqliteDb, "SQLite Database", "SQLite 3 (database.db)", "Local relational file storing books, members, loans, and reservations.")

Container_Boundary(appJvm, "Library Application JVM (App)") {
    Component(bookController, "BookController", "Javalin handler", "Handles GET/POST /books and GET /books/{id}.")
    Component(memberController, "MemberController", "Javalin handler", "Handles GET/POST /members.")
    Component(loanController, "LoanController", "Javalin handler", "Handles GET/POST /loans, /loans/{id}/return, and /loans/overdue.")
    Component(reservationController, "ReservationController", "Javalin handler", "Handles GET/POST /reservations and /reservations/{id}/fulfill.")
    Component(memberGrpcService, "MemberGrpcService", "gRPC service adapter", "Implements MemberService unary RPCs.")

    Component(bookService, "BookService", "Java service", "Paginates catalog, creates books, and updates copy counts.")
    Component(memberService, "MemberService", "Java service", "Registers, lists, finds, and searches members.")
    Component(loanService, "LoanService", "Java service", "Manages book checkouts, returns, and overdue fee calculation.")
    Component(reservationService, "ReservationService", "Java service", "Creates reservations and fulfills them into loans.")
    Component(loanPolicy, "LoanPolicy", "Java domain policy", "Defines the 21-day loan period and daily overdue fee rate.")

    Component(bookDao, "BookDao", "ORMLite DAO", "Book persistence and SQL pagination (OrmliteBookDao).")
    Component(memberDao, "MemberDao", "ORMLite DAO", "Member CRUD and name search (OrmliteMemberDao).")
    Component(loanDao, "LoanDao", "ORMLite DAO", "Loan CRUD and transactions (OrmliteLoanDao).")
    Component(reservationDao, "ReservationDao", "ORMLite DAO", "Reservation CRUD and transactions (OrmliteReservationDao).")

    Component(database, "Database", "ORMLite ConnectionSource", "Initializes JdbcConnectionSource, creates tables, and seeds initial rows.")
}

Rel(browserUi, bookController, "Calls /books routes", "HTTP and JSON, port 7070")
Rel(browserUi, memberController, "Calls /members routes", "HTTP and JSON, port 7070")
Rel(browserUi, loanController, "Calls /loans routes", "HTTP and JSON, port 7070")
Rel(browserUi, reservationController, "Calls /reservations routes", "HTTP and JSON, port 7070")
Rel(cliClient, memberGrpcService, "Invokes MemberService RPCs", "gRPC and protobuf, port 50051")

Rel(bookController, bookService, "Lists pages, finds, and creates books", "Java call")
Rel(memberController, memberService, "Registers and lists members", "Java call")
Rel(memberGrpcService, memberService, "Registers, lists, gets, and searches members", "Java call")
Rel(loanController, loanService, "Checks out, returns, and lists loans", "Java call")
Rel(reservationController, reservationService, "Creates, lists, and fulfills reservations", "Java call")

Rel(bookService, bookDao, "Paginates, reads, creates, and updates books", "Java call")
Rel(memberService, memberDao, "Creates, reads, and searches members", "Java call")

Rel(loanService, loanDao, "Creates, reads, and updates loans in transactions", "Java call")
Rel(loanService, memberDao, "Reads member by ID", "Java call")
Rel(loanService, bookService, "Finds books, borrows, and returns copies", "Java call")
Rel(loanService, loanPolicy, "Calculates due dates and overdue fees", "Java call")

Rel(reservationService, reservationDao, "Creates, reads, and updates reservations", "Java call")
Rel(reservationService, memberDao, "Reads member by ID", "Java call")
Rel(reservationService, loanDao, "Creates loan on fulfillment", "Java call")
Rel(reservationService, bookService, "Finds books and borrows copies", "Java call")
Rel(reservationService, loanPolicy, "Calculates due dates", "Java call")

Rel(bookDao, database, "Uses ConnectionSource", "ORMLite / Java call")
Rel(memberDao, database, "Uses ConnectionSource", "ORMLite / Java call")
Rel(loanDao, database, "Uses ConnectionSource", "ORMLite / Java call")
Rel(reservationDao, database, "Uses ConnectionSource", "ORMLite / Java call")
Rel(database, sqliteDb, "Creates schema, seeds data, and executes SQL", "JDBC / SQL")

SHOW_LEGEND()
@enduml
```

The `Library Application JVM` comprises 15 components across HTTP handlers, the gRPC adapter, business services, domain policy, ORMLite DAOs, and database setup.

- **Most coupled component:** `ReservationService` has **6 arrows** (**1 incoming** from `ReservationController`; **5 outgoing** to `ReservationDao`, `MemberDao`, `LoanDao`, `BookService`, and `LoanPolicy`).
- **Cross-module DAO reads:** Both `LoanService` and `ReservationService` read member records directly via **`MemberDao`** (`findById`), bypassing `MemberService` (`ReservationService` also writes loans directly via `LoanDao`).