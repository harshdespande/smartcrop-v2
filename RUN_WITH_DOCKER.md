# Run SmartCrop with Docker (Mac or Windows)

You only need Docker Desktop, Git and a text editor (VS Code). No Java, Node or MySQL install needed.

## 1. Install (once)
- Docker Desktop: https://www.docker.com/products/docker-desktop/
  - Windows: allow it to install/enable WSL 2 when asked, then restart. Virtualization must be ON in BIOS.
- Git: https://git-scm.com/downloads
- VS Code: https://code.visualstudio.com/

Start Docker Desktop and wait until it says "Engine running".

## 2. Get the code (once)
Accept the GitHub invite for harshdespande/smartcrop-v2, then in a terminal (Windows: PowerShell):

    git clone https://github.com/harshdespande/smartcrop-v2.git
    cd smartcrop-v2

## 3. Create your settings file (once)
Copy the template:

- Mac:      cp backend/.env.example backend/.env
- Windows:  Copy-Item backend\.env.example backend\.env

Make a JWT secret (works on Mac and Windows, uses Docker):

    docker run --rm alpine sh -c "head -c 48 /dev/urandom | base64 | tr -d '\n'"

Open backend/.env in VS Code and fill in:
- JWT_SECRET: the line printed by the command above
- DB_PASSWORD, DB_ROOT_PASSWORD, ADMIN_PASSWORD: your own passwords (no $ sign, no spaces)
- DATA_GOV_API_KEY: free key from data.gov.in (My Account)
- GEMINI_API_KEY: free key from aistudio.google.com/apikey

Never put backend/.env on GitHub or in screenshots.

## 4. (Optional) Start with a copy of someone's data
If you were sent smartcrop.sql, put it in the db/init folder BEFORE the first start.
It is loaded only when the Docker database is new. Without it, SmartCrop starts empty and fills
crops, the admin account, prices and chatbot knowledge by itself.

## 5. Start
    docker compose --env-file backend/.env up --build

The first build takes 5 to 15 minutes. Wait for "Started BackendApplication".
Open http://localhost:3000 and log in with ADMIN_EMAIL and ADMIN_PASSWORD
(or with the copied data's own accounts if you used step 4).

## Everyday use
- Stop: Ctrl + C, then: docker compose --env-file backend/.env down
- Start again (no rebuild): docker compose --env-file backend/.env up
- After pulling new code: docker compose --env-file backend/.env up --build
- Wipe the Docker database and start fresh: docker compose --env-file backend/.env down -v

## Problems
- "port is already allocated": something else uses 8080 or 3000. Stop it (for example a local
  "mvnw spring-boot:run" or another app) and start again.
- Backend says Access denied for user: you changed DB passwords after the first start.
  Run docker compose --env-file backend/.env down -v (wipes Docker data) and start again.
- Windows build error "mvnw: not found" or "\r": run git config --global core.autocrlf false,
  delete the folder, clone again.
