# Running ResolveIT on Windows with VS Code

Every command below goes into **PowerShell**. You can use VS Code's built-in terminal:
**Terminal → New Terminal** (or `` Ctrl+` ``). To open a second terminal, click the **+** in the terminal panel.

## 1. Check your tools (one time)

```powershell
java -version      # must say 21
mvn -v             # must say Java version: 21
node -v            # v22 or newer
git --version
docker --version   # Docker Desktop must also be OPEN (whale icon in the taskbar)
```

If `mvn -v` shows an older Java, set `JAVA_HOME` to your Java 21 folder
(Start → "Edit the system environment variables" → Environment Variables), then open a new terminal.

## 2. Unzip and open in VS Code

```powershell
mkdir $HOME\Documents\projects -Force
Expand-Archive -Path "$HOME\Downloads\resolveit.zip" -DestinationPath "$HOME\Documents\projects"
cd $HOME\Documents\projects\resolveit
code .
```

When VS Code asks to install the **recommended extensions**, click **Install** (Java, Spring Boot,
Tailwind, Docker). If it asks whether you trust the folder, click **Yes**.

## 3. Create your settings file

```powershell
Copy-Item .env.example .env
```

Make a random secret for login tokens:

```powershell
$b = New-Object byte[] 48; [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($b); [Convert]::ToBase64String($b)
```

Open `.env` in VS Code and fill in:

| Line | What to put |
|---|---|
| `DB_PASSWORD=` | Any password, **letters and numbers only** (no `$` or `#`) |
| `JWT_SECRET=` | The long random text the command above printed |
| `ADMIN_EMAIL=` | Your email (or keep the example) |
| `ADMIN_PASSWORD=` | At least 12 characters |
| `DEMO_PASSWORD=` | A password for the demo accounts, e.g. `Demo12345` |

Save the file. It's git-ignored, so it won't be uploaded to GitHub.

## 4. Start the database

```powershell
docker compose up -d
docker compose ps        # STATUS should say "healthy" after a few seconds
```

## 5. Start the backend (terminal 1)

```powershell
cd backend
mvn spring-boot:run
```

The first run downloads libraries and takes a few minutes. It's ready when you see
`Started ResolveItApplication`. Leave this terminal running.

Check it in your browser: http://localhost:8080/swagger-ui.html

(Alternative: press **F5** in VS Code and pick **ResolveIT backend**.)

## 6. Start the frontend (terminal 2)

Open a second terminal (**+**), then:

```powershell
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** and log in:

| Who | Email | Password |
|---|---|---|
| Employee | `priya@demo.resolveit.dev` | your `DEMO_PASSWORD` |
| Agent | `jordan@demo.resolveit.dev` | your `DEMO_PASSWORD` |
| Admin | `admin@demo.resolveit.dev` | your `DEMO_PASSWORD` |

## 7. Run the tests

Stop the backend first (click its terminal, press `Ctrl+C`), then:

```powershell
cd $HOME\Documents\projects\resolveit\backend
mvn verify
```

Look for `BUILD SUCCESS`. The integration tests need Docker Desktop open.

## 8. Stopping and starting again

- Stop backend / frontend: `Ctrl+C` in each terminal
- Stop the database: `docker compose down` (from the `resolveit` folder). Your data is kept.
- Next time: `docker compose up -d`, then steps 5 and 6 (skip `npm install`)

## Fixes for common problems

| You see | Do this |
|---|---|
| `running scripts is disabled on this system` (when running npm) | `Set-ExecutionPolicy -Scope CurrentUser RemoteSigned`, answer `Y`, then retry |
| `docker: error during connect` | Open Docker Desktop and wait until it says it's running |
| `port is already allocated` / 5432 in use | You have another PostgreSQL installed. In `docker-compose.yml` change `"5432:5432"` to `"5433:5432"`, and in `.env` change the port in `DB_URL` to `5433` |
| `JWT_SECRET must be set...` | `.env` is missing or `JWT_SECRET` is empty/short (step 3) |
| `password authentication failed` | You changed `DB_PASSWORD` after the database was first created. Run `docker compose down -v` (this deletes database data) then `docker compose up -d` |
| Login page says "Cannot reach the server" | The backend isn't running (step 5) |
| Anything else | Copy the **first** red error lines and paste them into the chat |
