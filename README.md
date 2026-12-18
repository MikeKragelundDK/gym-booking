# Gym Booking

A local demo for booking a fictional gym. The date view shows the Strength and Cardio rooms and opens on the current date in Europe/Copenhagen. Flyway seeds two rooms and 20 fictional members on a fresh database. Bookings are stored in PostgreSQL.

## Setup

Use Java 21, Maven 3.6.3 or later, and a local PostgreSQL server. In `psql`, connect as a local PostgreSQL administrator and create two fresh databases with a disposable login.

```sql
CREATE ROLE gym_demo LOGIN PASSWORD 'gym_local_only';
CREATE DATABASE gym_booking OWNER gym_demo;
CREATE DATABASE gym_booking_test OWNER gym_demo;
```

Set the connection settings in a PowerShell session from the project directory. Adjust the port to match the PostgreSQL server.

```powershell
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/gym_booking'
$env:SPRING_DATASOURCE_USERNAME = 'gym_demo'
$env:SPRING_DATASOURCE_PASSWORD = 'gym_local_only'
$env:GYM_TEST_DATASOURCE_URL = 'jdbc:postgresql://127.0.0.1:5432/gym_booking_test'
$env:GYM_TEST_DATASOURCE_USERNAME = 'gym_demo'
$env:GYM_TEST_DATASOURCE_PASSWORD = 'gym_local_only'
mvn clean verify
mvn spring-boot:run
```

Integration tests use the configured test database and roll back booking changes. Use a disposable database separate from the demo database. Open [http://localhost:8080](http://localhost:8080).

## Manual smoke test

1. Open a date and confirm that both rooms appear. Try the previous and next links and the date picker.
2. Select a member and Strength, then book 17:00–18:00. Confirm the redirect shows the booking in Strength and Cardio stays empty.
3. Refresh the page and check that there is still one booking. Restart the app and confirm the booking persists.
4. Cancel the booking and confirm Strength is empty again and Cardio is unchanged.

## Limitations

Room capacities are informational. Distinct visits can overlap, including visits by the same member. Exact duplicates are rejected. Anyone with local access can use the member selector and cancel bookings. The application is intended solely as a local demo.
