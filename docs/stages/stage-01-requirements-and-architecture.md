# Stage 1: Requirements and architecture

> **Note:** All stages have since been built. This guide stays as the record of Stage 1 and
> still has the one-time tool setup and GitHub steps. To run the finished app, see the main
> [README](../../README.md).

## What we built

No Java code yet, on purpose. Stage 1 produces the **plan** every later stage follows:

| File | What it is |
|---|---|
| `docs/01-requirements.md` | Every feature as a numbered rule (`FR-…`), the permission matrix, the ticket lifecycle and the first draft of the priority rules |
| `docs/02-architecture.md` | How the parts fit together, the layers, a walkthrough of one request, the folder plan and the API draft |
| `docs/adr/` | Five short records explaining big technical decisions and why |
| `docs/glossary.md` | Plain-language definitions; keep adding to it |
| `.gitignore`, `.gitattributes`, `.editorconfig` | Housekeeping files every professional repo has (explained below) |
| `backend/`, `frontend/` | Empty-for-now folders with a README saying what goes in them |

## Why this stage matters

Imagine building a house by starting with the kitchen tiles. Real software teams write down **who** uses the system, **what** each person may do, and **how** the parts connect before writing code, because changing a sentence is free and changing a database is not.

It also pays off in interviews. "Walk me through the design of something you built" is one of the most common questions. These documents are your answer, already written.

## Read these first (about 30 minutes)

1. `docs/01-requirements.md`. As you read, ask yourself whether each rule makes sense from the point of view of an employee, an agent and an admin.
2. `docs/02-architecture.md`, especially **section 3**, which follows one ticket from the browser to the database and back. If you understand that walkthrough, you understand the whole system.
3. Skim the five ADRs.

**Self-check.** Try answering these in your own words without looking:
- Why do we check permissions on the server even though the UI hides buttons?
- What's the difference between *severity* and *priority*?
- Why does an employee get **404** (not **403**) when opening someone else's ticket?
- What would go wrong if we sent the `Incident` entity straight to the browser?

(Answers: the browser can be bypassed · severity is the employee's experience, priority is the IT team's decision · a 403 would confirm the ticket exists · internal notes could leak to employees.)

---

## Part A: Install the tools (one time)

Install these now so Stage 3 goes smoothly. After each one, open a **new** terminal (Terminal on Mac, PowerShell on Windows) and run the check command.

| Tool | What it's for | Get it from | Check it worked |
|---|---|---|---|
| **Git** | Tracks every version of your code | git-scm.com | `git --version` |
| **Java 21 (JDK)** | Runs and compiles Java | adoptium.net, choose **Temurin 21 (LTS)** | `java -version` should say `21` |
| **Node.js (LTS)** | Runs the React tooling | nodejs.org, choose the **LTS** version | `node -v` and `npm -v` |
| **Docker Desktop** | Runs PostgreSQL in a container, so you don't have to install it directly | docker.com | `docker --version` |
| **IntelliJ IDEA** (free edition) | Editor for Java/Spring | jetbrains.com/idea | n/a |
| **VS Code** | Editor for React/TypeScript | code.visualstudio.com | n/a |

**Maven** (Java's build tool): IntelliJ IDEA already includes it, so you can build and run from IntelliJ without installing anything else. To use the `mvn` command in a terminal, install Maven 3.9+ (Mac: `brew install maven`; Windows: `winget install Apache.Maven` or download from maven.apache.org) and check with `mvn -v`.

> **If `java -version` shows an older version:** you have more than one Java installed. On Windows, search for "Edit environment variables" and make sure `JAVA_HOME` points to the Java 21 folder. On Mac, Temurin's installer usually handles this. Tell me what you see and we'll fix it.

Tell Git who you are (one time). Use the email address that's on your GitHub account:

```bash
git config --global user.name "Aaniya Dhakal"
git config --global user.email "you@example.com"
git config --global init.defaultBranch main
```

## Part B: Put the project on GitHub

1. **Unzip** `resolveit.zip` somewhere sensible, e.g. `Documents/projects/resolveit`.
2. On **github.com** → **+** (top right) → **New repository**
   - Name: `resolveit`
   - Description: `Enterprise IT incident management system: Java 21, Spring Boot, PostgreSQL, React`
   - **Public** (so recruiters can see it)
   - ⚠️ Leave **"Add a README"**, **.gitignore** and **license** all **unticked**. We already have them, and ticking them causes a conflict on your first push.
   - Click **Create repository**.
3. In a terminal, go into the project folder and push:

```bash
cd path/to/resolveit          # the folder that contains README.md
git init
git add .
git status                    # look: you should see README.md, docs/, backend/, frontend/, etc.
git commit -m "docs: add requirements, architecture and ADRs (Stage 1)"
git remote add origin https://github.com/YOUR-USERNAME/resolveit.git
git push -u origin main
```

What each command does:

| Command | Meaning |
|---|---|
| `git init` | Turns this folder into a Git repository (creates a hidden `.git` folder) |
| `git add .` | "Stages" all files, meaning it marks them to be included in the next snapshot |
| `git status` | Shows what's staged; use it constantly, it's always safe |
| `git commit -m "…"` | Saves a snapshot with a message describing it |
| `git remote add origin …` | Tells Git where your GitHub copy lives and nicknames it `origin` |
| `git push -u origin main` | Uploads your commits to GitHub; `-u` remembers this so next time `git push` is enough |

> **Sign-in prompt on push:** GitHub no longer accepts your account password in the terminal. The easiest fix is to let the browser sign-in window that Git for Windows / macOS shows handle it. If you only get a text password prompt, install the GitHub CLI and run `gh auth login`, or use **GitHub Desktop** instead of the terminal. All three work.

4. Refresh your GitHub page. You should see the README with the roadmap. Open `docs/01-requirements.md`: the **lifecycle diagram should render as a picture**, because GitHub draws Mermaid diagrams automatically.

### What are those housekeeping files?

- **`.gitignore`** lists files Git must never upload: build output, downloaded libraries, and above all `.env` files with passwords. It exists from day one so a secret can never slip into history, where it would be very hard to remove.
- **`.gitattributes`** stops Windows and Mac from fighting over invisible line-ending characters, which otherwise make every file look "changed".
- **`.editorconfig`** gives every editor the same indentation rules (4 spaces for Java, 2 elsewhere).
- **`LICENSE`** (MIT) says others may read and reuse the code. A repo with no license technically means "all rights reserved".

## Part C: Make it look professional on GitHub (2 minutes)

- On the repo page, click the ⚙️ next to **About** → add topics: `java`, `spring-boot`, `postgresql`, `react`, `typescript`, `rest-api`, `itsm`.
- Optional: pin the repo on your GitHub profile once a few stages are done.

---

## ✅ Stage 1 is done when…

- [ ] All six tools are installed and every check command prints a version (Java says 21)
- [ ] The repo is on GitHub, public, with the README showing
- [ ] The lifecycle diagram renders as a picture in `docs/01-requirements.md`
- [ ] You can answer the four self-check questions in your own words
- [ ] You've read the priority rules table and either agree or have noted changes you'd like

**Your turn:** reply with (1) any errors from the check commands, (2) your GitHub repo link, and (3) anything in the requirements you'd change. Disagreeing with a rule is good: it's your system. Once that's working, we move to **Stage 2: database design**, where we turn the requirements into tables, keys and relationships, with an ER diagram.

## Interview talking point from this stage

> "Before writing any code, I wrote numbered requirements and a permission matrix, and recorded key decisions as ADRs. For example, I chose a modular monolith over microservices because creating a ticket and writing its audit entry must happen in one database transaction, and a single developer gains nothing from distributed deployment. I also separated *severity*, which the employee reports, from *priority*, which IT decides, so the classification engine can use employee input without employees controlling the queue."
