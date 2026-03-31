# Local Build Scripts

These scripts standardize local verification for this workspace.

## Backend

- `scripts/backend-compile.ps1`
  - Uses `C:\Java\jdk17`
  - Runs `mvn -q -DskipTests compile`

- `scripts/backend-test.ps1`
  - Uses `C:\Java\jdk17`
  - Runs `mvn -q test`

## Frontend

- `scripts/frontend-build.ps1`
  - Runs `npm run build`

## Notes

- The backend requires Java 17 even if the machine default Java is older.
- Some Maven and esbuild operations may still need elevated execution depending on sandbox or local repository permissions.
