# Trainer Live and Trainer Connect

## Try the shared demo

From the project directory run `python trainer-service/server.py --demo` with Python 3.11 or later. Open http://127.0.0.1:8765 on the same computer. The console prints temporary credentials for the owner and a trainer. They rotate on restart. Sample profiles, attendance, consent choices, shifts, device registrations and sessions are saved in `trainer-service/demo.sqlite3`. An unpaired debug TV shows a separate, labelled sample preview.

1. Sign in as the owner. Open **Gym administration → Register television**. Enter the display location and copy its single-use code within ten minutes.
2. On the Android TV emulator open **Settings**, unlock owner settings, then find **Trainer Live pairing**. Enter `http://10.0.2.2:8765` and the code. A physical TV or phone needs the gateway behind an HTTPS reverse proxy with a trusted certificate. Forward requests to port 8765 on loopback and set the upstream timeout above 35 seconds.
3. Open **Trainer Live** on one or more paired TVs. Use a second browser session for the trainer account. Check in, choose a scheduled client and start, pause, resume or complete the session. The owner can use the trainer selector to manage any sample trainer. Rahul starts with a scheduled session and can check in.
4. To verify privacy, revoke a client's consent in **Manage trainer** during an active session. The next TV projection uses “Personal Training Session”. To check recovery, stop the gateway, wait for the stale indicator and restart the same demo database.
5. Use **Gym administration** to change the overlay interval, duration, cooldown, position and screen/status filters per TV. A broadcast enters the same rate-limited rotation. Use **Content preferences** to enable videos and education slides independently per device. Local media and the existing signage schedule remain available.

Run the local service tests with `python -B -m unittest discover -s trainer-service -v`. Run Android tests with `gradlew.bat :app:testDebugUnitTest` and build with `gradlew.bat :app:assembleDebug`.

## Configure a Supabase-backed gym

The gateway serves the mobile site and authenticates TV devices. Supabase Auth verifies staff identity. PostgreSQL owns attendance and session transactions. Supabase Realtime broadcasts revision changes to gateways. TVs keep an authenticated long-poll subscription to the gateway and receive public projections. Each gateway also checks the database revision periodically to recover from a missed notification. Room stores the last permitted projection on each TV.

Use a new or explicitly designated Supabase project, PostgreSQL 15+, and an existing machine for the gateway. No cloud resources are created by installing the APK. The Free plan includes 200 concurrent Realtime connections, 2 million monthly messages, 500 MB database storage, and 1 GB file storage. Each gateway uses one Realtime connection. Private portrait downloads count toward egress. An inactive Free project may pause after one week. Compare usage and availability requirements before commercial deployment. [Supabase pricing](https://supabase.com/pricing)

1. Enable email/password sign-in in Supabase Auth. Invite the owner and trainers and obtain their Auth user UUIDs. Disable open signup if staff accounts are invitation-only.
2. From this folder, apply `psql "<administrator connection string>" -f supabase.sql` once. This creates the private trainer schema, tenant policies, restricted gateway role, private image bucket and revision publication. Keep `trainer` outside PostgREST's exposed schemas.
3. In the same database, bootstrap the owner and the gateway login. Substitute the owner's actual UUID, gym name and IANA time zone. Use psql's password prompt to set a generated password. Keep the gateway login separate from table ownership.

```sql
create role trainer_app login inherit nosuperuser nobypassrls;
grant trainer_gateway to trainer_app;
\password trainer_app
with gym as (
  insert into trainer.gyms(id,name,timezone)
  values(gen_random_uuid(),'Your gym','Asia/Kolkata') returning id
)
insert into trainer.gym_memberships(id,gym_id,user_id,role)
select gen_random_uuid(),id,'<owner-auth-uuid>'::uuid,'owner' from gym;
```

4. Install `python -m pip install -r requirements.txt` into a Python 3.11 or 3.12 virtual environment. Set these environment variables on the gateway host only.

| Variable | Value |
| --- | --- |
| TRAINER_DATABASE_URL | PostgreSQL DSN for trainer_app. Use the direct or session pooler address and TLS verification for your deployment. |
| SUPABASE_URL | Project HTTPS origin, without a trailing slash |
| SUPABASE_PUBLISHABLE_KEY | Project publishable key |
| SUPABASE_SERVICE_KEY | Server secret or service-role key for private Storage |
| SUPABASE_REALTIME_JWT | Project service_role JWT for the server's Realtime subscription |

5. Run `python server.py` and expose the gateway through HTTPS. Run the RLS smoke checks with `psql "<administrator connection string>" -f verify_rls.sql` against a test installation. The checks run in a rolled-back transaction.
6. Sign in as the owner, add each trainer with their Auth UUID, configure shifts, assign clients, record consent and schedule sessions. Register each TV and pair it to the gateway HTTPS origin. Revoking a device clears its cached projection the next time it contacts the server.

## Data and timing conventions

Attendance records are independent from availability. A missing check-in leaves status unconfirmed until staff report it. Active and paused sessions reserve the trainer until an explicit transition. Daily scheduled and remaining counts use scheduled start in the gym time zone. Completed counts use actual completion in that zone, including overnight sessions. A checked-in trainer can take a break or be temporarily away. A return estimate never changes availability by itself. Visibility and activation control which records contribute to public display totals. Clients' private names stay in the staff panel. The TV receives only an authorised alias or the generic session label.

The device remembers its pairing in app-private storage with Android backup disabled. Cached public data can remain visible while a device is disconnected, with the last successful sync time. Consent changes and device revocations take effect on reconnection. For production acceptance, exercise a real Supabase Auth account, private Storage, multi-gateway Realtime delivery and physical-TV playback on the intended network.

