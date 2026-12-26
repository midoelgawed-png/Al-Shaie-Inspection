/**
 * Cloudflare Worker: al-shaie-image-api
 *
 * Single-step authenticated media proxy for Al-Shaie Inspection.
 * Cost target: 100% Free Tier (Cloudflare Workers Free + Firebase Spark).
 * No Service Account, no Cloud Functions, no Firebase Storage, no hardcoded secrets.
 *
 * ============================================================================
 * REQUIRED CONFIGURATION (wrangler.toml / Cloudflare Dashboard)
 * ============================================================================
 * Secrets (set via `wrangler secret put <NAME>` — NEVER commit to source):
 *   - CLOUDINARY_API_KEY      : Cloudinary API Key (kept server-side in Worker)
 *   - CLOUDINARY_API_SECRET   : Cloudinary API Secret (used only for signing)
 *
 * Plaintext Environment Variables (`[vars]` in wrangler.toml):
 *   - CLOUDINARY_CLOUD_NAME   : Your Cloudinary cloud name
 *   - FIREBASE_PROJECT_ID     : "al-shaie-inspection"
 *   - ALLOWED_ORIGINS         : Comma-separated exact HTTPS origins for web clients
 *                               Example: "https://app.example.com,https://admin.example.com"
 *                               (Leave empty if only native Android OkHttp clients call this API.)
 *   - CLOUDINARY_SIGNATURE_ALGORITHM (optional): "SHA-1" (default for Cloudinary Free) or "SHA-256"
 *                               (only set "SHA-256" if enabled in your Cloudinary account settings)
 *
 * API Routes:
 *   - POST    /v1/media/upload   (multipart/form-data: file, purpose, optional entityId, optional reportId)
 *   - POST    /v1/media/delete   (application/json: publicId, purpose, optional reportId, optional entityId)
 *   - OPTIONS /*                 (strict CORS preflight against ALLOWED_ORIGINS)
 *
 * NOTE: This file is standalone and is NOT deployed by this task.
 * ============================================================================
 */

const GOOGLE_JWK_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";
const FIRESTORE_API_ORIGIN = "https://firestore.googleapis.com";
const CLOUDINARY_API_ORIGIN = "https://api.cloudinary.com";

const MAX_UPLOAD_BYTES = 5 * 1024 * 1024; // 5 MiB exact file limit
const MULTIPART_OVERHEAD_BYTES = 64 * 1024; // 64 KiB header/boundary allowance
const MAX_MULTIPART_BODY_BYTES = MAX_UPLOAD_BYTES + MULTIPART_OVERHEAD_BYTES;
const MAX_JSON_BODY_BYTES = 16 * 1024; // 16 KiB limit for delete JSON
const MAX_URL_LENGTH = 1000;
const MAX_PUBLIC_ID_LENGTH = 255;
const MAX_IMAGE_DIMENSION = 20_000;
const FETCH_TIMEOUT_MS = 10_000;
const CLOCK_SKEW_SECONDS = 30;
const MIN_JWK_REFRESH_INTERVAL_MS = 60_000;

const ALLOWED_MEDIA_PUBLIC_ID_FIELDS = new Set([
  "publicId",
  "signaturePublicId",
  "preparedBySignaturePublicId",
  "supervisorSignaturePublicId",
  "driverSignaturePublicId",
  "logoPublicId",
]);

const ID_REGEX = /^[a-zA-Z0-9_-]{1,128}$/;
const ENTITY_ID_REGEX = /^[a-zA-Z0-9_-]{1,64}$/;
const SCOPED_ASSET_UUID_REGEX = /^[0-9a-f]{32}$/;
// Mirrors `firestore.rules` (blocks `..`, `//`, leading/trailing `/` or `.`, empty segments).
const STRICT_PUBLIC_ID_REGEX = /^[a-zA-Z0-9_-]+([./][a-zA-Z0-9_-]+)*$/;
const CLOUD_NAME_REGEX = /^[a-zA-Z0-9_-]{1,64}$/;

const APPROVED_ROLES = new Set([
  "system_admin",
  "general_manager",
  "workshop_manager",
  "accountant",
  "maintenance_supervisor",
  "technician",
]);

const REPORT_CREATOR_ROLES = new Set([
  "system_admin",
  "general_manager",
  "workshop_manager",
  "maintenance_supervisor",
  "technician",
]);

const MANAGEMENT_ROLES = new Set([
  "system_admin",
  "general_manager",
  "workshop_manager",
]);

const ADMIN_OR_GM_ROLES = new Set([
  "system_admin",
  "general_manager",
]);

const MAINTENANCE_CARD_CREATOR_ROLES = new Set([
  "system_admin",
  "general_manager",
  "workshop_manager",
  "maintenance_supervisor",
]);

const EDITABLE_REPORT_STATUSES = new Set([
  "draft",
  "open",
  "in_progress",
]);

const PREPARER_SIGNATURE_ROLES = new Set([
  "system_admin",
  "general_manager",
  "workshop_manager",
  "maintenance_supervisor",
]);

const PURPOSE_TO_FOLDER = Object.freeze({
  company_logo: "branding",
  report_photo: "reports",
  signature_technician: "signatures/technicians",
  signature_preparer: "signatures/preparers",
  signature_manager: "signatures/managers",
  signature_driver: "signatures/drivers",
});

// Master-data collections for independent (non-report) signature assets.
const SIGNATURE_PURPOSE_TO_MASTER_COLLECTION = Object.freeze({
  signature_technician: "technicians",
  signature_preparer: "reportPreparers",
  signature_manager: "workshopManagers",
});

const ALLOWED_UPLOAD_FIELDS = new Set(["file", "purpose", "entityId", "reportId"]);
const ALLOWED_DELETE_FIELDS = new Set(["publicId", "purpose", "reportId", "entityId"]);

// Module-level Google JWK cache (per Worker isolate; respects Cache-Control).
let jwkCache = {
  keysByKid: new Map(),
  expiresAtMs: 0,
  lastFetchedAtMs: 0,
};

class ApiError extends Error {
  constructor(status, code, message) {
    super(message);
    this.status = status;
    this.code = code;
  }
}

export default {
  async fetch(request, env) {
    const cors = evaluateCors(request, env);

    try {
      const url = new URL(request.url);

      if (request.method === "OPTIONS") {
        if (cors.hasOrigin && !cors.allowed) {
          return jsonError(403, "FORBIDDEN", "Origin is not allowed.", {});
        }
        return new Response(null, {
          status: 204,
          headers: {
            ...baseSecurityHeaders(),
            ...cors.headers,
            "Access-Control-Allow-Methods": "POST, OPTIONS",
            "Access-Control-Allow-Headers": "Authorization, Content-Type",
            "Access-Control-Max-Age": "600",
          },
        });
      }

      if (request.method !== "POST") {
        throw new ApiError(405, "METHOD_NOT_ALLOWED", "Only POST and OPTIONS methods are supported.");
      }

      if (cors.hasOrigin && !cors.allowed) {
        return jsonError(403, "FORBIDDEN", "Origin is not allowed.", cors.headers);
      }

      if (url.pathname === "/v1/media/upload") {
        assertRequiredConfig(env);
        const user = await authenticateAndLoadUser(request, env);
        const result = await handleUpload(request, env, user);
        return jsonOk(200, result, cors.headers);
      }

      if (url.pathname === "/v1/media/delete") {
        assertRequiredConfig(env);
        const user = await authenticateAndLoadUser(request, env);
        const result = await handleDelete(request, env, user);
        return jsonOk(200, result, cors.headers);
      }

      throw new ApiError(404, "NOT_FOUND", "Endpoint not found.");
    } catch (err) {
      if (err instanceof ApiError) {
        return jsonError(err.status, err.code, err.message, cors.headers);
      }
      // Never leak stack traces, upstream tokens, or secret names to callers.
      return jsonError(500, "INTERNAL_ERROR", "An unexpected server error occurred.", cors.headers);
    }
  },
};

// ============================================================================
// Configuration & CORS
// ============================================================================

function assertRequiredConfig(env) {
  const projectId = String(env.FIREBASE_PROJECT_ID || "").trim();
  const cloudName = String(env.CLOUDINARY_CLOUD_NAME || "").trim();
  const apiKey = String(env.CLOUDINARY_API_KEY || "").trim();
  const apiSecret = String(env.CLOUDINARY_API_SECRET || "").trim();

  if (!ID_REGEX.test(projectId) || !CLOUD_NAME_REGEX.test(cloudName) || !apiKey || !apiSecret) {
    throw new ApiError(500, "INTERNAL_ERROR", "Worker environment is not fully configured.");
  }
}

function parseAllowedOrigins(rawOrigins) {
  const set = new Set();
  if (!rawOrigins || typeof rawOrigins !== "string") return set;
  for (const entry of rawOrigins.split(",")) {
    const trimmed = entry.trim();
    if (!trimmed || trimmed === "*") continue;
    try {
      const parsed = new URL(trimmed);
      if (parsed.protocol === "https:" && parsed.origin === trimmed) {
        set.add(parsed.origin);
      }
    } catch {
      // Ignore malformed origin entries (fail-closed).
    }
  }
  return set;
}

function evaluateCors(request, env) {
  const origin = request.headers.get("Origin");
  if (!origin) {
    return { hasOrigin: false, allowed: true, headers: {} };
  }
  const allowedOrigins = parseAllowedOrigins(env.ALLOWED_ORIGINS);
  if (allowedOrigins.has(origin)) {
    return {
      hasOrigin: true,
      allowed: true,
      headers: {
        "Access-Control-Allow-Origin": origin,
        "Vary": "Origin",
      },
    };
  }
  return {
    hasOrigin: true,
    allowed: false,
    headers: { "Vary": "Origin" },
  };
}

function baseSecurityHeaders() {
  return {
    "Cache-Control": "no-store",
    "X-Content-Type-Options": "nosniff",
    "Referrer-Policy": "no-referrer",
  };
}

function jsonOk(status, body, corsHeaders) {
  return new Response(JSON.stringify(body), {
    status,
    headers: {
      "Content-Type": "application/json; charset=utf-8",
      ...baseSecurityHeaders(),
      ...corsHeaders,
    },
  });
}

function jsonError(status, code, message, corsHeaders) {
  return new Response(
    JSON.stringify({
      error: { code, message },
    }),
    {
      status,
      headers: {
        "Content-Type": "application/json; charset=utf-8",
        ...baseSecurityHeaders(),
        ...corsHeaders,
      },
    }
  );
}

// ============================================================================
// Firebase JWT Verification & Firestore REST User Context
// ============================================================================

function extractBearerToken(request) {
  const header = request.headers.get("Authorization") || "";
  const match = header.match(/^Bearer\s+([^\s]+)$/);
  if (!match || !match[1]) {
    throw new ApiError(401, "UNAUTHORIZED", "Missing or invalid Authorization Bearer token.");
  }
  return match[1];
}

function base64UrlToBytes(input) {
  if (typeof input !== "string" || input.length === 0) {
    throw new ApiError(401, "UNAUTHORIZED", "Malformed token segment.");
  }
  const normalized = input.replace(/-/g, "+").replace(/_/g, "/");
  const padding = normalized.length % 4;
  if (padding === 1) {
    throw new ApiError(401, "UNAUTHORIZED", "Malformed token encoding.");
  }
  const padded = padding === 0 ? normalized : normalized + "=".repeat(4 - padding);
  const binary = atob(padded);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

function decodeJwtPartJson(segment) {
  try {
    const bytes = base64UrlToBytes(segment);
    return JSON.parse(new TextDecoder().decode(bytes));
  } catch {
    throw new ApiError(401, "UNAUTHORIZED", "Malformed JWT payload.");
  }
}

function parseMaxAgeSeconds(cacheControlHeader) {
  if (!cacheControlHeader) return 3600;
  const match = cacheControlHeader.match(/max-age=(\d+)/i);
  if (!match) return 3600;
  const parsed = Number.parseInt(match[1], 10);
  if (!Number.isFinite(parsed)) return 3600;
  return Math.min(Math.max(parsed, 60), 21_600);
}

async function fetchGoogleJwk(kid) {
  const nowMs = Date.now();
  const cacheValid = jwkCache.keysByKid.size > 0 && nowMs < jwkCache.expiresAtMs;
  if (cacheValid && jwkCache.keysByKid.has(kid)) {
    return jwkCache.keysByKid.get(kid);
  }

  // Throttle forced refreshes on unknown kid to avoid outbound storms.
  if (cacheValid && nowMs - jwkCache.lastFetchedAtMs < MIN_JWK_REFRESH_INTERVAL_MS) {
    return null;
  }

  let response;
  try {
    response = await fetch(GOOGLE_JWK_URL, {
      method: "GET",
      signal: AbortSignal.timeout(FETCH_TIMEOUT_MS),
    });
  } catch {
    throw new ApiError(503, "UPSTREAM_ERROR", "Unable to fetch authentication keys.");
  }

  if (!response.ok) {
    throw new ApiError(503, "UPSTREAM_ERROR", "Authentication key service unavailable.");
  }

  let payload;
  try {
    payload = await response.json();
  } catch {
    throw new ApiError(503, "UPSTREAM_ERROR", "Invalid authentication key response.");
  }

  const nextMap = new Map();
  if (Array.isArray(payload?.keys)) {
    for (const jwk of payload.keys) {
      if (jwk && typeof jwk.kid === "string" && jwk.kty === "RSA" && jwk.n && jwk.e) {
        nextMap.set(jwk.kid, jwk);
      }
    }
  }
  if (nextMap.size === 0) {
    throw new ApiError(503, "UPSTREAM_ERROR", "No valid authentication keys returned.");
  }

  const maxAgeSec = parseMaxAgeSeconds(response.headers.get("Cache-Control"));
  jwkCache = {
    keysByKid: nextMap,
    expiresAtMs: nowMs + maxAgeSec * 1000,
    lastFetchedAtMs: nowMs,
  };

  return nextMap.get(kid) || null;
}

async function verifyFirebaseIdToken(idToken, projectId) {
  const parts = idToken.split(".");
  if (parts.length !== 3) {
    throw new ApiError(401, "UNAUTHORIZED", "Invalid Firebase ID token format.");
  }
  const [headerB64, payloadB64, signatureB64] = parts;
  const header = decodeJwtPartJson(headerB64);
  const payload = decodeJwtPartJson(payloadB64);

  if (header?.alg !== "RS256" || typeof header?.kid !== "string" || !header.kid) {
    throw new ApiError(401, "UNAUTHORIZED", "Unsupported or invalid token header.");
  }

  const jwk = await fetchGoogleJwk(header.kid);
  if (!jwk) {
    throw new ApiError(401, "UNAUTHORIZED", "Token signing key not recognized.");
  }

  let cryptoKey;
  try {
    cryptoKey = await crypto.subtle.importKey(
      "jwk",
      jwk,
      { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
      false,
      ["verify"]
    );
  } catch {
    throw new ApiError(503, "UPSTREAM_ERROR", "Unable to import signing key.");
  }

  const signingInput = new TextEncoder().encode(`${headerB64}.${payloadB64}`);
  const signatureBytes = base64UrlToBytes(signatureB64);
  const validSignature = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    signatureBytes,
    signingInput
  );
  if (!validSignature) {
    throw new ApiError(401, "UNAUTHORIZED", "Invalid Firebase ID token signature.");
  }

  const nowSec = Math.floor(Date.now() / 1000);
  const expectedIssuer = `https://securetoken.google.com/${projectId}`;

  if (payload?.aud !== projectId || payload?.iss !== expectedIssuer) {
    throw new ApiError(401, "UNAUTHORIZED", "Token audience or issuer mismatch.");
  }
  if (
    typeof payload?.exp !== "number" ||
    !Number.isFinite(payload.exp) ||
    typeof payload?.iat !== "number" ||
    !Number.isFinite(payload.iat) ||
    payload.exp <= payload.iat
  ) {
    throw new ApiError(401, "UNAUTHORIZED", "Token timestamps are invalid.");
  }
  if (payload.exp <= nowSec - CLOCK_SKEW_SECONDS) {
    throw new ApiError(401, "UNAUTHORIZED", "Firebase ID token has expired.");
  }
  if (payload.iat > nowSec + CLOCK_SKEW_SECONDS) {
    throw new ApiError(401, "UNAUTHORIZED", "Firebase ID token issue time is in the future.");
  }
  if (
    typeof payload?.auth_time !== "number" ||
    !Number.isFinite(payload.auth_time) ||
    payload.auth_time > nowSec + CLOCK_SKEW_SECONDS
  ) {
    throw new ApiError(401, "UNAUTHORIZED", "Invalid token auth_time claim.");
  }
  if (typeof payload?.sub !== "string" || !ID_REGEX.test(payload.sub)) {
    throw new ApiError(401, "UNAUTHORIZED", "Invalid Firebase user UID claim.");
  }

  return payload.sub;
}

async function fetchFirestoreDocument(projectId, collection, docId, idToken) {
  if (!ID_REGEX.test(collection) || !ID_REGEX.test(docId)) {
    throw new ApiError(400, "INVALID_INPUT", "Invalid document identifier.");
  }
  const url = `${FIRESTORE_API_ORIGIN}/v1/projects/${encodeURIComponent(
    projectId
  )}/databases/(default)/documents/${encodeURIComponent(collection)}/${encodeURIComponent(docId)}`;

  let response;
  try {
    response = await fetch(url, {
      method: "GET",
      headers: {
        Authorization: `Bearer ${idToken}`,
      },
      signal: AbortSignal.timeout(FETCH_TIMEOUT_MS),
    });
  } catch {
    throw new ApiError(503, "UPSTREAM_ERROR", "Unable to verify account with Firestore.");
  }

  if (response.status === 404) {
    return null;
  }
  if (response.status === 401) {
    throw new ApiError(401, "UNAUTHORIZED", "Firestore rejected the Firebase ID token.");
  }
  if (response.status === 403) {
    throw new ApiError(403, "FORBIDDEN", "Access to Firestore document was denied.");
  }
  if (!response.ok) {
    throw new ApiError(503, "UPSTREAM_ERROR", "Firestore service is temporarily unavailable.");
  }

  try {
    return await response.json();
  } catch {
    throw new ApiError(503, "UPSTREAM_ERROR", "Invalid response from Firestore.");
  }
}

function getFirestoreString(fields, key) {
  const val = fields?.[key]?.stringValue;
  return typeof val === "string" ? val : "";
}

function getFirestoreBoolean(fields, key) {
  return fields?.[key]?.booleanValue === true;
}

function getFirestoreStringArray(fields, key) {
  const values = fields?.[key]?.arrayValue?.values;
  if (!Array.isArray(values)) return [];
  return values
    .map((entry) => (typeof entry?.stringValue === "string" ? entry.stringValue : ""))
    .filter(Boolean);
}

async function authenticateAndLoadUser(request, env) {
  const projectId = String(env.FIREBASE_PROJECT_ID).trim();
  const idToken = extractBearerToken(request);
  const uid = await verifyFirebaseIdToken(idToken, projectId);

  const userDoc = await fetchFirestoreDocument(projectId, "users", uid, idToken);
  if (!userDoc || !userDoc.fields) {
    throw new ApiError(403, "FORBIDDEN", "User profile was not found.");
  }

  const expectedSuffix = `/documents/users/${uid}`;
  if (typeof userDoc.name !== "string" || !userDoc.name.endsWith(expectedSuffix)) {
    throw new ApiError(403, "FORBIDDEN", "User profile identity mismatch.");
  }

  const active = getFirestoreBoolean(userDoc.fields, "active");
  const companyId = getFirestoreString(userDoc.fields, "companyId").trim();
  const role = getFirestoreString(userDoc.fields, "role").trim();

  if (!active) {
    throw new ApiError(403, "FORBIDDEN", "Account is inactive.");
  }
  if (!ID_REGEX.test(companyId)) {
    throw new ApiError(403, "FORBIDDEN", "Account is not assigned to a valid company.");
  }
  if (!APPROVED_ROLES.has(role)) {
    throw new ApiError(403, "FORBIDDEN", "Account role is not permitted.");
  }

  return { uid, companyId, role, idToken, projectId };
}

// ============================================================================
// Ownership & RBAC Checks
// ============================================================================

function requirePurpose(rawPurpose) {
  const purpose = String(rawPurpose || "").trim().toLowerCase();
  if (!Object.prototype.hasOwnProperty.call(PURPOSE_TO_FOLDER, purpose)) {
    throw new ApiError(400, "INVALID_INPUT", "Invalid media purpose.");
  }
  return purpose;
}

function requireOptionalEntityId(rawValue) {
  const trimmed = String(rawValue || "").trim();
  if (!trimmed) return "";
  if (!ENTITY_ID_REGEX.test(trimmed)) {
    throw new ApiError(400, "INVALID_INPUT", "Invalid entityId format.");
  }
  return trimmed;
}

function requireOptionalReportId(rawValue) {
  const trimmed = String(rawValue || "").trim();
  if (!trimmed) return "";
  if (!ID_REGEX.test(trimmed)) {
    throw new ApiError(400, "INVALID_INPUT", "Invalid reportId format.");
  }
  return trimmed;
}

function assertRoleAllowsDocStatus(role, status) {
  if (ADMIN_OR_GM_ROLES.has(role)) return;
  if (role === "workshop_manager") {
    if (status === "closed") {
      throw new ApiError(403, "FORBIDDEN", "Closed documents cannot be modified by workshop_manager.");
    }
    return;
  }
  if (role === "maintenance_supervisor") {
    if (status === "approved" || status === "closed") {
      throw new ApiError(403, "FORBIDDEN", "Approved or closed documents cannot be modified by maintenance_supervisor.");
    }
    return;
  }
  if (role === "technician") {
    if (!EDITABLE_REPORT_STATUSES.has(status)) {
      throw new ApiError(403, "FORBIDDEN", "Report is locked and cannot be modified by technician.");
    }
    return;
  }
  throw new ApiError(403, "FORBIDDEN", "Role is not allowed to modify this document.");
}

function assertDocIdentity(doc, collection, docId, errorMessage) {
  const expectedSuffix = `/documents/${collection}/${docId}`;
  if (typeof doc?.name !== "string" || !doc.name.endsWith(expectedSuffix)) {
    throw new ApiError(403, "FORBIDDEN", errorMessage || "Referenced document identity mismatch.");
  }
}

async function verifyReportForRole(user, reportId, { enforceEditableStatus = true } = {}) {
  if (!reportId) {
    throw new ApiError(400, "INVALID_INPUT", "reportId is required to verify report permissions.");
  }
  const reportDoc = await fetchFirestoreDocument(
    user.projectId,
    "inspectionReports",
    reportId,
    user.idToken
  );
  if (!reportDoc || !reportDoc.fields) {
    throw new ApiError(403, "FORBIDDEN", "Referenced report was not found or inaccessible.");
  }
  assertDocIdentity(reportDoc, "inspectionReports", reportId, "Report document identity mismatch.");

  const reportCompanyId = getFirestoreString(reportDoc.fields, "companyId").trim();
  const status = getFirestoreString(reportDoc.fields, "status").trim().toLowerCase();
  const createdBy = getFirestoreString(reportDoc.fields, "createdBy").trim();
  const assignedUids = getFirestoreStringArray(reportDoc.fields, "assignedTechnicianUids");

  if (reportCompanyId !== user.companyId) {
    throw new ApiError(403, "FORBIDDEN", "Report does not belong to your company.");
  }
  if (enforceEditableStatus) {
    assertRoleAllowsDocStatus(user.role, status);
  }
  if (user.role === "technician") {
    const isOwnerOrAssigned = createdBy === user.uid || assignedUids.includes(user.uid);
    if (!isOwnerOrAssigned) {
      throw new ApiError(403, "FORBIDDEN", "You do not have permission for this report.");
    }
  }
  return reportDoc;
}

async function verifyMaintenanceCardOrReport(user, reportId, { requireCardDoc = false, enforceEditableStatus = true } = {}) {
  if (!reportId) {
    throw new ApiError(400, "INVALID_INPUT", "reportId is required to verify maintenance card permissions.");
  }

  const cardDoc = await fetchFirestoreDocument(
    user.projectId,
    "maintenanceCards",
    reportId,
    user.idToken
  );
  if (cardDoc && cardDoc.fields) {
    assertDocIdentity(cardDoc, "maintenanceCards", reportId, "Maintenance card document identity mismatch.");

    const cardCompanyId = getFirestoreString(cardDoc.fields, "companyId").trim();
    const cardReportId = getFirestoreString(cardDoc.fields, "reportId").trim();
    const cardStatus = getFirestoreString(cardDoc.fields, "status").trim().toLowerCase();
    const cardCreatedBy = getFirestoreString(cardDoc.fields, "createdBy").trim();
    const cardAssignedUids = getFirestoreStringArray(cardDoc.fields, "assignedTechnicianUids");

    if (cardCompanyId !== user.companyId || (cardReportId && cardReportId !== reportId)) {
      throw new ApiError(403, "FORBIDDEN", "Maintenance card does not belong to your company or report.");
    }
    if (enforceEditableStatus) {
      assertRoleAllowsDocStatus(user.role, cardStatus);
    }
    if (user.role === "technician") {
      // Matches `firestore.rules` (`canUpdateCard`): technician must own or be assigned to the card.
      const isOwnerOrAssigned = cardCreatedBy === user.uid || cardAssignedUids.includes(user.uid);
      if (!isOwnerOrAssigned) {
        throw new ApiError(403, "FORBIDDEN", "You do not have permission for this maintenance card.");
      }
    }
    return cardDoc;
  }

  // Technicians cannot create new maintenance cards (`firestore.rules` line 1202),
  // so never fall back to the parent report for technician driver-signature requests.
  if (requireCardDoc || user.role === "technician") {
    throw new ApiError(403, "FORBIDDEN", "Referenced maintenance card was not found or inaccessible.");
  }

  // Allow management/supervisor roles to upload driver signature when preparing a new card for an existing company report.
  return await verifyReportForRole(user, reportId, { enforceEditableStatus });
}

async function verifyMasterEntryForSignature(user, purpose, entityId, action = "modify") {
  const collection = SIGNATURE_PURPOSE_TO_MASTER_COLLECTION[purpose];
  if (!collection) {
    throw new ApiError(403, "FORBIDDEN", "This media purpose does not support master-data operations.");
  }
  if (!MANAGEMENT_ROLES.has(user.role)) {
    throw new ApiError(
      403,
      "FORBIDDEN",
      `Only system_admin, general_manager, or workshop_manager can ${action} master-data signatures.`
    );
  }
  if (!entityId) {
    throw new ApiError(400, "INVALID_INPUT", `entityId is required for master-data signature ${action}.`);
  }

  const masterDoc = await fetchFirestoreDocument(
    user.projectId,
    collection,
    entityId,
    user.idToken
  );
  if (!masterDoc || !masterDoc.fields) {
    throw new ApiError(403, "FORBIDDEN", "Referenced master-data record was not found or inaccessible.");
  }
  assertDocIdentity(masterDoc, collection, entityId, "Master-data record identity mismatch.");

  const masterCompanyId = getFirestoreString(masterDoc.fields, "companyId").trim();
  if (masterCompanyId !== user.companyId) {
    throw new ApiError(403, "FORBIDDEN", "Master-data record does not belong to your company.");
  }
  return masterDoc;
}

function collectFirestorePublicIds(node, outSet, currentKey = "") {
  if (!node || typeof node !== "object") return;
  if (typeof node.stringValue === "string" && ALLOWED_MEDIA_PUBLIC_ID_FIELDS.has(currentKey)) {
    const trimmed = node.stringValue.trim();
    if (trimmed) outSet.add(trimmed);
    return;
  }
  if (Array.isArray(node.values)) {
    for (const item of node.values) collectFirestorePublicIds(item, outSet, currentKey);
    return;
  }
  if (node.arrayValue) collectFirestorePublicIds(node.arrayValue, outSet, currentKey);
  if (node.mapValue?.fields) {
    for (const [key, val] of Object.entries(node.mapValue.fields)) {
      collectFirestorePublicIds(val, outSet, key);
    }
  }
  if (node.fields) {
    for (const [key, val] of Object.entries(node.fields)) {
      collectFirestorePublicIds(val, outSet, key);
    }
  }
}

function isValidWorkerScopedPublicId(publicId, expectedPrefix, scopeId) {
  if (!expectedPrefix || !scopeId || !publicId.startsWith(expectedPrefix)) {
    return false;
  }
  const remainder = publicId.slice(expectedPrefix.length);
  const scopePrefix = `${scopeId}_`;
  if (!remainder.startsWith(scopePrefix)) {
    return false;
  }
  // Must match the exact 32-char lowercase hex UUID issued by `buildSafePublicId`
  // so arbitrary prefixes, nested segments, or colliding IDs (e.g. `rep` vs `rep_1`) cannot pass.
  const uuidPart = remainder.slice(scopePrefix.length);
  return SCOPED_ASSET_UUID_REGEX.test(uuidPart);
}

function assertPublicIdLinkedToDoc(
  publicId,
  expectedPrefix,
  scopeId,
  doc,
  { allowScopedOrphan = false, expectedCollection = "" } = {}
) {
  if (!doc || !doc.fields || !scopeId) {
    throw new ApiError(403, "FORBIDDEN", "A valid referenced document is required to verify asset ownership.");
  }
  if (expectedCollection) {
    assertDocIdentity(doc, expectedCollection, scopeId, "Asset record identity mismatch.");
  } else if (typeof doc.name !== "string" || !doc.name.includes("/documents/") || !doc.name.endsWith(`/${scopeId}`)) {
    throw new ApiError(403, "FORBIDDEN", "Asset record identity mismatch.");
  }

  const linkedPublicIds = new Set();
  collectFirestorePublicIds(doc, linkedPublicIds);
  if (linkedPublicIds.has(publicId)) {
    return;
  }

  // Only permit deleting an unlinked asset when it strictly matches the Worker-issued
  // `{scopeId}_{uuid32hex}` format for THIS verified record (supports orphan cleanup and
  // post-Firestore-update deletion of replaced scoped master signatures).
  if (allowScopedOrphan && isValidWorkerScopedPublicId(publicId, expectedPrefix, scopeId)) {
    return;
  }

  throw new ApiError(403, "FORBIDDEN", "Asset is not linked to the specified record.");
}

async function assertUploadAuthorized(user, purpose, { reportId, entityId }) {
  if (user.role === "accountant") {
    throw new ApiError(403, "FORBIDDEN", "Accountant role cannot upload media.");
  }
  if (purpose === "company_logo") {
    if (!ADMIN_OR_GM_ROLES.has(user.role)) {
      throw new ApiError(403, "FORBIDDEN", "Only system_admin or general_manager can upload company logo.");
    }
    if (reportId) {
      throw new ApiError(400, "INVALID_INPUT", "reportId is not supported for company_logo uploads.");
    }
    if (entityId && entityId !== user.companyId) {
      throw new ApiError(403, "FORBIDDEN", "company_logo entityId must match your company.");
    }
    return;
  }
  if (purpose === "signature_driver") {
    if (!reportId) {
      throw new ApiError(400, "INVALID_INPUT", "reportId is required for signature_driver uploads.");
    }
    if (user.role === "technician") {
      // Matches `firestore.rules` (`canUpdateCard`): technician may upload driver signature ONLY
      // for an existing owned/assigned maintenance card in draft/open/in_progress status.
      await verifyMaintenanceCardOrReport(user, reportId, {
        requireCardDoc: true,
        enforceEditableStatus: true,
      });
      return;
    }
    if (!MAINTENANCE_CARD_CREATOR_ROLES.has(user.role)) {
      throw new ApiError(403, "FORBIDDEN", "Role is not allowed to upload driver signatures.");
    }
    await verifyMaintenanceCardOrReport(user, reportId, {
      requireCardDoc: false,
      enforceEditableStatus: true,
    });
    return;
  }
  if (purpose === "report_photo") {
    if (!REPORT_CREATOR_ROLES.has(user.role)) {
      throw new ApiError(403, "FORBIDDEN", "Role is not allowed to upload report photos.");
    }
    if (entityId) {
      throw new ApiError(400, "INVALID_INPUT", "entityId is not supported for report_photo; provide reportId.");
    }
    if (!reportId) {
      throw new ApiError(400, "INVALID_INPUT", "reportId is required for report_photo uploads.");
    }
    await verifyReportForRole(user, reportId, { enforceEditableStatus: true });
    return;
  }

  // signature_technician, signature_preparer, signature_manager
  if (reportId && entityId) {
    throw new ApiError(
      400,
      "INVALID_INPUT",
      "Provide either reportId (for report media) or entityId (for master-data signatures), not both."
    );
  }
  if (!reportId && !entityId) {
    throw new ApiError(
      400,
      "INVALID_INPUT",
      "Provide either reportId (for report media) or entityId (for master-data signatures)."
    );
  }

  // Branch A: Master-data signature upload (technicians / reportPreparers / workshopManagers).
  // Strictly requires MANAGEMENT_ROLES and an existing record in the same company.
  if (entityId) {
    await verifyMasterEntryForSignature(user, purpose, entityId, "upload");
    return;
  }

  // Branch B: Report signature snapshot upload.
  if (purpose === "signature_preparer") {
    // Matches `firestore.rules` (`techAllowedCreateFields` / `canUpdateReportScalars`):
    // technician cannot set preparedBySignatureUrl/PublicId.
    if (!PREPARER_SIGNATURE_ROLES.has(user.role)) {
      throw new ApiError(403, "FORBIDDEN", "Technician cannot upload preparer signatures.");
    }
  } else if (purpose === "signature_manager") {
    // Matches `firestore.rules` (`supAllowedCreateFields` / `techAllowedCreateFields` / `canUpdateReportScalars`):
    // neither maintenance_supervisor nor technician may set supervisorSignatureUrl/PublicId.
    if (!MANAGEMENT_ROLES.has(user.role)) {
      throw new ApiError(
        403,
        "FORBIDDEN",
        "Only system_admin, general_manager, or workshop_manager can upload manager signatures."
      );
    }
  } else if (!REPORT_CREATOR_ROLES.has(user.role)) {
    throw new ApiError(403, "FORBIDDEN", "Role is not allowed to upload this media purpose.");
  }

  await verifyReportForRole(user, reportId, { enforceEditableStatus: true });
}

async function assertDeleteAuthorized(user, purpose, publicId, { reportId, entityId }) {
  if (user.role === "accountant") {
    throw new ApiError(403, "FORBIDDEN", "Accountant role cannot delete media.");
  }

  const folderSegment = PURPOSE_TO_FOLDER[purpose];
  const expectedPrefix = `al-shaie/${user.companyId}/${folderSegment}/`;
  if (!publicId.startsWith(expectedPrefix) || publicId.length <= expectedPrefix.length) {
    throw new ApiError(403, "FORBIDDEN", "Asset does not belong to your company or purpose folder.");
  }

  if (reportId && entityId) {
    throw new ApiError(
      400,
      "INVALID_INPUT",
      "Provide either reportId (for report/card media) or entityId (for master-data signatures), not both."
    );
  }

  // Prevent arbitrary company_logo deletion outside admin/GM roles.
  if (purpose === "company_logo") {
    if (!ADMIN_OR_GM_ROLES.has(user.role)) {
      throw new ApiError(403, "FORBIDDEN", "Only system_admin or general_manager can delete company logo.");
    }
    if (reportId) {
      throw new ApiError(400, "INVALID_INPUT", "reportId is not supported for company_logo deletions.");
    }
    if (entityId && entityId !== user.companyId) {
      throw new ApiError(403, "FORBIDDEN", "company_logo entityId must match your company.");
    }
    return;
  }

  // Matches `firestore.rules`: technician cannot modify preparer or manager signatures;
  // maintenance_supervisor cannot modify manager signatures.
  if (purpose === "signature_preparer" && !PREPARER_SIGNATURE_ROLES.has(user.role)) {
    throw new ApiError(403, "FORBIDDEN", "Technician cannot delete preparer signatures.");
  }
  if (purpose === "signature_manager" && !MANAGEMENT_ROLES.has(user.role)) {
    throw new ApiError(
      403,
      "FORBIDDEN",
      "Only system_admin, general_manager, or workshop_manager can delete manager signatures."
    );
  }

  const isMasterSignaturePurpose = Object.prototype.hasOwnProperty.call(
    SIGNATURE_PURPOSE_TO_MASTER_COLLECTION,
    purpose
  );

  // Branch 1: Independent master-data signature deletion (technicians / reportPreparers / workshopManagers).
  // Verified via entityId against the corresponding master collection without requiring reportId.
  if (entityId) {
    if (!isMasterSignaturePurpose) {
      throw new ApiError(400, "INVALID_INPUT", "entityId is only supported for master-data signature deletions.");
    }
    const collection = SIGNATURE_PURPOSE_TO_MASTER_COLLECTION[purpose];
    const masterDoc = await verifyMasterEntryForSignature(user, purpose, entityId, "delete");
    assertPublicIdLinkedToDoc(publicId, expectedPrefix, entityId, masterDoc, {
      allowScopedOrphan: true,
      expectedCollection: collection,
    });
    return;
  }

  // All non-company_logo, non-master deletions MUST specify reportId so the target report/card
  // and asset linkage/orphan ownership are verified before deleting from Cloudinary.
  if (!reportId) {
    throw new ApiError(400, "INVALID_INPUT", "reportId is required to delete report or maintenance card media.");
  }

  // Branch 2: Admin/GM may delete report/card media across editable or finalized statuses,
  // but strictly verified against the specified report/card and company.
  if (ADMIN_OR_GM_ROLES.has(user.role)) {
    if (purpose === "signature_driver") {
      const cardOrReport = await verifyMaintenanceCardOrReport(user, reportId, {
        requireCardDoc: false,
        enforceEditableStatus: false,
      });
      assertPublicIdLinkedToDoc(publicId, expectedPrefix, reportId, cardOrReport, {
        allowScopedOrphan: true,
      });
    } else {
      const reportDoc = await verifyReportForRole(user, reportId, {
        enforceEditableStatus: false,
      });
      assertPublicIdLinkedToDoc(publicId, expectedPrefix, reportId, reportDoc, {
        allowScopedOrphan: true,
        expectedCollection: "inspectionReports",
      });
    }
    return;
  }

  // Branch 3: Operational roles deleting driver signature on a maintenance card.
  if (purpose === "signature_driver") {
    if (user.role === "technician") {
      // Matches `firestore.rules` (`canUpdateCard`): existing card owned/assigned and draft/open/in_progress.
      // (Card creation already enforces same-company parent report, and companyId/reportId are immutable.)
      const cardDoc = await verifyMaintenanceCardOrReport(user, reportId, {
        requireCardDoc: true,
        enforceEditableStatus: true,
      });
      assertPublicIdLinkedToDoc(publicId, expectedPrefix, reportId, cardDoc, {
        allowScopedOrphan: true,
        expectedCollection: "maintenanceCards",
      });
      return;
    }
    if (!MAINTENANCE_CARD_CREATOR_ROLES.has(user.role)) {
      throw new ApiError(403, "FORBIDDEN", "Role is not allowed to delete driver signatures.");
    }
    const cardDoc = await verifyMaintenanceCardOrReport(user, reportId, {
      requireCardDoc: true,
      enforceEditableStatus: true,
    });
    await verifyReportForRole(user, reportId, { enforceEditableStatus: true });
    assertPublicIdLinkedToDoc(publicId, expectedPrefix, reportId, cardDoc, {
      allowScopedOrphan: true,
      expectedCollection: "maintenanceCards",
    });
    return;
  }

  // Branch 4: Operational roles deleting report-scoped media (photos & report signature snapshots).
  if (!REPORT_CREATOR_ROLES.has(user.role)) {
    throw new ApiError(403, "FORBIDDEN", "Role is not permitted to delete this media.");
  }

  const reportDoc = await verifyReportForRole(user, reportId, { enforceEditableStatus: true });
  assertPublicIdLinkedToDoc(publicId, expectedPrefix, reportId, reportDoc, {
    allowScopedOrphan: true,
    expectedCollection: "inspectionReports",
  });
}

// ============================================================================
// Streaming Size Cap, Magic Bytes & Multipart Handling
// ============================================================================

async function readBodyWithLimit(request, maxBytes) {
  const contentLengthHeader = request.headers.get("Content-Length");
  if (contentLengthHeader !== null) {
    const declaredLength = Number(contentLengthHeader);
    if (!Number.isFinite(declaredLength) || declaredLength < 0) {
      throw new ApiError(400, "INVALID_INPUT", "Invalid Content-Length header.");
    }
    if (declaredLength > maxBytes) {
      throw new ApiError(413, "PAYLOAD_TOO_LARGE", "Request body exceeds maximum allowed size.");
    }
  }

  if (!request.body) {
    throw new ApiError(400, "INVALID_INPUT", "Request body is empty.");
  }

  const reader = request.body.getReader();
  const chunks = [];
  let totalBytes = 0;

  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    totalBytes += value.byteLength;
    if (totalBytes > maxBytes) {
      await reader.cancel();
      throw new ApiError(413, "PAYLOAD_TOO_LARGE", "Request body exceeds maximum allowed size.");
    }
    chunks.push(value);
  }

  const combined = new Uint8Array(totalBytes);
  let offset = 0;
  for (const chunk of chunks) {
    combined.set(chunk, offset);
    offset += chunk.byteLength;
  }
  return combined;
}

function detectImageTypeFromMagicBytes(bytes) {
  if (!(bytes instanceof Uint8Array) || bytes.length < 12) return null;

  // JPEG: FF D8 FF
  if (bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff) {
    return { format: "jpg", mimeType: "image/jpeg", allowedFormats: "jpg,jpeg" };
  }

  // PNG: 89 50 4E 47 0D 0A 1A 0A
  if (
    bytes[0] === 0x89 &&
    bytes[1] === 0x50 &&
    bytes[2] === 0x4e &&
    bytes[3] === 0x47 &&
    bytes[4] === 0x0d &&
    bytes[5] === 0x0a &&
    bytes[6] === 0x1a &&
    bytes[7] === 0x0a
  ) {
    return { format: "png", mimeType: "image/png", allowedFormats: "png" };
  }

  // WebP: "RIFF" at 0..3 and "WEBP" at 8..11
  if (
    bytes[0] === 0x52 &&
    bytes[1] === 0x49 &&
    bytes[2] === 0x46 &&
    bytes[3] === 0x46 &&
    bytes[8] === 0x57 &&
    bytes[9] === 0x45 &&
    bytes[10] === 0x42 &&
    bytes[11] === 0x50
  ) {
    return { format: "webp", mimeType: "image/webp", allowedFormats: "webp" };
  }

  return null;
}

// ============================================================================
// Cloudinary Signing & API Calls
// ============================================================================

async function signCloudinaryParams(params, apiSecret, rawAlgorithm) {
  const algo = String(rawAlgorithm || "SHA-1").trim().toUpperCase() === "SHA-256"
    ? "SHA-256"
    : "SHA-1";
  const serialized = Object.keys(params)
    .sort()
    .map((key) => `${key}=${params[key]}`)
    .join("&");
  const digestBuffer = await crypto.subtle.digest(
    algo,
    new TextEncoder().encode(serialized + apiSecret)
  );
  const digestBytes = new Uint8Array(digestBuffer);
  return Array.from(digestBytes)
    .map((b) => b.toString(16).padStart(2, "0"))
    .join("");
}

function buildSafePublicId(companyId, purpose, scopeId) {
  if (purpose !== "company_logo" && !scopeId) {
    throw new ApiError(
      400,
      "INVALID_INPUT",
      "A valid reportId or entityId is required to generate a scoped publicId."
    );
  }
  const folderSegment = PURPOSE_TO_FOLDER[purpose];
  const uuid = crypto.randomUUID().replace(/-/g, "");
  const suffix = scopeId ? `${scopeId}_${uuid}` : uuid;
  const fullPublicId = `al-shaie/${companyId}/${folderSegment}/${suffix}`;
  if (
    fullPublicId.length > MAX_PUBLIC_ID_LENGTH ||
    !STRICT_PUBLIC_ID_REGEX.test(fullPublicId)
  ) {
    throw new ApiError(400, "INVALID_INPUT", "Generated publicId failed safety validation.");
  }
  return fullPublicId;
}

async function handleUpload(request, env, user) {
  const contentType = request.headers.get("Content-Type") || "";
  if (!contentType.toLowerCase().startsWith("multipart/form-data")) {
    throw new ApiError(400, "INVALID_INPUT", "Content-Type must be multipart/form-data.");
  }

  const rawBody = await readBodyWithLimit(request, MAX_MULTIPART_BODY_BYTES);
  let formData;
  try {
    const boundedReq = new Request("https://internal.local/upload", {
      method: "POST",
      headers: { "Content-Type": contentType },
      body: rawBody,
    });
    formData = await boundedReq.formData();
  } catch {
    throw new ApiError(400, "INVALID_INPUT", "Malformed multipart/form-data payload.");
  }

  // Reject unexpected OR duplicate form fields (never accept client companyId, role, folder, publicId).
  const seenFields = new Set();
  for (const key of formData.keys()) {
    if (!ALLOWED_UPLOAD_FIELDS.has(key)) {
      throw new ApiError(400, "INVALID_INPUT", `Unexpected form field '${key}'.`);
    }
    if (seenFields.has(key)) {
      throw new ApiError(400, "INVALID_INPUT", `Duplicate form field '${key}' is not allowed.`);
    }
    seenFields.add(key);
  }

  const rawFile = formData.get("file");
  if (!(rawFile instanceof File)) {
    throw new ApiError(400, "INVALID_INPUT", "Exactly one 'file' field is required.");
  }
  const file = rawFile;
  if (file.size < 1) {
    throw new ApiError(400, "INVALID_INPUT", "Uploaded file is empty.");
  }
  if (file.size > MAX_UPLOAD_BYTES) {
    throw new ApiError(413, "PAYLOAD_TOO_LARGE", "Image file exceeds maximum allowed size (5 MiB).");
  }

  const rawPurpose = formData.get("purpose");
  const rawEntityId = formData.get("entityId");
  const rawReportId = formData.get("reportId");
  if (typeof rawPurpose !== "string") {
    throw new ApiError(400, "INVALID_INPUT", "purpose must be a text field.");
  }
  if (rawEntityId !== null && typeof rawEntityId !== "string") {
    throw new ApiError(400, "INVALID_INPUT", "entityId must be a text field.");
  }
  if (rawReportId !== null && typeof rawReportId !== "string") {
    throw new ApiError(400, "INVALID_INPUT", "reportId must be a text field.");
  }

  const purpose = requirePurpose(rawPurpose);
  const entityId = requireOptionalEntityId(rawEntityId || "");
  const explicitReportId = requireOptionalReportId(rawReportId || "");

  // Keep reportId and entityId cleanly separated; for signature_driver allow entityId fallback
  // until CloudWorkerUploadRequest adds a dedicated reportId field (reject conflicting values).
  if (purpose === "signature_driver" && explicitReportId && entityId && explicitReportId !== entityId) {
    throw new ApiError(400, "INVALID_INPUT", "Provide matching or single reportId/entityId for signature_driver.");
  }
  const effectiveReportId = purpose === "signature_driver"
    ? (explicitReportId || entityId)
    : explicitReportId;

  await assertUploadAuthorized(user, purpose, { reportId: effectiveReportId, entityId });

  const fileBytes = new Uint8Array(await file.arrayBuffer());
  if (fileBytes.byteLength < 1 || fileBytes.byteLength > MAX_UPLOAD_BYTES) {
    throw new ApiError(413, "PAYLOAD_TOO_LARGE", "Image file exceeds maximum allowed size (5 MiB).");
  }

  const detected = detectImageTypeFromMagicBytes(fileBytes);
  if (!detected) {
    throw new ApiError(
      415,
      "UNSUPPORTED_MEDIA_TYPE",
      "Only valid JPEG, PNG, and WebP images are accepted."
    );
  }

  const safePublicId = buildSafePublicId(user.companyId, purpose, effectiveReportId || entityId);
  const timestamp = String(Math.floor(Date.now() / 1000));

  // Send full `public_id` without a separate `folder` param to prevent double-nested folders.
  const signedParams = {
    allowed_formats: detected.allowedFormats,
    overwrite: "false",
    public_id: safePublicId,
    timestamp,
  };
  const signature = await signCloudinaryParams(
    signedParams,
    String(env.CLOUDINARY_API_SECRET),
    env.CLOUDINARY_SIGNATURE_ALGORITHM
  );

  const cloudinaryForm = new FormData();
  cloudinaryForm.append(
    "file",
    new Blob([fileBytes], { type: detected.mimeType }),
    `upload.${detected.format}`
  );
  cloudinaryForm.append("api_key", String(env.CLOUDINARY_API_KEY));
  cloudinaryForm.append("timestamp", timestamp);
  cloudinaryForm.append("public_id", safePublicId);
  cloudinaryForm.append("overwrite", "false");
  cloudinaryForm.append("allowed_formats", detected.allowedFormats);
  cloudinaryForm.append("signature", signature);

  const cloudName = String(env.CLOUDINARY_CLOUD_NAME).trim();
  const uploadUrl = `${CLOUDINARY_API_ORIGIN}/v1_1/${encodeURIComponent(cloudName)}/image/upload`;

  let upstreamRes;
  try {
    upstreamRes = await fetch(uploadUrl, {
      method: "POST",
      body: cloudinaryForm,
      signal: AbortSignal.timeout(FETCH_TIMEOUT_MS),
    });
  } catch {
    throw new ApiError(502, "UPSTREAM_ERROR", "Image upload service request failed.");
  }

  if (!upstreamRes.ok) {
    throw new ApiError(502, "UPSTREAM_ERROR", "Image upload was rejected by Cloudinary.");
  }

  let data;
  try {
    data = await upstreamRes.json();
  } catch {
    throw new ApiError(502, "UPSTREAM_ERROR", "Invalid response from image upload service.");
  }

  const secureUrl = typeof data?.secure_url === "string" ? data.secure_url.trim() : "";
  const returnedPublicId = typeof data?.public_id === "string" ? data.public_id.trim() : "";
  const returnedFormat = typeof data?.format === "string" ? data.format.trim().toLowerCase() : "";
  const returnedBytes = data?.bytes;
  const returnedWidth = data?.width;
  const returnedHeight = data?.height;

  const allowedReturnedFormats = detected.allowedFormats.split(",");
  if (
    !secureUrl.startsWith("https://") ||
    secureUrl.length < 10 ||
    secureUrl.length > MAX_URL_LENGTH ||
    /\s/.test(secureUrl) ||
    returnedPublicId !== safePublicId ||
    !allowedReturnedFormats.includes(returnedFormat) ||
    !Number.isInteger(returnedBytes) ||
    returnedBytes < 1 ||
    returnedBytes > MAX_UPLOAD_BYTES ||
    !Number.isInteger(returnedWidth) ||
    returnedWidth < 1 ||
    returnedWidth > MAX_IMAGE_DIMENSION ||
    !Number.isInteger(returnedHeight) ||
    returnedHeight < 1 ||
    returnedHeight > MAX_IMAGE_DIMENSION
  ) {
    throw new ApiError(502, "UPSTREAM_ERROR", "Uploaded asset response failed integrity checks.");
  }

  return {
    secureUrl,
    publicId: returnedPublicId,
    format: returnedFormat,
    bytes: returnedBytes,
    width: returnedWidth,
    height: returnedHeight,
  };
}

async function handleDelete(request, env, user) {
  const contentType = request.headers.get("Content-Type") || "";
  if (!contentType.toLowerCase().startsWith("application/json")) {
    throw new ApiError(400, "INVALID_INPUT", "Content-Type must be application/json.");
  }

  const rawBody = await readBodyWithLimit(request, MAX_JSON_BODY_BYTES);
  let body;
  try {
    body = JSON.parse(new TextDecoder().decode(rawBody));
  } catch {
    throw new ApiError(400, "INVALID_INPUT", "Malformed JSON payload.");
  }
  if (!body || typeof body !== "object" || Array.isArray(body)) {
    throw new ApiError(400, "INVALID_INPUT", "JSON body must be an object.");
  }

  for (const key of Object.keys(body)) {
    if (!ALLOWED_DELETE_FIELDS.has(key)) {
      throw new ApiError(400, "INVALID_INPUT", `Unexpected JSON field '${key}'.`);
    }
  }

  const purpose = requirePurpose(body.purpose);
  const publicId = typeof body.publicId === "string" ? body.publicId.trim() : "";
  if (
    publicId.length < 1 ||
    publicId.length > MAX_PUBLIC_ID_LENGTH ||
    !STRICT_PUBLIC_ID_REGEX.test(publicId)
  ) {
    throw new ApiError(400, "INVALID_INPUT", "Invalid Cloudinary publicId.");
  }
  const reportId = requireOptionalReportId(body.reportId);
  const entityId = requireOptionalEntityId(body.entityId);

  await assertDeleteAuthorized(user, purpose, publicId, { reportId, entityId });

  const timestamp = String(Math.floor(Date.now() / 1000));
  const signedParams = {
    invalidate: "true",
    public_id: publicId,
    timestamp,
  };
  const signature = await signCloudinaryParams(
    signedParams,
    String(env.CLOUDINARY_API_SECRET),
    env.CLOUDINARY_SIGNATURE_ALGORITHM
  );

  const destroyForm = new URLSearchParams();
  destroyForm.set("public_id", publicId);
  destroyForm.set("invalidate", "true");
  destroyForm.set("timestamp", timestamp);
  destroyForm.set("api_key", String(env.CLOUDINARY_API_KEY));
  destroyForm.set("signature", signature);

  const cloudName = String(env.CLOUDINARY_CLOUD_NAME).trim();
  const destroyUrl = `${CLOUDINARY_API_ORIGIN}/v1_1/${encodeURIComponent(cloudName)}/image/destroy`;

  let upstreamRes;
  try {
    upstreamRes = await fetch(destroyUrl, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded" },
      body: destroyForm.toString(),
      signal: AbortSignal.timeout(FETCH_TIMEOUT_MS),
    });
  } catch {
    throw new ApiError(502, "UPSTREAM_ERROR", "Image delete service request failed.");
  }

  if (!upstreamRes.ok) {
    throw new ApiError(502, "UPSTREAM_ERROR", "Image delete request was rejected by Cloudinary.");
  }

  let data;
  try {
    data = await upstreamRes.json();
  } catch {
    throw new ApiError(502, "UPSTREAM_ERROR", "Invalid response from image delete service.");
  }

  if (data?.result === "not found") {
    throw new ApiError(404, "NOT_FOUND", "Asset was not found.");
  }
  if (data?.result !== "ok") {
    throw new ApiError(502, "UPSTREAM_ERROR", "Image delete was not confirmed by Cloudinary.");
  }

  return {
    deleted: true,
    publicId,
  };
}
