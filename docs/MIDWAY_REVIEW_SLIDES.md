# PlayLoop: Midway Progress Review
**Updated Presentation Slides & Review Dossier**

---

## Slide 1: Project Title & Introduction

### **PlayLoop: Sports Ground Booking & Teammate Matching App**
*Midway Progress & Working Model Review*

* **What is PlayLoop?**
  A modern mobile application designed to help sports lovers easily discover nearby sports grounds (turfs), book time slots, create games, and match with teammates to play together.
* **Target Audience:**
  * **Players:** People looking to play football, cricket, badminton, etc., who need a ground or teammates.
  * **Ground Owners:** Turf managers who want to list their grounds, publish slots, and manage reservations.
* **Current Status:**
  A working prototype (MVP) is ready featuring a redesigned CampusX-style authentication flow, interactive proximity radar, dynamic slot booking, game creation, and MongoDB backend data integration.

> **Speaker Notes:**
> "Hello everyone. Today we are presenting our midway project progress on PlayLoop. PlayLoop is a mobile app created to solve a common problem in grassroots sports: finding open turfs, booking slots, and finding reliable teammates. We have a working prototype ready to demonstrate with a redesigned modern login experience, an enhanced radar discover screen, and MongoDB database integration."

---

## Slide 2: Core Functionalities Implemented

### **What the App Can Do Right Now**

* **1. User Login & Profiles (CampusX-Style Design):**
  * Modern welcome screen: *"Play. Match. Grow Together."*
  * Dual-role registration for **Players** and **Facility Owners**.
  * Multi-method login: Email/Username with password, plus instant 6-digit email OTP via **Brevo API**.
  * Android fast login options (Google Sign-In and instant Brevo Email OTP).

* **2. Ground Discovery & Slot Booking:**
  * Browse available sports grounds by category (Football, Cricket, Badminton, Tennis).
  * View ground photos, hourly rates, location details, and amenities.
  * Automatic time slot division (e.g. 6:00 PM – 7:00 PM) with instant booking lock.

* **3. Game Creation & Cost Splitting (SquadFill):**
  * Create public or private games (e.g. 5v5 or 7v7 format).
  * Automatically calculates cost per player (`totalFee ÷ maxPlayers`).
  * Other players can view open spots and join the team roster.

* **4. Proximity Radar (CampusX-Style Discover):**
  * Dual-mode radar: Toggle between **"Turfs & Grounds"** and **"Teammates"**.
  * Real-time 360° radar sweep with 500m, 1km, 2km, and 5km range rings.
  * Tapping any blip reveals a sliding bottom card with distance, "LIVE" freshness, and instant action buttons (*"Book Slot"* or *"Invite to Game"*).

* **5. Facility Owner Dashboard:**
  * Venue managers can add grounds, set operational hours, configure slot prices, and view booked slots.

> **Speaker Notes:**
> "Our current build includes: a CampusX-inspired modern login flow, dynamic slot booking, team matchmaking with automatic cost division, an interactive radar scanner with Places vs Friends toggles, and a dedicated venue owner portal."

---

## Slide 3: Demonstration of Working Prototype (MVP)

### **Step-by-Step App Walkthrough**

1. **Step 1 – Modern Login Experience:**
   * Enter email or username &rarr; Verify password or 6-digit Brevo OTP &rarr; Instant sign-in.
2. **Step 2 – CampusX Radar Discovery:**
   * Open the Radar &rarr; Switch between **"Turfs"** and **"Teammates"** &rarr; Tap a turf or player blip to view distance, LIVE status, and actions.
3. **Step 3 – Browse Grounds & Book Slot:**
   * Filter grounds by sport &rarr; Select an evening time slot &rarr; Confirm reservation with database lock.
4. **Step 4 – Create or Join a Match:**
   * Host creates a game &rarr; Sets player limit &rarr; Other players receive in-app invite notifications and join the roster.
5. **Step 5 – Owner Management View:**
   * Ground owner tracks live reservations and verifies slot occupancy.

> **Speaker Notes:**
> "In our live demonstration, we will show the full user journey: signing in through the modern auth screen, exploring the radar to find nearby players and turfs, booking a slot, and creating an open game where teammates join in real time."

---

## Slide 4: Application Structure & Technology Stack

### **What Language, Database & APIs Are Used**

| Part of the App | Language / Tool Used | Role in PlayLoop |
| :--- | :--- | :--- |
| **Frontend (Screens)** | **Kotlin** with **Jetpack Compose** & Material 3 | Displays all screens, buttons, animations, CampusX-style waves, and radar canvas. |
| **Backend / App Logic** | **Kotlin** (ViewModel & Coroutines) + **Node.js/Express API** | Manages business logic: slot generation, cost splitting, state streams, and API routing. |
| **Database (Data Storage)** | **MongoDB (with Mongoose Schemas)** | Stores user profiles, ground coordinates (2dsphere geospatial index), slots, and game rosters. |
| **Email OTP API** | **Brevo (Sendinblue) REST API** | Delivers 6-digit login verification codes reliably to user email inboxes. |
| **Network Client** | **Retrofit & OkHttp** | Connects the Android app to the backend REST API and Brevo services. |

> **Speaker Notes:**
> "For our technology stack: the Frontend is built in Kotlin using Jetpack Compose. The Backend application logic uses Android ViewModels and Node.js REST services. The Database has been structured with **MongoDB** using Mongoose schemas and 2dsphere geospatial indexing for our radar. We use Brevo for email OTP and Retrofit for network communication."

---

## Slide 5: Challenges Faced & Solutions Applied

### **Real Challenges Encountered & Resolutions**

* **1. Email OTP Delivery & API Integration:**
  * *Challenge:* Tried several email options and services; emails were often delayed or blocked by spam filters.
  * *Solution:* Integrated **Brevo (Sendinblue) API**, which delivers OTP verification emails reliably within 2 to 3 seconds.

* **2. Creating Unique Usernames:**
  * *Challenge:* Ensuring players cannot register with duplicate usernames.
  * *Solution:* Added an instant database check (`isUsernameTaken`) before sign-up that validates name availability and suggests alternative handles.

* **3. Players Not Receiving Game Invites:**
  * *Challenge:* When hosts invited players, invites were not showing up on teammates' devices.
  * *Solution:* Added an in-app notification system that automatically saves the invite record and updates the player's game list.

* **4. Radar Option Development (CampusX Style):**
  * *Challenge:* Calculating angles and circular positions for nearby grounds and players was complex.
  * *Solution:* Adapted CampusX's discover pattern: dual-mode toggle ("Places" vs "Friends"), concentric range rings, and sliding bottom detail cards with live distance.

* **5. Device Location (GPS) Integration:**
  * *Challenge:* High-precision live GPS permissions across different Android versions require more work.
  * *Current Status:* Functional area-based coordinates are working for now; full automated background GPS tracking is in progress for Phase 3.

> **Speaker Notes:**
> "We resolved critical hurdles: Brevo API solved our OTP email delivery, an instant database check prevented duplicate usernames, and in-app notifications fixed game invites. We also redesigned our radar following the CampusX model with dual modes and sliding detail cards, while full GPS automation continues in Phase 3."

---

## Slide 6: Testing Approach & Results

### **Functional Testing Summary**

* **✓ Login & OTP Delivery Test:**
  * Tested sending login codes across Gmail, Outlook, and Yahoo. 100% of OTP emails were received and verified successfully.
* **✓ Double-Booking Prevention Test:**
  * Rapidly clicked the same time slot button. The database locked the slot upon the first tap, preventing any duplicate reservations.
* **✓ Unique Username Check Test:**
  * Attempted to register with existing names. Duplicate entries were properly rejected with instant UI feedback.
* **✓ Radar & Distance Calculation Test:**
  * Verified coordinate math for nearby grounds and players; items correctly render inside 500m, 1km, 2km, and 5km rings.
* **✓ Cost-Split Calculation Test:**
  * Verified court cost division across different squad sizes (e.g., ₹1200 split among 6 players = ₹200 each).

> **Speaker Notes:**
> "We conducted rigorous functional tests: email OTPs delivered reliably, slot double-bookings were prevented, username conflicts were blocked, and radar distance coordinates were verified."

---

## Slide 7: Alignment with Project Timeline (3 Phases)

### **Progress Roadmap**

```
[ Phase 1: Foundation ] ---> [ Phase 2: Core Features (Current) ] ---> [ Phase 3: Next Steps ]
       COMPLETED                            COMPLETED                         PLANNED
```

* **Phase 1: Foundation & Setup (COMPLETED)**
  * Project structure, screen navigation, and theme definitions.
  * Database schema design for Users, Grounds, Slots, Bookings, and Games.
  * Initial screen designs for Login, Home, and User Profile.

* **Phase 2: Core Features & Working Prototype (COMPLETED – CURRENT REVIEW STAGE)**
  * CampusX-resembled modern Login screen with wave background and social options.
  * CampusX-resembled Radar Discover screen with dual "Places" vs "Friends" modes.
  * Ground directory with sport search and filters.
  * Dynamic slot generation and booking engine.
  * Game creation (SquadFill) with automatic cost splitting.
  * Brevo API email OTP integration.
  * MongoDB Mongoose models and 2dsphere indexing.
  * Venue Owner Dashboard to add grounds and view slots.

* **Phase 3: Next Steps & Enhancements (UPCOMING)**
  * Complete live **Device Location (GPS)** detection.
  * In-app **Payment Gateway** (UPI / Card) for slot fees.
  * Real-time **Match Chat** between joined teammates.
  * Final testing and production UI polish.

> **Speaker Notes:**
> "Our timeline is organized into 3 clear phases: Phase 1 laid the foundation; Phase 2 delivered our current working prototype with the redesigned CampusX login, radar discover screen, slot booking, and MongoDB models; and Phase 3 will finalize live GPS detection, payments, and team chat."

---

## Slide 8: Summary & Documentation

### **Midway Review Summary**

* **Accomplishments to Date:**
  * Working prototype ready with connected user flows.
  * Modern login UI styled after CampusX with Brevo email OTP.
  * Dual-mode Radar discover screen for turfs and teammates.
  * MongoDB database schema with geospatial indexing.
* **Documentation Maintained:**
  * Setup guides and instructions in `README.md`.
  * Complete review slides and architecture documentation in `docs/`.
  * Clean code comments explaining screen logic and database queries.
* **Next Focus:**
  * Finalize live GPS permissions and integrate in-app payments in Phase 3.

---

### **Thank You! We Welcome Your Feedback & Questions.**
