SMB R2.0 V0.3.12

# steakOS

<p align="center">
  <img src="content/brand/bbq-banner.jpg" alt="steakOS — Run the business. Keep the keys." width="720" />
</p>

<p align="center">
  <strong>Run the business. Keep the keys. Bypass inflation.</strong><br/>
  Free open-source software for quotes, orders, stock, invoices, people, and getting paid — on a computer <strong>you</strong> control.<br/>
  <em>No mandatory cloud landlord · Zero-token AI option · Optional Bitcoin · EN / DE / ES</em>
</p>

<p align="center">
  <a href="https://steakOS.org">steakOS.org</a> ·
  <a href="https://steakos.ai">steakOS.ai</a> (optional help) ·
  <a href="https://github.com/steakOS/steakOS">GitHub</a> ·
  Apache&nbsp;2.0
</p>

<p align="center">
  <img src="content/screenshots/03-dashboard.png" alt="steakOS Action-NOW dashboard" width="900" />
</p>

<p align="center"><sub><strong>Hero:</strong> Action-NOW — what needs you today across the company, after you sign in.</sub></p>

---

## Fast Start

One command installs Java and PostgreSQL if they are missing, downloads steakOS, and starts it. Run it as your own user. The script asks for your password only when it needs to install packages or create the database. Do not start the whole command with `sudo`.

**Linux / macOS:**

```bash
curl -fsSL https://raw.githubusercontent.com/steakOS/steakOS/main/scripts/install/bootstrap.sh | bash
```

**Windows 11** (PowerShell, run as Administrator):

```powershell
irm https://raw.githubusercontent.com/steakOS/steakOS/main/scripts/install/bootstrap.ps1 | iex
```

When it finishes, the tour opens on port **9090**. After the tour, run the setup wizard at `/setup` before everyday work. The installer writes database and encryption secrets into `config/steakos.env` and does not print them. After the first start, paste the setup token from `run/setup-token` on that computer into the wizard.

The same uninstall steps are in `README.txt` inside the installed folder (by default `~/steakOS` or `%USERPROFILE%\steakOS`).

## Uninstall

Stop steakOS, delete its folder, then drop its databases. This deletes the company data. Java and PostgreSQL stay unless you remove them in the optional last step. If the installer used a different folder, use that path instead of the home-folder path.

**Linux and macOS**

```bash
~/steakOS/bin/steakos stop
rm -rf ~/steakOS
sudo -u postgres psql -c "DROP DATABASE IF EXISTS steakos_prod;"
sudo -u postgres psql -c "DROP DATABASE IF EXISTS steakos_dev;"
sudo -u postgres psql -c "DROP DATABASE IF EXISTS steakos_test;"
sudo -u postgres psql -c "DROP ROLE IF EXISTS steakos;"
```

On macOS, if those `psql` commands say the `postgres` user does not exist, run the same four statements with `psql -d postgres -c "..."`.

Optional, only when nothing else on the computer uses them:

```bash
# Linux
sudo apt-get remove openjdk-21-jdk postgresql postgresql-contrib
# macOS
brew services stop postgresql@16
brew uninstall postgresql@16
brew uninstall --cask temurin@21
```

**Windows** (PowerShell)

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File "$env:USERPROFILE\steakOS\bin\steakos.ps1" stop
Remove-Item "$env:USERPROFILE\Desktop\steakOS.lnk" -ErrorAction SilentlyContinue
Remove-Item -Recurse -Force "$env:USERPROFILE\steakOS"
```

Close the steakOS power panel if it is still open. Then, in `psql` as the postgres superuser, run:

```sql
DROP DATABASE IF EXISTS steakos_prod;
DROP DATABASE IF EXISTS steakos_dev;
DROP DATABASE IF EXISTS steakos_test;
DROP ROLE IF EXISTS steakos;
```

Optional, only when nothing else on the computer uses them:

```powershell
winget uninstall -e --id PostgreSQL.PostgreSQL.16
winget uninstall -e --id EclipseAdoptium.Temurin.21.JDK
```

---

## steakOS Version History

**V0.2.17** is a security release. If you already run steakOS, upgrade to this version or a newer one as soon as you can. Sign-in attempts are limited. The company Nostr signing key belongs in `STEAKOS_BOT_NSEC` or `config/bot-nsec`, not in the database. User secret keys are not stored.

**V0.3.0** opens Gold as an alpha development preview. It is not for general availability. Desks stay the Silver set. You can record produced, installed, and serviced bills of materials, each up to 12 levels. WhatsApp, WeChat, and a list of 100 specialists are not in this version.

**V0.3.1** lets a Gold company promote a specialist template into a draft agent. The specialist list is still not a set of running agents.

**V0.3.2** adds a Strategy sample on the existing Strategy desk, and Hindi, Portuguese, Vietnamese, and Japanese. A country flag to the left of the currency pill sets the language. Switzerland is German. India is Hindi. Brazil and Portugal are Portuguese.

**V0.3.3** keeps the Small & Mid-Size Business line and release 2. The software version continues from 0.3.2. It does not start again at 0.1.0. Gold is an alpha development preview. It is not for general availability.

**V0.3.4** Capability shows the catalogue on three lanes. Family desks carry future roadmap notes when Grails is in development. The specialist catalogue adds Generalists. Gold is an alpha development preview. It is not for general availability.

**V0.3.5** The new Gold registers sit on the existing desks as lists, with selects, Help, and translations. Gold is an alpha development preview. It is not for general availability.

**V0.3.6** A consolidated customer, a bill of material, a standard, a quality record, and an org change each stay one object. A higher metal (meaning a potentially larger company) adds fields on that object. Customers and vendors can hold several addresses. Gold kind lists use company type codes. Gold features are an alpha development preview. Gold level is not yet for general availability.

**V0.3.7** A new Windows install can finish the admin password and authenticator steps. The installer adds the missing user column after the schema pack. The authenticator reloads the account before it saves. Gold features are an alpha development preview. Gold level is not yet for general availability.

**V0.3.8** A new installation loads a schema that matches this version. An older database receives the missing tables and columns, including type codes, the customer parent, and address roles. Gold features are an alpha development preview. Gold level is not yet for general availability.

**V0.3.9** A customer can also be a vendor, an employee, or a stakeholder. Buyers, People, and Stakeholders can open that same customer. A quote can hold a configuration note and a bill pointer. Invoices, assets, initiatives, and gates can point at related records. Agent drafts for a quote, a case, or a reorder run only when that company switch is on. Gold features are an alpha development preview. Gold level is not yet for general availability.

**V0.3.10** The program is built with Java 21. Before setup is finished, the home page opens the tour. A payment server name that contains an underscore is accepted only when it is on the allowlist. The books, payments, sign-in, and Nostr code are checked when the program is compiled. Gold features are an alpha development preview. Gold level is not yet for general availability.

**V0.3.12** The chat window is a messenger for Hermes. It is not an agent. It is hidden until **Hermes Agent AI is used** is turned on. While that switch is off, the Agents menus stay hidden. The window shows only Hermes's answer, and Clear starts a new chat. WhatsApp settings live only under Integrations. The three demo companies carry Gold play records and notes on their rails. Gold features are an alpha development preview. Gold level is not yet for general availability.

---

## What steakOS is

**steakOS** is free open-source business software for farms, workshops, kitchens, and shops. You install it on a laptop, shop PC, or small server you own. Your customer list, prices, and books stay in **your** database.

| You get | You keep |
|---------|----------|
| Desks for selling, buying, making, delivering, money, and people | Data on hardware you control |
| Guided Help + setup wizard | Passwords and signing keys |
| Optional Bitcoin checkout (self-hosted processor) | No “we hold your coins” middleman |
| Optional AI helpers that **draft**; people **approve** money moves | The right to run with **zero** cloud AI tokens |
| English, German & Spanish screens | Software you can study, change, and share (Apache 2.0) |

> **$0** to use the software — forever free.  
> **0 tokens** required to run steakOS, but AI is not an afterthought here.  
> **Your box** — data stays on your computer or your server.

Project home: **[steakOS.org](https://steakOS.org)**. Standing up a full kitchen can feel overwhelming — **professional help** (install, configuration, integrations, coaching) is available from **[steakOS.ai](https://steakOS.ai)**.

---

## What’s in the name

Everyday speech stays **steakOS**. Behind the letters:

**Sovereign Transactional Enterprise Automation Kernel & Orchestration System**

| | | |
|---|---|---|
| **S** | Sovereign | You own the stack — no mandatory cloud landlord |
| **T** | Transactional | Real records: quotes, orders, money, stock |
| **E** | Enterprise | Whole-business ops (desks), not a single-purpose app |
| **A** | Automation | Workflows; helpers draft, people approve |
| **K** | Kernel | The durable core you run and keep |
| **O** | Orchestration | Coordinates processes, people, helpers, and systems |
| **S** | System | The whole working system — not a slide deck |

---

## Desks (modules)

Think of desks in one building. They share customers, products, and company settings so you do not re-type everything. Start with **Sales + Finance**; add others as the business grows.

| Desk | Plain-language job |
|------|--------------------|
| **Action-NOW** | Daily briefing: what is waiting, overdue, or worth a look |
| **Sales** | Customers, quotes, opportunities, sales orders |
| **Buyers (SCM)** | Vendors, catalogue, purchase orders → receive into stock |
| **Shop floor** | Production orders, quality lot, on-hand stock |
| **Delivery** | Service catalogue, resources, schedule → complete |
| **After-sales** | Inquiries, warranties, claims, returns (RMA) |
| **Finance** | Invoices, payments (bank + optional Bitcoin), treasury, payables, tax |
| **People (HR)** | People files, time, payroll hand-off to finance |
| **Capability** | Projects, quality, change, knowledge |
| **Agents** | Computer co-workers with human-in-the-loop approval |
| **Strategy / Development / Assets / …** | Direction, product projects, physical asset register |
| **Company / Settings / Help** | Profile, users, language, import, in-app Help |

**Size tiers (Bronze → Silver → Gold)** mean starter → growing → alpha preview. Bronze and Silver are the packs for everyday use. Gold is an alpha development preview and is not for general availability. A company can try the bill-of-materials stages. Depth claims match what ships — helpers suggest; people approve money moves.

Most desks open with **tab pills** and a **full-width list**. An **Action** column holds View / Edit / Delete. Many details open in a **pop-up form** so the list stays in view.

---

## Integrations & extras

<p align="center">
  <a href="content/brand/integrations.svg" target="_blank" rel="noopener noreferrer" title="Open the integrations diagram full size in a new tab">
    <img src="content/brand/integrations.svg" alt="steakOS integrations — payments, messaging, AI, monitoring around your core. Click to open the diagram full size in a new tab." title="Open the integrations diagram full size in a new tab" width="820" />
  </a>
</p>

<p align="center"><sub>One required core on your machine. Payments, messaging, helpers, and monitoring are optional — same host or another box you control.</sub></p>

### Sovereign money = Bitcoin (and Lightning)

Connect a **self-hosted Bitcoin payment processor** so invoices can be paid in Bitcoin. steakOS does **not** custody customer coins. On a **DEMO** company, settlement stays fake on purpose so you can practice safely.

### Sovereign AI helpers (including zero-token)

AI was designed into the system from the start — not glued on later. Use cloud models when you want them, or run **without any token bill** with local inference. Helpers may draft wording or suggest next steps; **anything that moves money still needs a human yes**.

### Sovereign Communications = Nostr

Optional decentralized messaging via Nostr protocol, for notices and audit breadcrumbs. Your database remains the source of truth for balances and documents.

### Observability

Optional observability hooks to ensure reliable operations. Simple and advanced variants available with UptimeKuma and Grafana, both can be hosted locally.

### Help, tour, and setup

- **Help center** — short topics next to the work (EN / DE / ES)  
- **Product tour** (`/tour/`) — guided orientation  
- **Setup wizard** (`/setup`) — company, sites, banking placeholders, size tier  

---

## Screenshots

### Sign in

<p align="center">
  <img src="content/screenshots/01-login.png" alt="Sign in to steakOS" width="720" />
</p>

<p align="center"><sub>The front door — user name, password, and language.</sub></p>

### Company & settings

<p align="center">
  <img src="content/screenshots/02-select-company.png" alt="Company settings" width="900" />
</p>

<p align="center"><sub>Company profile, DEMO vs LIVE posture, and operator preferences.</sub></p>

### Action-NOW

<p align="center">
  <img src="content/screenshots/03-dashboard.png" alt="Action-NOW dashboard" width="900" />
</p>

<p align="center"><sub>Owner overview: decisions waiting, work in motion, shortcuts into desks.</sub></p>

### Help & training

<p align="center">
  <img src="content/screenshots/04-training-tour.png" alt="Help center" width="900" />
</p>

<p align="center"><sub>In-app Help — learn as you go, without a separate course to start.</sub></p>

<p align="center">
  <img src="content/screenshots/04b-training-tour-step.png" alt="Product tour step" width="720" />
</p>

<p align="center"><sub>Product tour — short lessons before you cook on a new line.</sub></p>

### Setup wizard

<p align="center">
  <img src="content/screenshots/05-setup-wizard.png" alt="Setup wizard" width="720" />
</p>

<p align="center"><sub>Configuration wizard — company, sites, banking placeholders, size tier.</sub></p>

### Sales desk

<p align="center">
  <img src="content/screenshots/06-ops-desk.png" alt="Sales desk quotes" width="900" />
</p>

<p align="center"><sub>Sales — customers, quotes, opportunities, and orders with Action icons.</sub></p>

### Finance desk

<p align="center">
  <img src="content/screenshots/06b-finance-desk.png" alt="Finance invoices" width="900" />
</p>

<p align="center"><sub>Finance — invoices and settlement, including optional Bitcoin rails.</sub></p>

### About

<p align="center">
  <img src="content/screenshots/07-about.png" alt="About steakOS" width="720" />
</p>

<p align="center"><sub>About — version stamp and trust links (handy when you ask for help).</sub></p>

### Phone-sized

<p align="center">
  <img src="content/screenshots/08-mobile-login.png" alt="Mobile login" width="280" />
  &nbsp;&nbsp;
  <img src="content/screenshots/09-mobile-dashboard.png" alt="Mobile Action-NOW" width="280" />
</p>

<p align="center"><sub>Responsive web app — drawer nav and card lists on a phone-sized viewport. Best for status checks and light edits.</sub></p>

---

## A simple first week

1. **Install** (below) or ask a technical friend once.  
2. **Sign in** → open **Settings** / company profile.  
3. Skim **Help** and the **product tour**.  
4. Confirm the **setup wizard**.  
5. On **Sales**, create one customer and one quote.  
6. Accept → confirm order → **Finance** → issue an invoice.  
7. On DEMO, practice fake Bitcoin settlement. Connect real payments on LIVE only when ready.

---

## Get the software

**Public channel:** [github.com/steakOS/steakOS](https://github.com/steakOS/steakOS)  
Project home: **[steakOS.org](https://steakOS.org)** · optional paid help: **[steakOS.ai](https://steakOS.ai)**

```bash
git clone https://github.com/steakOS/steakOS.git
cd steakOS
```

### One-line install

Installs Java and PostgreSQL if needed, downloads the packaged app, and starts **production** on the introduction. It does not ship a login. Admin and CEO credentials are set in the wizard. The app is not ready for normal work until the tour and the wizard are both finished.

**Linux / macOS:**

```bash
curl -fsSL https://raw.githubusercontent.com/steakOS/steakOS/main/scripts/install/bootstrap.sh | bash
```

**Windows 11** (PowerShell - must be run as administrator):

```powershell
irm https://raw.githubusercontent.com/steakOS/steakOS/main/scripts/install/bootstrap.ps1 | iex
```

When it finishes, open both of these (port is the one printed; 9090 unless you changed it). If localhost refuses, use 127.0.0.1.

- http://127.0.0.1:9090/tour/
- http://localhost:9090/tour/

Offline zip: `./scripts/install/install.sh --offline /path/to/steakOS-….zip`

After the tour, you must run the setup wizard at **[/setup](http://127.0.0.1:9090/setup)** (same port the installer printed). That step creates the first Admin and CEO accounts, their passwords, and authenticator apps (2FA). steakOS is not ready for everyday work until that wizard is finished.

---

## Hardware that is good enough

| | Recommendation |
|--|----------------|
| **Comfortable** | 16 GB RAM laptop, SSD, stable network for first install |
| **Minimum** | ~8 GB RAM works for evaluation (can feel tight) |
| **Disk** | 20+ GB free to evaluate; 50+ GB SSD for a small team server with backups |
| **Phone / tablet** | Fine for check-ins; heavy setup prefers a laptop |

---

## Operating systems & databases

| Layer | What we test | Notes |
|-------|--------------|-------|
| **Install targets** | Windows 11, macOS, Ubuntu / Linux Mint | Other systems: manual Java 21 + PostgreSQL 16 |
| **Database** | PostgreSQL 14+ (16 preferred) | Filing cabinet we document and smoke-test |
| **Browser** | Current major browsers | Normal responsive web app |

| Piece | Why |
|-------|-----|
| **Java 21** | Kitchen engine |
| **PostgreSQL** | Customers, orders, invoices |
| **Node.js 20+** | **Builders only** (compile screens from source) |

---

## Start it (developer-style)

```bash
# Terminal 1 — kitchen engine
./gradlew bootJar
java -Dgrails.env=development -Xmx768m -jar build/libs/steakOS-*.jar
# http://localhost:6060

# Terminal 2 — screens
cd frontend && npm install && npm run dev
# http://localhost:9001
```

Day to day, use **http://localhost:9001**. It talks to the engine on port 6060 for you.

**Change the default learning password** before real customer data. Never publish passwords into chat, email, or Git.

Packaging: [`deploy/`](deploy/).

---

## Folder map

```text
steakOS/
├── README.md          ← you are here
├── AGENTS.md          ← notes for programmers / AI helpers
├── SECURITY.md        ← how to report a security problem
├── content/           ← brand + screenshots for this README
├── deploy/            ← container packaging
├── grails-app/ · src/ ← server (kitchen engine)
├── frontend/          ← browser screens (+ capture helpers)
├── db/                ← database starter script
├── scripts/           ← install & maintenance helpers
├── demos/             ← filmed example walkthroughs
└── var/               ← local scratch — not for publishing
```

Deep design notes live in a **separate companion project** so this tree stays clean for public mirrors.

---

## Security & trust

Report security issues privately to **[security@steakOS.org](mailto:security@steakOS.org)** — do not post exploit steps in a public issue. Details: [`SECURITY.md`](SECURITY.md).

Keep secrets **out of Git**. Use environment variables or your machine’s secret store.

steakOS.org sets **no tracking cookies** and does not run analytics beacons.

---

## License

Copyright © The steakOS Authors.  
Licensed under the **Apache License, Version 2.0** — see [`LICENSE`](LICENSE).

**[steakOS.org](https://steakOS.org)** — free to use forever.  
**[steakOS.ai](https://steakOS.ai)** — optional human help when you want a seasoned crew in the kitchen.

---

<p align="center">
  <img src="content/brand/logo-mark.jpg" alt="steakOS mark" width="96" /><br/>
  <sub>Built for founders who keep the keys — and still want a calm Monday morning.</sub>
</p>
