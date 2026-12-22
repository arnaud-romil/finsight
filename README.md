# FinSight

Minimal Spring Boot application built with Java 25 and Maven 3.10.0.

## Requirements

- Java 25
- Docker with Docker Compose

Maven is provided by the Maven Wrapper.

## Start the application

The application and PostgreSQL run together in Docker Compose. Compose keeps the
existing `postgres` service and `postgres_data` named volume so an existing local
database can be reused.

Before the first start, ensure a local `.env` file exists with the **same**
`DB_USERNAME` and `DB_PASSWORD` already used by your current database. Do not
replace an existing `.env` with `.env.example` or change the credentials: a
PostgreSQL volume retains its original database users, and changing Compose
environment variables does not change those users or reset the volume. If this
is a new installation with no existing database, copy `.env.example` to `.env`
and replace the placeholder password with a locally generated value. Keep `.env`
private; it is excluded from Git and Docker build context.

On Windows PowerShell, build and start both services in the background with:

```powershell
docker compose up --build -d
```

Open the dashboard at <http://localhost:8080/dashboard/>. Flyway applies pending
migrations when the application connects to the existing database. To use price
imports, add your EODHD token to the local `.env` as `EODHD_API_TOKEN`; the app
can start without it. Never commit the token.

To follow application logs when needed, run `docker compose logs -f app`.

The PostgreSQL service remains available on `localhost:5432` for local tools.

To stop the services while preserving the database and its data, use:

```powershell
docker compose down
```

## Test

```powershell
.\mvnw.cmd clean verify
```

Integration tests use Testcontainers to start an isolated PostgreSQL 17
container, apply Flyway migrations, and stop the container after the tests.
Docker must be available; no local PostgreSQL instance or `.env` file is needed.

## Comparer des instruments en base 100

L’application expose une comparaison des cours historiques ajustés sur une période inclusive:

```shell
curl "http://localhost:8080/api/comparisons/base-100?symbolIds=1,2&from=2026-01-01&to=2026-10-31"
```

Paramètres:

- `symbolIds`: identifiants internes des instruments, séparés par des virgules (maximum 50).
- `from`: date de début au format ISO `YYYY-MM-DD`.
- `to`: date de fin au format ISO `YYYY-MM-DD`, supérieure ou égale à `from`.

Pour chaque instrument, le premier cours disponible dans la période devient la baseline à 100. Les autres valeurs sont calculées avec `adjusted_close`:

```text
base100 = 100 × coursCourant / coursDeBaseline
```

Les séries ont une précision de six décimales. Les instruments sans cours ou avec une baseline invalide sont retournés dans `ignoredSymbolIds`. La base 100 ne stocke aucune valeur normalisée; elle est calculée à la lecture. Il n’y a aucune interpolation des jours de cotation ou conversion de devise.

## Dashboard base 100

Une fois l’application démarrée sur `localhost:8080`, ouvrir:

```text
http://localhost:8080/dashboard/
```

Le dashboard permet de:

- rechercher et sélectionner jusqu’à 50 instruments;
- choisir une période inclusive;
- afficher une courbe base 100 par instrument;
- consulter les tooltips, les instruments ignorés et un tableau récapitulatif;
- activer ou masquer chaque série depuis la légende.

Chaque instrument est normalisé indépendamment à 100 à son premier cours disponible dans la période. Les devises ne sont pas converties et les jours de cotation manquants ne sont pas interpolés.

## Stop the services

Stop the service while preserving its data:

```powershell
docker compose down
```

Do not use `docker compose down -v` unless you explicitly intend to delete the
persisted database volume and all its data.
