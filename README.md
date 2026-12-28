# Saltmere Marina

A practice web application for black-box penetration testing. Saltmere Marina is a small working harbour. Its portal lets visitors check tides and berths, lets berth holders look after their boat, bookings and guests, and lets the harbour office run the day.

> **Do not open `Solutions.md`, `tests/` or the source code before you finish.** They contain the answers. This file does not.

## Run it

You need Docker with the Compose plugin.

```bash
git clone https://github.com/CHRIS-7777/saltmere-marina.git
cd saltmere-marina
docker compose up -d --build     # start
docker compose stop              # stop, keep data
./reset.sh                       # rebuild and restore the original data
```

Open <http://127.0.0.1:8110>. To use another port, set `APP_PORT`, for example `APP_PORT=8120 docker compose up -d`.

## Your account

| Role | Email | Password |
|---|---|---|
| Berth holder | `demo.skipper@mail.example` | `Dinghy#2026` |

You can also register as many accounts as you like. No email leaves the lab.

## What the portal does

- **Public:** berth plan and search, tide tables, harbour cameras, events, guides, contact form
- **Berth holders:** bookings, boat record and berth label, messages, guest passes, crew invitations, profile
- **Harbour office:** arrivals, bookings and member services

## Engagement brief

| Item | Detail |
|---|---|
| Type | Black-box web application test |
| In scope | Everything served at `http://127.0.0.1:8110` |
| Out of scope | The host, Docker itself, the database container's network address, every other lab on this machine |
| Findings | 25 |
| Suggested time | Two sessions of four hours |

**Goals**

1. Map the application, including the parts that are not linked.
2. Test it as an anonymous visitor, as a berth holder, and with any further access you gain.
3. Record each finding with evidence, impact and a fix.
4. Work out how separate findings combine.

**Rules**

- Automated tools are allowed. Keep to about 40 requests at a time so the app stays quick.
- Avoid destructive database statements. If you break something, run `./reset.sh`.
- Do not read the source, the container file system or the container environment from the host.

## Report template

For each finding: title, OWASP Top 10:2025 category, CWE, affected location, steps to reproduce, evidence, impact, severity, recommendation.

## Safety

The application is insecure on purpose. Keep it on your own machine or a private lab network, and never put real data in it.
