# Running on Kubernetes

For the cluster built into Docker Desktop (Settings > Kubernetes). Commands are for PowerShell, from the project root.

## First deployment

Start the login server first: see [docker/keycloak/README.md](../docker/keycloak/README.md). The API answers `401` to everyone until you have a user there.

```powershell
kubectl config use-context docker-desktop
kubectl apply -f k8s/namespace.yaml

# Database login, with a random password. Create it once: the database keeps the password it first started with.
$password = [guid]::NewGuid().ToString('N')
kubectl -n classroom create secret generic classroom-db --from-literal=username=classroom --from-literal=password=$password

kubectl apply -f k8s/postgres.yaml
kubectl -n classroom rollout status statefulset/classroom-db
kubectl apply -f k8s/app.yaml -f k8s/backup.yaml
kubectl -n classroom rollout status deployment/springcopilot
```

The API is at http://localhost:8081, with Swagger UI at http://localhost:8081/swagger-ui.html.

## Releasing a new version

Pushing to `main` publishes `1.0.<number>` to Docker Hub; the run's summary on GitHub shows the version. The cluster doesn't change until you do this:

1. Save a backup on your PC (see [Backups](#backups)).
2. Set the new version in `k8s/app.yaml`.
3. Apply it:
   ```powershell
   kubectl apply -f k8s/app.yaml
   kubectl -n classroom rollout status deployment/springcopilot
   ```
4. Commit `k8s/app.yaml`, so Git shows which version is deployed.

To go back, set the previous version in `k8s/app.yaml` and apply again. (`kubectl -n classroom rollout undo deployment/springcopilot` is quicker, but leaves the file out of step with the cluster.) This changes the app only, not the data or the schema.

## Where the data lives

The live data is on the disk `data-classroom-db-0`, not in an image. The database image only fills a new, empty disk.

| Action | Data |
|---|---|
| New app or database image, pod restart, PC restart | Kept |
| Changing `data.sql` or `schema.sql` | Kept; only new databases see the change |
| `kubectl delete namespace classroom`, deleting the disk, or in Docker Desktop: "Reset cluster", or **switching Kubernetes off** | **Erased, including the backups** |

Change the schema with a new file in `src/main/resources/db/migration` (`V3__description.sql`). The app applies it to every database, once, when it starts.

## History of changes

Every insert, update and delete is in the `change_history` table, with the row before and after. `app_user` is the signed-in person; it is empty for changes made directly in the database:

```powershell
kubectl -n classroom exec classroom-db-0 -- psql -U classroom -c "SELECT changed_at, app_user, table_name, action, old_row, new_row FROM change_history ORDER BY id DESC LIMIT 20"
```

## Connecting with DBeaver

Keep this running, then connect to `localhost:5433`, database `classroom`, user `classroom`:

```powershell
kubectl -n classroom port-forward service/classroom-db 5433:5432
```

Show the password:

```powershell
$encoded = kubectl -n classroom get secret classroom-db -o jsonpath='{.data.password}'
[Text.Encoding]::UTF8.GetString([Convert]::FromBase64String($encoded))
```

## Backups

A backup runs every day at 13:00, or later that day if the PC was off, and is kept for 14 days. To run one now:

```powershell
kubectl -n classroom create job --from=cronjob/classroom-backup backup-now
kubectl -n classroom wait --for=condition=complete job/backup-now --timeout=120s
kubectl -n classroom logs job/backup-now
kubectl -n classroom delete job backup-now
```

Save a copy **on your PC**. Do this before every release, and before resetting the cluster or switching Kubernetes off:

```powershell
New-Item -ItemType Directory -Force backups
kubectl -n classroom exec classroom-db-0 -- pg_dump -U classroom -Fc -f /tmp/classroom.dump classroom
kubectl -n classroom cp classroom-db-0:/tmp/classroom.dump backups/classroom.dump
```

Restore that copy. This **replaces everything** in the cluster's database:

```powershell
kubectl -n classroom scale deployment/springcopilot --replicas=0
kubectl -n classroom cp backups/classroom.dump classroom-db-0:/tmp/classroom.dump
kubectl -n classroom exec classroom-db-0 -- pg_restore -U classroom -d classroom --clean --if-exists --single-transaction /tmp/classroom.dump
kubectl -n classroom scale deployment/springcopilot --replicas=1
```
