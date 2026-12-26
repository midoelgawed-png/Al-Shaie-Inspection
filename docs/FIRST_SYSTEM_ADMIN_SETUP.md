# First System Administrator Onboarding Guide (Spark Plan)

**Project:** `al-shaie-inspection` (`com.aistudio.shaieinspect.krmtxz`)  
**Plan:** Firebase Spark Plan (no billing, no Cloud Functions, no Firebase Storage)  
**Rules status:** Draft Phase 0.1 (`firestore.rules`) — **not yet deployed**

---

## Security Policy

1. **No public self-registration as `system_admin`.**  
   `firestore.rules` enforces that any client-created document in `/users/{userId}` MUST have:
   - `role == "technician"`
   - `active == false`
   - `companyId == ""`
2. **No automatic bootstrap or hardcoded admin account in the app.**  
   The Android app never assigns roles, never activates accounts automatically, and never grants administrative privileges when a Firestore profile is missing or inactive.
3. **All active roles require a non-empty valid `companyId`.**  
   Under Phase 0.1 `isActiveUser(u)`, even `system_admin` must belong to a valid company ID (matching `^[a-zA-Z0-9_-]{1,128}$`).
4. **No cross-company user listing.**  
   `system_admin` can only list users where `companyId == own companyId`, and can activate unassigned pending users (`active == false && companyId == ""`) strictly by exact UID (`activateOrUpdateEmployeeByAdmin`).

Because Spark Plan does not provide Cloud Functions / Admin SDK triggers, **creating the very first `system_admin` is intentionally a one-time manual Firebase Console step**.

---

## Step-by-Step: Creating the First System Administrator

### Step 1 — Create the Authentication Account
1. Open **Firebase Console** → select project **`al-shaie-inspection`**.
2. Go to **Build → Authentication → Sign-in method** and ensure both:
   - **Email/Password** is enabled.
   - **Google** is enabled (with Android SHA-1 and SHA-256 registered).
3. Go to **Build → Authentication → Users** → **Add user** (or sign in once from the app with Google / Email-Password).
4. Copy the generated **User UID** (e.g., `AbCdEf1234567890...`).

### Step 2 — Create the Company Document
1. Go to **Build → Firestore Database → Data**.
2. Create collection **`companies`**.
3. Add a document with a clean ID (letters, digits, `_`, `-` only — e.g., `al_shaie_main`):
   - `nameAr` *(string)*: `شركة الشائع`
   - `nameEn` *(string)*: `Al Shaie Company`
   - `active` *(boolean)*: `true`
   - `createdAt` *(timestamp)*: *(current date/time)*
   - `updatedAt` *(timestamp)*: *(current date/time)*

### Step 3 — Create the First `system_admin` Profile in `/users/{uid}`
1. In **Firestore Database → Data**, create collection **`users`**.
2. Add a document whose **Document ID equals the exact Firebase Auth UID** copied in Step 1.
3. Add **exactly these 8 fields** (matching `validUserProfile(d)` in `firestore.rules`):
   - `email` *(string)*: administrator email address (max 254 chars)
   - `displayName` *(string)*: administrator full name (max 120 chars)
   - `providerId` *(string)*: `"password"` (for Email/Password) or `"google.com"` (for Google Sign-In)
   - `role` *(string)*: `"system_admin"`
   - `active` *(boolean)*: `true`
   - `companyId` *(string)*: `"al_shaie_main"` *(must match Step 2 document ID exactly)*
   - `createdAt` *(timestamp)*: *(current date/time)*
   - `lastLoginAt` *(timestamp)*: *(current date/time)*

> **Important:** Do **not** add extra unapproved fields to `/users/{uid}` — `firestore.rules` uses strict `hasOnly([...])` validation and will reject updates if unexpected fields exist.

### Step 4 — Verify Sign-In in the App
1. Open **Al-Shaie Inspection** on the device (with active internet connection).
2. Sign in with the administrator account created in Step 1.
3. The app performs a server-confirmed read (`Source.SERVER`) of `/users/{uid}`, verifies:
   - UID matches document ID
   - `active == true`
   - `role == "system_admin"`
   - `companyId == "al_shaie_main"`
   - All required fields and types are valid
4. The app opens with `ActiveUserContext` active and displays **Role** and **Company ID** under **Settings → Firebase Cloud Account**.

---

## Onboarding Subsequent Users (Safe UID-Based Flow)

1. The employee opens the app, switches to **Create Account** (or signs in with Google), and completes Firebase Authentication.
2. A locked pending profile is created automatically via `firestore.rules`:
   - `role = "technician"`
   - `active = false`
   - `companyId = ""`
3. The app **blocks entry** and displays the **Pending Activation** screen along with a **Copy UID** button.
4. The employee shares their exact UID with the `system_admin`.
5. The `system_admin` activates the account by exact UID (either in Firebase Console or via the future Phase 5 Admin UI using `activateOrUpdateEmployeeByAdmin`), setting:
   - `companyId` = `"al_shaie_main"` (same company as the admin)
   - `role` = one of: `general_manager`, `workshop_manager`, `accountant`, `maintenance_supervisor`, `technician`
   - `active` = `true`
6. The employee taps **Retry Verification** on the blocked screen and enters the app immediately.

---

## Revoking or Disabling an Account

- To immediately lock out a user:
  - Set `active = false` in `/users/{uid}` (and optionally disable/delete the user in **Authentication → Users**).
- On the next session restore, retry, or **Test Firestore Connection** check, the app immediately clears `ActiveUserContext` and returns the user to the Access Blocked screen.
- All Firestore reads/writes are also blocked server-side by `firestore.rules`.
