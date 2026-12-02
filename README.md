# PlayLoop – Sports Ground Booking & Teammate Matching App

> **Community / Societal Project Report (`1BCP308`)**  
> **Visvesvaraya Technological University (VTU), Belgaum**  
> **Department of Artificial Intelligence and Machine Learning**  
> **CMR Institute of Technology (CMRIT), Bengaluru**

📄 **Full Project Report:** [`docs/PlayLoop_Community_Project_Report.docx`](docs/PlayLoop_Community_Project_Report.docx)  
🌐 **Live Web Interface & API:** https://playloop-i1kp.onrender.com/

---

## Team & Academic Details

- **Project Title:** PlayLoop – Sports Ground Booking & Teammate Matching App
- **Course:** Community / Societal Project (`1BCP308`), B.E. in Artificial Intelligence and Machine Learning (2026–2027)
- **Under the Guidance of:** **Mr. Saurav Kumar Topo**, Assistant Professor, Dept. of AIML, CMRIT, Bengaluru
- **HoD:** **Dr. Rajalakshmi B.**, Professor & HoD, Dept. of AIML, CMRIT

| Team Member | USN | Key Responsibilities |
| --- | --- | --- |
| **Thirupathi Akash Kumar** | `1CR25AI129` | Android app & Node.js backend development, database & API integration, OTP email integration, deployment |
| **Rahul Gowda** | `1CR25AI092` | Testing, debugging, community player interaction coordination & feedback collection |
| **Preetham TK** | `1CR25AI086` | UI design, application architecture, project report preparation & presentation |

---

## Abstract

Local sports players in Bengaluru often find it difficult to know which grounds are free, book a slot without repeated phone calls, and gather enough reliable players for a game. **PlayLoop** brings ground discovery, slot booking, open match hosting, squad chat, notifications, and player ratings together in one application.

The system supports separate **Player** and **Turf Owner** roles:
- **Players** can discover nearby grounds and players on a radar view (`$near` / `2dsphere`), search and filter grounds by name, area, sport, and date, request hourly per-sport slots, cancel bookings, host or join open matches, chat with their squad, receive in-app notifications, and rate teammates after sessions/matches.
- **Turf Owners** can register and manage sports grounds, block/unblock slots for maintenance, confirm or decline incoming booking requests, and mark bookings as completed (triggering rating reminders for players).

Online payment is not integrated in this version; match cost sharing is calculated per player and tracked manually by the match host.

---

## Problem Statement

Local sports players at and around the CMRIT ground, Kundalahalli, Bengaluru rely on repeated phone calls and messaging groups to find a free ground slot and gather teammates. This leads to unclear slot availability, risk of double-booked sports slots, difficulty finding extra players at short notice, and no record of player dependability. PlayLoop addresses this by providing live slot visibility, per-sport conflict prevention, owner booking confirmation, open match coordination, squad chat, and transparent teammate ratings & reliability scoring.

---

## Key Features & Modules

1. **Authentication & Verification (`/api/auth`):** Role-based signup/login (`PLAYER` / `OWNER`), username availability checks, password reset, 6-digit email OTP verification via Brevo, and Google Sign-In support on Android.
2. **Discover Radar (`/api/radar`):** Proximity search using MongoDB geospatial `2dsphere` queries (`$near`) for nearby grounds and location-sharing players, with quick profile & invite options.
3. **Ground Search & Per-Sport Slot Booking (`/api/facilities`):** Multi-sport grounds with hourly slots; prevents duplicate bookings for the same sport in the same slot while allowing different sports to share the slot. Bookings start as `PENDING` until confirmed by the Turf Owner (`CONFIRMED` / `COMPLETED` / `CANCELLED`).
4. **Open Matches, Invitations & Squad Chat (`/api/games`):** Host matches, approve/decline join requests, invite radar players, track manual cost-split status (`PAID` / `UNPAID`), and coordinate in a match chat room.
5. **Notifications & Teammate Ratings (`/api/notifications`, `/api/games/:id/ratings`):** Real-time notifications for bookings, invitations, join requests, and session completions with direct player-to-player rating (Skill, Punctuality, Sportsmanship) that updates `ratingAverage`, `ratingsCount`, and `reliabilityScore`.
6. **Turf Owner Portal:** Manage grounds, view today's booked/pending slot counts, toggle slot maintenance blocks, confirm/decline pending requests, and mark sessions completed.

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Android App (`app/`)** | Kotlin, Jetpack Compose (Material 3), Navigation Compose, Room (SQLite, 9 entities), Retrofit, OkHttp, Coil, Firebase Auth |
| **Backend (`backend/`)** | Node.js, Express 4, Mongoose 8, Brevo Transactional Email API (OTP), REST endpoints under `/api` |
| **Database** | MongoDB Atlas (9 collections with `2dsphere` & partial unique booking indexes) |
| **Web Interface (`docs/`)** | Responsive HTML/JavaScript client served at `/` by Express (`docs/playloop_app_interface.html`) |
| **Build & CI (`.github/workflows/`)** | Gradle (`assembleDebug`, `testDebugUnitTest`) & automated GitHub Actions APK builds |

---

## Repository Structure

| Path | Description |
| --- | --- |
| `app/` | Kotlin + Jetpack Compose Android application (`viewmodel`, `repository`, `local`, `remote`, `ui`) |
| `backend/server.js` | Express server serving `/api/*` routes and `docs/playloop_app_interface.html` |
| `backend/src/models/schemas.js` | Mongoose schemas (`User`, `Facility`, `Slot`, `Booking`, `Game`, `GameMember`, `PlayerRating`, `InAppNotification`, `ChatMessage`) |
| `backend/src/routes/` | Modular route handlers (`authRoutes.js`, `facilityRoutes.js`, `gameRoutes.js`, `radarRoutes.js`, `notificationRoutes.js`, `syncRoutes.js`) |
| `docs/playloop_app_interface.html` | Browser interface connected to the live REST API |
| `docs/PlayLoop_Community_Project_Report.docx` | Full CMRIT / VTU `1BCP308` Community Project Report |

---

## Installation & Setup

### Prerequisites
- Node.js (v18+ recommended)
- MongoDB Atlas connection string
- Android Studio (for Android build; Android 7.0 / API 24+)

### 1. Configure Environment
Copy `.env.example` to `.env` in the repository root and set your credentials (never commit `.env`):

```env
BREVO_API_KEY=your_brevo_api_key_here
BREVO_SENDER_EMAIL=your_verified_sender_email@example.com
BREVO_SENDER_NAME=PlayLoop Sports
API_BASE_URL=https://playloop-i1kp.onrender.com/
MONGODB_URI=mongodb+srv://<username>:<password>@<cluster>.mongodb.net/
PORT=5000
```

### 2. Run Backend & Web Interface
```bash
cd backend
npm install
npm start
```
The server listens on `http://localhost:5000` (or the deployed URL), serving the web interface at `/` and health check at `/api/health`.

### 3. Run Android Application
1. Open the project root in **Android Studio** and allow Gradle to sync.
2. Verify `API_BASE_URL` points to your deployed backend or `http://10.0.2.2:5000/` for an Android emulator.
3. Build or install the debug APK (`./gradlew assembleDebug`), or download the latest CI build from the **Actions** tab.
