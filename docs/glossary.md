# Glossary

Plain-language definitions of terms used in this project. Add to this file whenever you meet a new word. Explaining a term in your own words is the fastest way to actually learn it.

| Term | What it means in everyday language |
|---|---|
| **API** | A set of "doors" one program offers so other programs can ask it to do things. Our backend's API is the list of URLs the frontend can call. |
| **REST API** | A common style of web API: each URL names a *thing* (`/incidents/42`) and the HTTP method says what to do with it (`GET` = read, `POST` = create, `PATCH` = change part of it, `PUT` = replace, `DELETE` = remove). |
| **JSON** | A text format for sending data, e.g. `{ "title": "VPN down", "severity": "BLOCKING" }`. Both Java and TypeScript can read and write it. |
| **HTTP status code** | A 3-digit number in every response that says how it went: 2xx = success, 4xx = the caller did something wrong, 5xx = the server broke. |
| **Frontend** | The part that runs in the user's browser and draws the screens. |
| **Backend** | The part that runs on a server, holds the rules and talks to the database. |
| **Database / PostgreSQL** | Permanent storage organised into tables (like spreadsheets with strict rules). PostgreSQL is the specific database software we use. |
| **SQL** | The language used to ask a database for data: `SELECT * FROM incidents WHERE status = 'OPEN'`. |
| **Spring Boot** | A Java framework (a big toolkit plus conventions) that handles the plumbing of a web server, so we write only our own logic. |
| **Maven** | A Java build tool. It downloads the libraries we list in `pom.xml`, compiles the code, runs tests and packages the app. |
| **Dependency** | A library someone else wrote that our project uses, e.g. Spring Security. |
| **Layered architecture** | Splitting code into stacked layers (controller → service → repository), where each layer has one job and only calls the layer below it. |
| **Controller** | The class that receives HTTP requests for one area and hands the work to a service. |
| **Service** | The class that holds business rules. |
| **Repository** | The class that saves and loads one kind of entity from the database. With Spring Data JPA you often only write an *interface* and Spring writes the code for you. |
| **Entity** | A Java class that represents one database table. Each object is one row. |
| **DTO (Data Transfer Object)** | A simple class describing the exact data going in or out of the API, so we never accidentally expose internal fields. |
| **JPA / Hibernate** | The library that converts between Java objects and database rows, so we rarely write SQL by hand. |
| **Migration (Flyway)** | A numbered SQL file that changes the database structure (`V1__create_users.sql`). Flyway runs them in order and remembers which ones already ran. |
| **Authentication** | Proving *who you are* (logging in). |
| **Authorization** | Deciding *what you're allowed to do* once we know who you are. |
| **Role-based access control (RBAC)** | Authorization based on a user's role (Employee, Agent, Admin) instead of per-person permissions. |
| **JWT (JSON Web Token)** | A signed "ticket" the server gives you at login. You send it with every request; the server checks the signature to trust it without looking anything up. |
| **Hashing (BCrypt)** | Scrambling a password one way so it can be checked but never un-scrambled. We store the hash, never the password. |
| **Transaction** | A group of database changes that succeed together or fail together. There are never half-saved tickets. |
| **Dependency injection** | Instead of a class creating the objects it needs (`new IncidentRepository()`), Spring *hands them in* through the constructor. This makes classes easy to test, because in tests we hand in fakes. *(Explained in depth in Stage 3.)* |
| **Interface (Java)** | A list of methods a class promises to have, without saying how. Lets us swap implementations, e.g. many `PriorityRule` classes, one interface. |
| **Annotation (Java)** | A label starting with `@` (like `@RestController`) that tells Spring or other tools how to treat a class or method. |
| **Enum** | A type with a fixed list of values, e.g. `Priority { CRITICAL, HIGH, MEDIUM, LOW }`. |
| **Unit test** | A test of one small piece of code on its own, with no database or web server. Fast. |
| **Integration test** | A test that runs several pieces together (API + database) to check they work as a whole. |
| **Mockito / mock** | A fake object used in tests that pretends to be a real dependency, so a test can focus on one class. |
| **Swagger / OpenAPI** | A standard description of an API plus a web page where you can read and try every endpoint. |
| **Environment variable** | A setting given to a program from outside its code, e.g. `DB_PASSWORD`. Keeps secrets out of Git. |
| **ADR (Architecture Decision Record)** | A short note recording an important technical decision, the options considered and why one was chosen. |
| **Monolith / microservices** | A monolith is one deployable application; microservices split a system into many small independently deployed apps. |
| **CORS** | A browser rule that blocks a web page from calling a different server unless that server allows it. We'll configure it so our frontend may call our backend. |
| **Pagination** | Returning a list in pages (e.g. 20 at a time) instead of everything at once. |
