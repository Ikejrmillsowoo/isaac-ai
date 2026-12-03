# Local deployment

This is a single-owner local installation, not a public or multi-user service.
Keep Ollama running natively on macOS and ensure llama3.2:3b and nomic-embed-text are installed.
Copy .env.example to .env if necessary, set the existing database password and a unique owner password (at least 12 characters), and keep .env private.
Changing the environment does not rotate an initialized PostgreSQL password.

## Backup first

From the repository root, run:

    bash scripts/backup-db.sh
    bash scripts/verify-restore.sh backups/<your-backup>.dump

The verification restores into a temporary database, checks the workspace table, and removes only that temporary database.
Store a protected copy of backups outside the machine. Dumps contain private data and are not encrypted by these scripts.

## Start

Stop the manually running frontend and backend first. Do not remove the database volume.
Run:

    docker compose -f docker-compose.yml -f docker-compose.deploy.yml up -d --build

Open http://localhost:8088 and sign in. The backend and frontend use the same origin.
Check logs with:

    docker compose -f docker-compose.yml -f docker-compose.deploy.yml logs --tail=100 backend frontend

Ollama must be reachable from the backend container at host.docker.internal:11434.
If using Colima, verify host connectivity before changing any Ollama bind address. Do not expose Ollama to an untrusted network.
ISAAC_DEPLOY_OLLAMA_URL can override the deployment endpoint.

## Stop

    docker compose -f docker-compose.yml -f docker-compose.deploy.yml stop

Never use down -v unless deliberately destroying the database.
The deployment uses local HTTP, so secure-cookie mode is not enabled. Do not publish it to the internet without TLS and a separate security review.

## Recovery

Verify the dump using the script above before restoring to a fresh database.
Do not restore over the live database. A production recovery requires stopping writes, preserving the existing database, restoring to a new database, and explicitly switching the application datasource after verification.
