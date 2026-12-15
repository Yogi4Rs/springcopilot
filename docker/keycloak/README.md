# Login server (Keycloak)

Keycloak shows the login page, checks passwords and issues the tokens the Classroom API accepts. It runs in Docker on your PC, outside the Kubernetes cluster, so resetting the cluster doesn't delete your users. Commands are for PowerShell, from the project root.

Users and password hashes (Argon2, salted) are in the Docker volume `springcopilot-keycloak_db`. The classroom database never holds a password.

## Start and stop

Create `docker/keycloak/.env` once. Git ignores it. The database keeps the password it first started with, so don't change or lose this file:

```powershell
$db = [guid]::NewGuid().ToString('N'); $admin = [guid]::NewGuid().ToString('N')
Set-Content docker/keycloak/.env "KEYCLOAK_DB_PASSWORD=$db`nKEYCLOAK_ADMIN_PASSWORD=$admin" -Encoding ascii
```

```powershell
docker compose -f docker/keycloak/compose.yaml up -d    # start; also starts with Docker from then on
docker compose -f docker/keycloak/compose.yaml stop     # stop, keeping the users
```

`docker compose down -v` **deletes every user**.

## Add a user

1. Open http://localhost:8082/admin and sign in as `admin`. The password is `KEYCLOAK_ADMIN_PASSWORD` in `docker/keycloak/.env`.
   This account manages Keycloak only. It can't sign in to the Classroom API.
2. Choose the **classroom** realm at the top left.
3. **Users > Create new user**: fill in the username, email, first name and last name, then **Create**.
4. **Credentials > Set password**: at least 12 characters. Leave **Temporary** on to make the person choose their own at first login.
5. **Role mapping > Assign role > Realm roles**: choose `viewer` or `admin`.

| Role | Can |
|---|---|
| `viewer` | Read |
| `admin` | Read, add, change and remove |

Five wrong passwords, or several in quick succession, lock an account for a minute, and longer if it continues.

A role change or a disabled account takes effect when the current token expires, within 5 minutes.

## Sign in to the API

Open Swagger UI (http://localhost:8081/swagger-ui.html), choose **Authorize**, tick `openid`, then **Authorize** again. If requests start returning `401`, the token has expired: authorize again.

## Back up and restore

A backup contains password hashes: keep it private. `backups/` is ignored by Git.

```powershell
New-Item -ItemType Directory -Force backups
docker exec springCopilotKeycloakDb pg_dump -U keycloak -Fc -f /tmp/keycloak.dump keycloak
docker cp springCopilotKeycloakDb:/tmp/keycloak.dump backups/keycloak.dump
```

Restore it, **replacing all current users**:

```powershell
docker stop springCopilotKeycloak
docker cp backups/keycloak.dump springCopilotKeycloakDb:/tmp/keycloak.dump
docker exec springCopilotKeycloakDb pg_restore -U keycloak -d keycloak --clean --if-exists --single-transaction /tmp/keycloak.dump
docker start springCopilotKeycloak
```

## Before anyone else uses it

This setup uses plain HTTP and is open to this PC only. For anything shared, add HTTPS and two-step login for admins.

`classroom-realm.json` is only read when the realm doesn't exist yet. Later changes are made on the admin page.
