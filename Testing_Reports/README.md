# SmartBiz Monorepo

Welcome to **SmartBiz**, an integrated, real-time business management system designed with a full-stack architecture comprising a Native Android application, a React-based Web dashboard, a Node.js/Express backend server, and a Supabase PostgreSQL database layer.

---

## Table of Contents
1. [System Architecture](#system-architecture)
2. [Technology Stack](#technology-stack)
   - [Android Mobile App](#1-android-mobile-app-smartbiz-app)
   - [Web Client Dashboard](#2-web-client-dashboard-smartbiz-webweb)
   - [Express Backend Server](#3-express-backend-server-backend)
   - [Database & Cloud Infrastructure](#4-database--cloud-infrastructure-supabase)
3. [Key Architecture Flows](#key-architecture-flows)
   - [Bi-directional Real-time Sync](#bi-directional-real-time-sync)
4. [Directory Map](#directory-map)
5. [Getting Started & Local Setup](#getting-started--local-setup)

---

## System Architecture

SmartBiz uses a centralized database architectures synchronized in real-time across platforms. Client modifications route via a mediator Node.js backend. In contrast, UI reactivity is driven directly by Supabase Realtime listeners observing database change publications.

```mermaid
graph TD
    %% Clients
    WebClient[React Web Dashboard]
    AndroidApp[Kotlin Android App]
    
    %% Services
    NodeBackend[Express.js API Server]
    SupabaseDB[(Supabase PostgreSQL)]
    
    %% API Requests
    WebClient -->|HTTPS REST| NodeBackend
    AndroidApp -->|HTTPS REST| NodeBackend
    
    %% DB Access & Real-time
    NodeBackend -->|Supabase SDK| SupabaseDB
    SupabaseDB -.->|PostgreSQL Realtime Channel| WebClient
    SupabaseDB -.->|PostgreSQL Realtime Channel| AndroidApp
```

---

## Technology Stack

The project codebase is partitioned into distinct components, utilizing modern languages and robust frameworks:

### 1. Android Mobile App (`SMARTBIZ - APP` & `SMARTBIZ - WEB/app`)
A native, performance-driven mobile experience tailored for store personnel and shop workers.
* **Core Language:** Kotlin (JVM 17)
* **User Interface:** Jetpack Compose (Modern declarative UI)
* **State Management:** Jetpack ViewModel, Flow & LiveData
* **Local Caching:** Room Database (Offline support cache)
* **Dependency Injection:** Hilt (Dagger Hilt Android)
* **Networking client:** Ktor Client (Android engine with Logging & Content Negotiation)
* **Supabase Client SDK:** `supabase-kt` (GoTrue auth instance, Postgrest queries, Realtime subscriptions)
* **AI Capabilities:** Google Gemini Generative AI SDK (Integrated for smart reports and assistance)
* **Hardware Integrations:** ZXing Barcode Scanning Embedded SDK (For scanning product inventory SKUs)
* **Payment gateway:** Razorpay Android Checkout SDK (For payment processing)

### 2. Web Client Dashboard (`SMARTBIZ - WEB/web`)
A responsive, high-fidelity administrative panel for business owners to oversee transactions, inventory, and analytics.
* **Language & Runtime:** TypeScript, Node.js
* **Framework:** React 19
* **Build System:** Vite (Fast dev server & bundler)
* **Styling:** CSS & Tailwind CSS v4 (Vanilla-based modern utility configuration)
* **Icons:** Lucide React
* **Data Visualization:** Recharts (Dynamic financial and inventory charting)
* **Reporting:** jsPDF & jsPDF-AutoTable (On-the-fly PDF invoice generation and download)
* **Client SDK:** Supabase Javascript SDK (`@supabase/supabase-js`)

### 3. Express Backend Server (`backend`)
A middle-tier REST API engine playing a mediator role for sanitizing inputs, handling business rules, and logging action history before hitting the database.
* **Language & Runtime:** TypeScript, Node.js v20
* **Server Framework:** Express.js
* **API Middleware:** CORS, JSON parser, custom Request-Response Logging
* **Client SDK:** `@supabase/supabase-js` (Invoked requests are token-verified to execute authenticated database mutations)
* **Primary Endpoints:**
  * `POST /api/auth/register` & `POST /api/auth/login` (Auth flows)
  * `GET /api/products` & `POST /api/products` (Product listings / Catalog)
  * `PUT /api/inventory` (Stock levels adjustments)
  * `POST /api/orders` & `PUT /api/orders/:id/status` (Invoice creation & state transitions validation)
  * `POST /api/payments` & `POST /api/reminders` (Finance tracking)

### 4. Database & Cloud Infrastructure (`supabase`)
The backend database and real-time syncing hub.
* **Engine:** PostgreSQL (Managed instance hosted on Supabase)
* **Custom Types:** Database-level Enums (`user_role` and `order_status` for transition safety)
* **Row-Level Security (RLS):** Individual read-write policies (e.g., `Profiles: Users can read own profile; owners read all profiles`) enforcing data isolation per company.
* **Triggers & Stored Procedures:**
  * `on_auth_user_created` trigger executing `handle_new_user()` PL/pgSQL function to mirror profiles on registration.
  * `update_user_password_by_email` function allowing secured password reset capabilities.
* **Synchronization:** PostgreSQL Realtime enabled for all schema tables (`businesses`, `profiles`, `products`, `inventory`, `customers`, `orders`, `order_items`, `notifications`).

---

## Key Architecture Flows

### Bi-directional Real-time Sync
To ensure correct synchronization between concurrent platforms (Android app, Web dashboard, and Express backend):
1. **Mutations Route Through API:** Any client wishing to alter data (e.g., placing an order, adding a customer) submits an HTTPS request to the Node/Express backend (`/api/orders`).
2. **Backend Validation:** The backend receives the JSON body, confirms authentication (attaches Bearer JWT token), sanitizes it, runs logic (e.g., order status state validations), and commits the transaction to Supabase.
3. **Database Publication:** Once committed, the PostgreSQL WAL (Write-Ahead Log) is updated. Supabase's Realtime service captures the insert/update and publishes it.
4. **Reactive UI Update:** Client active components (Android/Ktor Realtime socket and Web/JS Realtime channel) receive the payload event (INSERT/UPDATE/DELETE) and seamlessly redraw the user interface with the new state.

---

## Directory Map

```
SMARTBIZ - Final/
│
├── SMARTBIZ - APP/                # Standalone Native Android Project (Kotlin/Compose)
│   ├── app/
│   │   ├── src/main/java/         # Repository/UI Layer
│   │   └── build.gradle.kts       # Mobile app gradle configurator
│   └── build.gradle.kts           # root gradle
│
├── SMARTBIZ - WEB/                # Web Dashboard and Client code
│   ├── app/                       # Android app duplicate mirror
│   └── web/                       # React Web project Root
│       ├── src/                   # React components, pages & hooks
│       ├── package.json           # Web client dependencies
│       └── vite.config.ts         # Vite server settings
│
├── backend/                       # Express API Server project
│   ├── src/                       # TypeScript entry points & library
│   │   ├── index.ts               # REST controller & server
│   │   └── lib/supabase.ts        # Supabase connectivity instance
│   └── package.json               # Backend packages configurator
│
└── supabase/                      # Database scripts & schema definitions
    ├── schema.sql                 # Baseline table creations & constraints
    ├── rbac_rls_policies.sql      # RLS access controls
    └── master_init.sql            # Master database initializer
```

---

## Getting Started & Local Setup

### Prerequisite Dependencies
* **Core:** Node.js (v18 or higher), npm (v9 or higher)
* **Mobile Compilation:** Android Studio (Ladybug or newer recommended), JDK 17
* **Database Platform:** A Supabase project (URL and Anon key credentials)

### 1. Set Up local Backend
1. Open a terminal in `backend/` folder:
   ```bash
   cd backend
   ```
2. Install npm dependencies:
   ```bash
   npm install
   ```
3. Initialize the environment configuration. Create a `.env` file in `backend/` containing:
   ```env
   PORT=5000
   SUPABASE_URL=YOUR_SUPABASE_PROJECT_URL
   SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_API_KEY
   ```
4. Transpile TypeScript and execute the development server:
   ```bash
   npm run dev
   ```

### 2. Set Up Web Dashboard
1. Open a terminal in `SMARTBIZ - WEB/web/` folder:
   ```bash
   cd "SMARTBIZ - WEB/web"
   ```
2. Install application dependencies:
   ```bash
   npm install
   ```
3. Initialize environment variables. Create a `.env.local` file containing:
   ```env
   VITE_SUPABASE_URL=YOUR_SUPABASE_PROJECT_URL
   VITE_SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_API_KEY
   VITE_API_URL=http://localhost:5000/api
   ```
4. Run the Vite development server locally:
   ```bash
   npm run dev
   ```
5. Access the user interface by visiting: `http://localhost:5173`

### 3. Run Android Mobile App
1. Load either `SMARTBIZ - APP` or `SMARTBIZ - WEB` in Android Studio.
2. Initialize the `local.properties` environment keys in the workspace root directory:
   ```properties
   SUPABASE_URL=YOUR_SUPABASE_URL
   SUPABASE_ANON_KEY=YOUR_SUPABASE_ANON_KEY
   RAZORPAY_KEY_ID=YOUR_RAZORPAY_KEY_ID
   RAZORPAY_KEY_SECRET=YOUR_RAZORPAY_SECRET
   GEMINI_API_KEY=YOUR_GEMINI_API_KEY
   ```
3. Run the app in an Android Emulator. Note: By default, the emulator connects to the local Express backend server at `http://10.0.2.2:5000` (which resolves to local loopback).
