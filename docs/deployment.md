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

## Credential rotation

The historical database password must be treated as exposed. Back up and verify restoration first.
Stop backend and frontend, leaving postgres running:

    docker compose -f docker-compose.yml -f docker-compose.deploy.yml stop backend frontend
    docker compose exec postgres psql -U isaac_ai -d isaac_ai

At the psql prompt use:

    \password isaac_ai
    \q

Enter a new unique password at the hidden prompts. Update SPRING_DATASOURCE_PASSWORD in the private .env using a local editor, not a shell command containing the password. Keep permissions 600.
Recreate the services with the updated environment:

    docker compose -f docker-compose.yml -f docker-compose.deploy.yml up -d --force-recreate

Verify backend health, login and chat, then make another backup. If authentication fails, reconcile the database role password and .env before retrying. Never delete the volume to resolve a password mismatch.

## Security boundaries and limitations

All workspaces belong to one configured owner. Workspace separation is not multi-tenant authorization.
The session is in memory and is lost on backend restart. Tools require explicit recognized commands and workspace permission; mutations require separate approval. Repeated approval of the same action is rejected. The language model can still make inaccurate statements outside recognized commands.
Health checks verify application readiness, not successful model generation. Interrupted streams may not persist an assistant reply. There is no automatic backup schedule or encrypted backup storage. Keep the Docker runtime and Ollama available and update dependencies regularly.
