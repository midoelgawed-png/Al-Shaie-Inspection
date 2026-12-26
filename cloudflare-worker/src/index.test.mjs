import assert from "node:assert/strict";
import { generateKeyPairSync, sign } from "node:crypto";
import test from "node:test";
import worker from "./index.js";

const PROJECT_ID = "al-shaie-inspection";
const COMPANY_A = "company_a";
const COMPANY_B = "company_b";
const KEY_ID = "test-kid-1";

const UUID_1 = "0123456789abcdef0123456789abcdef";
const UUID_2 = "fedcba9876543210fedcba9876543210";

// Minimal valid PNG header (12+ bytes) matching detectImageTypeFromMagicBytes.
const VALID_PNG_BYTES = new Uint8Array([
  0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a,
  0x00, 0x00, 0x00, 0x0d, 0x49, 0x48, 0x44, 0x52,
]);

const ENV = {
  FIREBASE_PROJECT_ID: PROJECT_ID,
  CLOUDINARY_CLOUD_NAME: "test-cloud",
  CLOUDINARY_API_KEY: "test-api-key",
  CLOUDINARY_API_SECRET: "test-api-secret",
  ALLOWED_ORIGINS: "",
};

const { privateKey, publicKey } = generateKeyPairSync("rsa", {
  modulusLength: 2048,
});
const PUBLIC_JWK = {
  ...publicKey.export({ format: "jwk" }),
  kid: KEY_ID,
  alg: "RS256",
  use: "sig",
};

function base64Url(input) {
  return Buffer.from(input)
    .toString("base64")
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/g, "");
}

function createSignedJwt(uid, { projectId = PROJECT_ID, kid = KEY_ID, expired = false } = {}) {
  const nowSec = Math.floor(Date.now() / 1000);
  const header = base64Url(JSON.stringify({ alg: "RS256", typ: "JWT", kid }));
  const payload = base64Url(
    JSON.stringify({
      aud: projectId,
      iss: `https://securetoken.google.com/${projectId}`,
      sub: uid,
      iat: nowSec - 60,
      auth_time: nowSec - 60,
      exp: expired ? nowSec - 120 : nowSec + 3600,
    })
  );
  const signingInput = `${header}.${payload}`;
  const sig = sign("RSA-SHA256", Buffer.from(signingInput), privateKey);
  return `${signingInput}.${base64Url(sig)}`;
}

function fsString(value) {
  return { stringValue: value };
}

function fsBool(value) {
  return { booleanValue: value };
}

function fsStringArray(values) {
  return {
    arrayValue: {
      values: values.map((v) => ({ stringValue: v })),
    },
  };
}

function fsDoc(collection, id, fields, nameOverride) {
  return {
    name: nameOverride ?? `projects/${PROJECT_ID}/databases/(default)/documents/${collection}/${id}`,
    fields,
  };
}

function createMockDb() {
  const docs = new Map();

  const put = (collection, id, fields, nameOverride) => {
    docs.set(`${collection}/${id}`, fsDoc(collection, id, fields, nameOverride));
  };

  // Users
  put("users", "admin_a", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("system_admin") });
  put("users", "gm_a", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("general_manager") });
  put("users", "wm_a", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("workshop_manager") });
  put("users", "sup_a", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("maintenance_supervisor") });
  put("users", "tech_owner", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("technician") });
  put("users", "tech_assigned", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("technician") });
  put("users", "tech_other", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("technician") });
  put("users", "acc_a", { active: fsBool(true), companyId: fsString(COMPANY_A), role: fsString("accountant") });
  put("users", "inactive_a", { active: fsBool(false), companyId: fsString(COMPANY_A), role: fsString("system_admin") });

  // Reports
  put("inspectionReports", "rep1", {
    companyId: fsString(COMPANY_A),
    status: fsString("draft"),
    createdBy: fsString("tech_owner"),
    assignedTechnicianUids: fsStringArray(["tech_assigned"]),
    photos: {
      arrayValue: {
        values: [
          {
            mapValue: {
              fields: {
                publicId: fsString(`al-shaie/${COMPANY_A}/reports/rep1_${UUID_1}`),
              },
            },
          },
        ],
      },
    },
  });
  put("inspectionReports", "rep", {
    companyId: fsString(COMPANY_A),
    status: fsString("draft"),
    createdBy: fsString("tech_owner"),
    assignedTechnicianUids: fsStringArray([]),
  });
  put("inspectionReports", "rep_approved", {
    companyId: fsString(COMPANY_A),
    status: fsString("approved"),
    createdBy: fsString("tech_owner"),
    assignedTechnicianUids: fsStringArray([]),
  });
  put("inspectionReports", "rep_closed", {
    companyId: fsString(COMPANY_A),
    status: fsString("closed"),
    createdBy: fsString("tech_owner"),
    assignedTechnicianUids: fsStringArray([]),
  });
  put("inspectionReports", "rep_co_b", {
    companyId: fsString(COMPANY_B),
    status: fsString("draft"),
    createdBy: fsString("tech_owner"),
    assignedTechnicianUids: fsStringArray([]),
  });
  put(
    "inspectionReports",
    "rep_bad_name",
    {
      companyId: fsString(COMPANY_A),
      status: fsString("draft"),
      createdBy: fsString("tech_owner"),
    },
    `projects/${PROJECT_ID}/databases/(default)/documents/inspectionReports/other_rep`
  );

  // Maintenance cards
  put("maintenanceCards", "rep1", {
    companyId: fsString(COMPANY_A),
    reportId: fsString("rep1"),
    status: fsString("draft"),
    createdBy: fsString("tech_owner"),
    assignedTechnicianUids: fsStringArray(["tech_assigned"]),
    driverSignaturePublicId: fsString(`al-shaie/${COMPANY_A}/signatures/drivers/rep1_${UUID_1}`),
  });

  // Master-data personnel records
  put("technicians", "tech1", {
    companyId: fsString(COMPANY_A),
    active: fsBool(true),
    signaturePublicId: fsString(`al-shaie/${COMPANY_A}/signatures/technicians/tech1_${UUID_2}`),
  });
  put("technicians", "tech_legacy", {
    companyId: fsString(COMPANY_A),
    active: fsBool(true),
    signaturePublicId: fsString(`al-shaie/${COMPANY_A}/signatures/technicians/legacy_sig_1`),
  });
  put("technicians", "tech_co_b", {
    companyId: fsString(COMPANY_B),
    active: fsBool(true),
    signaturePublicId: fsString(`al-shaie/${COMPANY_B}/signatures/technicians/tech_co_b_${UUID_1}`),
  });
  put("reportPreparers", "prep1", {
    companyId: fsString(COMPANY_A),
    active: fsBool(true),
    signaturePublicId: fsString(`al-shaie/${COMPANY_A}/signatures/preparers/prep1_${UUID_1}`),
  });
  put("reportPreparers", "prep_co_b", {
    companyId: fsString(COMPANY_B),
    active: fsBool(true),
    signaturePublicId: fsString(`al-shaie/${COMPANY_B}/signatures/preparers/prep_co_b_${UUID_1}`),
  });
  put("workshopManagers", "mgr1", {
    companyId: fsString(COMPANY_A),
    active: fsBool(true),
    signaturePublicId: fsString(`al-shaie/${COMPANY_A}/signatures/managers/mgr1_${UUID_1}`),
  });

  return docs;
}

function withMockFetch(docs, fn) {
  const originalFetch = globalThis.fetch;
  const cloudinaryCalls = [];

  globalThis.fetch = async (input, init = {}) => {
    const url = typeof input === "string" ? input : input.url;

    if (url.startsWith("https://www.googleapis.com/service_accounts/v1/jwk/")) {
      return new Response(JSON.stringify({ keys: [PUBLIC_JWK] }), {
        status: 200,
        headers: { "Content-Type": "application/json", "Cache-Control": "max-age=3600" },
      });
    }

    const fsPrefix = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents/`;
    if (url.startsWith(fsPrefix)) {
      const key = decodeURIComponent(url.slice(fsPrefix.length));
      const doc = docs.get(key);
      if (!doc) {
        return new Response(JSON.stringify({ error: { status: "NOT_FOUND" } }), { status: 404 });
      }
      return new Response(JSON.stringify(doc), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }

    if (url === "https://api.cloudinary.com/v1_1/test-cloud/image/upload") {
      const form = init.body;
      const publicId = String(form.get("public_id"));
      cloudinaryCalls.push({ action: "upload", publicId });
      return new Response(
        JSON.stringify({
          secure_url: `https://res.cloudinary.com/test-cloud/image/upload/${publicId}.png`,
          public_id: publicId,
          format: "png",
          bytes: VALID_PNG_BYTES.byteLength,
          width: 100,
          height: 50,
        }),
        { status: 200, headers: { "Content-Type": "application/json" } }
      );
    }

    if (url === "https://api.cloudinary.com/v1_1/test-cloud/image/destroy") {
      const params = new URLSearchParams(String(init.body));
      const publicId = params.get("public_id");
      cloudinaryCalls.push({ action: "delete", publicId });
      return new Response(JSON.stringify({ result: "ok" }), {
        status: 200,
        headers: { "Content-Type": "application/json" },
      });
    }

    throw new Error(`Unexpected live fetch attempted in test: ${url}`);
  };

  return Promise.resolve()
    .then(() => fn(cloudinaryCalls))
    .finally(() => {
      globalThis.fetch = originalFetch;
    });
}

async function callUpload(uid, fields, { tokenOverride } = {}) {
  const form = new FormData();
  form.append("file", new Blob([VALID_PNG_BYTES], { type: "image/png" }), "test.png");
  for (const [key, val] of Object.entries(fields)) {
    if (val !== undefined && val !== null) form.append(key, String(val));
  }
  const headers = {};
  const token = tokenOverride === undefined ? createSignedJwt(uid) : tokenOverride;
  if (token) headers.Authorization = `Bearer ${token}`;

  const req = new Request("https://worker.example/v1/media/upload", {
    method: "POST",
    headers,
    body: form,
  });
  const res = await worker.fetch(req, ENV);
  const body = await res.json();
  return { status: res.status, body };
}

async function callDelete(uid, payload, { tokenOverride } = {}) {
  const headers = { "Content-Type": "application/json" };
  const token = tokenOverride === undefined ? createSignedJwt(uid) : tokenOverride;
  if (token) headers.Authorization = `Bearer ${token}`;

  const req = new Request("https://worker.example/v1/media/delete", {
    method: "POST",
    headers,
    body: JSON.stringify(payload),
  });
  const res = await worker.fetch(req, ENV);
  const body = await res.json();
  return { status: res.status, body };
}

test("Authentication and global role guards", async () => {
  const docs = createMockDb();
  await withMockFetch(docs, async (calls) => {
    const missingToken = await callUpload("admin_a", { purpose: "company_logo" }, { tokenOverride: "" });
    assert.equal(missingToken.status, 401);

    const forgedToken = createSignedJwt("admin_a").slice(0, -4) + "AAAA";
    const badSig = await callUpload("admin_a", { purpose: "company_logo" }, { tokenOverride: forgedToken });
    assert.equal(badSig.status, 401);

    const inactive = await callUpload("inactive_a", { purpose: "company_logo" });
    assert.equal(inactive.status, 403);

    const accountantUpload = await callUpload("acc_a", { purpose: "report_photo", reportId: "rep1" });
    assert.equal(accountantUpload.status, 403);

    const accountantDelete = await callDelete("acc_a", {
      purpose: "report_photo",
      reportId: "rep1",
      publicId: `al-shaie/${COMPANY_A}/reports/rep1_${UUID_1}`,
    });
    assert.equal(accountantDelete.status, 403);
    assert.equal(calls.length, 0);
  });
});

test("company_logo upload and delete scope rules", async () => {
  const docs = createMockDb();
  await withMockFetch(docs, async (calls) => {
    const ok = await callUpload("admin_a", { purpose: "company_logo" });
    assert.equal(ok.status, 200);
    assert.match(ok.body.publicId, new RegExp(`^al-shaie/${COMPANY_A}/branding/[0-9a-f]{32}$`));

    const okWithOwnCompany = await callUpload("gm_a", { purpose: "company_logo", entityId: COMPANY_A });
    assert.equal(okWithOwnCompany.status, 200);

    const wrongCompany = await callUpload("admin_a", { purpose: "company_logo", entityId: COMPANY_B });
    assert.equal(wrongCompany.status, 403);

    const withReportId = await callUpload("admin_a", { purpose: "company_logo", reportId: "rep1" });
    assert.equal(withReportId.status, 400);

    const wmDenied = await callUpload("wm_a", { purpose: "company_logo" });
    assert.equal(wmDenied.status, 403);

    assert.equal(calls.length, 2);
  });
});

test("Upload enforces mandatory and unambiguous reportId/entityId references", async () => {
  const docs = createMockDb();
  await withMockFetch(docs, async (calls) => {
    assert.equal((await callUpload("wm_a", { purpose: "report_photo" })).status, 400);
    assert.equal((await callUpload("wm_a", { purpose: "report_photo", entityId: "rep1" })).status, 400);
    assert.equal((await callUpload("wm_a", { purpose: "signature_technician" })).status, 400);
    assert.equal(
      (await callUpload("wm_a", { purpose: "signature_technician", reportId: "rep1", entityId: "tech1" })).status,
      400
    );
    assert.equal(
      (await callUpload("wm_a", { purpose: "signature_technician", reportId: "rep1", entityId: "rep1" })).status,
      400
    );
    assert.equal((await callUpload("wm_a", { purpose: "signature_preparer" })).status, 400);
    assert.equal(
      (await callUpload("wm_a", { purpose: "signature_preparer", reportId: "rep1", entityId: "prep1" })).status,
      400
    );
    assert.equal((await callUpload("wm_a", { purpose: "signature_manager" })).status, 400);
    assert.equal((await callUpload("wm_a", { purpose: "signature_driver" })).status, 400);
    assert.equal(calls.length, 0);
  });
});

test("Upload enforces Firestore existence, companyId, technician ownership, and status", async () => {
  const docs = createMockDb();
  await withMockFetch(docs, async (calls) => {
    // Allowed: owner and assigned technician on draft report
    const ownerOk = await callUpload("tech_owner", { purpose: "report_photo", reportId: "rep1" });
    assert.equal(ownerOk.status, 200);
    assert.match(ownerOk.body.publicId, new RegExp(`^al-shaie/${COMPANY_A}/reports/rep1_[0-9a-f]{32}$`));

    const assignedOk = await callUpload("tech_assigned", { purpose: "signature_technician", reportId: "rep1" });
    assert.equal(assignedOk.status, 200);
    assert.match(
      assignedOk.body.publicId,
      new RegExp(`^al-shaie/${COMPANY_A}/signatures/technicians/rep1_[0-9a-f]{32}$`)
    );

    // Denied: non-owner technician
    assert.equal((await callUpload("tech_other", { purpose: "report_photo", reportId: "rep1" })).status, 403);
    assert.equal((await callUpload("tech_other", { purpose: "signature_technician", reportId: "rep1" })).status, 403);

    // Denied: wrong company, missing report, mismatched document name
    assert.equal((await callUpload("admin_a", { purpose: "report_photo", reportId: "rep_co_b" })).status, 403);
    assert.equal((await callUpload("admin_a", { purpose: "report_photo", reportId: "nonexistent" })).status, 403);
    assert.equal((await callUpload("admin_a", { purpose: "report_photo", reportId: "rep_bad_name" })).status, 403);

    // Status restrictions
    assert.equal((await callUpload("tech_owner", { purpose: "report_photo", reportId: "rep_approved" })).status, 403);
    assert.equal((await callUpload("sup_a", { purpose: "report_photo", reportId: "rep_approved" })).status, 403);
    assert.equal((await callUpload("wm_a", { purpose: "report_photo", reportId: "rep_closed" })).status, 403);
    assert.equal((await callUpload("wm_a", { purpose: "signature_manager", reportId: "rep_approved" })).status, 200);

    // Report signature role restrictions
    assert.equal((await callUpload("tech_owner", { purpose: "signature_preparer", reportId: "rep1" })).status, 403);
    assert.equal((await callUpload("sup_a", { purpose: "signature_preparer", reportId: "rep1" })).status, 200);
    assert.equal((await callUpload("sup_a", { purpose: "signature_manager", reportId: "rep1" })).status, 403);

    // Master-data signature upload: MANAGEMENT_ROLES + same company + existing doc
    assert.equal((await callUpload("tech_owner", { purpose: "signature_technician", entityId: "tech1" })).status, 403);
    assert.equal((await callUpload("sup_a", { purpose: "signature_preparer", entityId: "prep1" })).status, 403);
    assert.equal((await callUpload("wm_a", { purpose: "signature_preparer", entityId: "prep_co_b" })).status, 403);
    assert.equal((await callUpload("wm_a", { purpose: "signature_preparer", entityId: "missing_prep" })).status, 403);

    const masterTechOk = await callUpload("wm_a", { purpose: "signature_technician", entityId: "tech1" });
    assert.equal(masterTechOk.status, 200);
    assert.match(
      masterTechOk.body.publicId,
      new RegExp(`^al-shaie/${COMPANY_A}/signatures/technicians/tech1_[0-9a-f]{32}$`)
    );

    const masterMgrOk = await callUpload("gm_a", { purpose: "signature_manager", entityId: "mgr1" });
    assert.equal(masterMgrOk.status, 200);
    assert.match(
      masterMgrOk.body.publicId,
      new RegExp(`^al-shaie/${COMPANY_A}/signatures/managers/mgr1_[0-9a-f]{32}$`)
    );

    // Driver signature upload for technician requires existing owned card
    assert.equal((await callUpload("tech_owner", { purpose: "signature_driver", reportId: "rep1" })).status, 200);
    assert.equal((await callUpload("tech_owner", { purpose: "signature_driver", reportId: "rep" })).status, 403);

    assert.equal(calls.length, 7);
  });
});

test("Delete blocks missing reportId, cross-company, non-owner, and prefix-only bypasses", async () => {
  const docs = createMockDb();
  await withMockFetch(docs, async (calls) => {
    // Missing reportId denied EVEN for system_admin / general_manager
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_${UUID_1}`,
        })
      ).status,
      400
    );
    assert.equal(
      (
        await callDelete("gm_a", {
          purpose: "signature_driver",
          publicId: `al-shaie/${COMPANY_A}/signatures/drivers/rep1_${UUID_1}`,
        })
      ).status,
      400
    );

    // Cross-company asset or report
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_B}/reports/rep1_${UUID_1}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep_co_b",
          publicId: `al-shaie/${COMPANY_A}/reports/rep_co_b_${UUID_1}`,
        })
      ).status,
      403
    );

    // Non-owner technician and locked report status
    assert.equal(
      (
        await callDelete("tech_other", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_${UUID_1}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("tech_owner", {
          purpose: "report_photo",
          reportId: "rep_approved",
          publicId: `al-shaie/${COMPANY_A}/reports/rep_approved_${UUID_1}`,
        })
      ).status,
      403
    );

    // Prefix-only spoofing / nested paths / colliding scopeIds / unlinked legacy / wrong report
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_arbitrary_suffix`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_sub/${UUID_2}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep",
          publicId: `al-shaie/${COMPANY_A}/reports/rep_1_${UUID_2}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep2_${UUID_2}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/${UUID_2}`,
        })
      ).status,
      403
    );
    // Reject entityId for report_photo deletion
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          entityId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_${UUID_1}`,
        })
      ).status,
      400
    );

    // Allowed: linked asset on owned editable report
    assert.equal(
      (
        await callDelete("tech_owner", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_${UUID_1}`,
        })
      ).status,
      200
    );
    // Allowed: valid Worker-issued scoped orphan cleanup belonging to the same report
    assert.equal(
      (
        await callDelete("tech_owner", {
          purpose: "report_photo",
          reportId: "rep1",
          publicId: `al-shaie/${COMPANY_A}/reports/rep1_${UUID_2}`,
        })
      ).status,
      200
    );
    // Allowed: Admin deleting asset on approved report WITH valid reportId
    assert.equal(
      (
        await callDelete("admin_a", {
          purpose: "report_photo",
          reportId: "rep_approved",
          publicId: `al-shaie/${COMPANY_A}/reports/rep_approved_${UUID_2}`,
        })
      ).status,
      200
    );

    assert.equal(calls.length, 3);
  });
});

test("Master-data signature deletion remains compatible with CloudMasterSignatureCoordinator", async () => {
  const docs = createMockDb();
  await withMockFetch(docs, async (calls) => {
    // Scoped old signature (already replaced by UUID_2 in Firestore) -> allowed for MANAGEMENT_ROLES
    const replacedScoped = await callDelete("wm_a", {
      purpose: "signature_technician",
      entityId: "tech1",
      publicId: `al-shaie/${COMPANY_A}/signatures/technicians/tech1_${UUID_1}`,
    });
    assert.equal(replacedScoped.status, 200);

    // Linked legacy unprefixed signature (deleted BEFORE Firestore clear) -> allowed
    const linkedLegacy = await callDelete("wm_a", {
      purpose: "signature_technician",
      entityId: "tech_legacy",
      publicId: `al-shaie/${COMPANY_A}/signatures/technicians/legacy_sig_1`,
    });
    assert.equal(linkedLegacy.status, 200);

    // Unlinked legacy unprefixed signature -> denied
    const unlinkedLegacy = await callDelete("wm_a", {
      purpose: "signature_technician",
      entityId: "tech_legacy",
      publicId: `al-shaie/${COMPANY_A}/signatures/technicians/legacy_other`,
    });
    assert.equal(unlinkedLegacy.status, 403);

    // Report signature snapshot cannot be deleted using an unrelated master entityId
    const crossScope = await callDelete("wm_a", {
      purpose: "signature_technician",
      entityId: "tech1",
      publicId: `al-shaie/${COMPANY_A}/signatures/technicians/rep1_${UUID_1}`,
    });
    assert.equal(crossScope.status, 403);

    // Role & company isolation
    assert.equal(
      (
        await callDelete("tech_owner", {
          purpose: "signature_technician",
          entityId: "tech1",
          publicId: `al-shaie/${COMPANY_A}/signatures/technicians/tech1_${UUID_2}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("sup_a", {
          purpose: "signature_preparer",
          entityId: "prep1",
          publicId: `al-shaie/${COMPANY_A}/signatures/preparers/prep1_${UUID_1}`,
        })
      ).status,
      403
    );
    assert.equal(
      (
        await callDelete("wm_a", {
          purpose: "signature_technician",
          entityId: "tech_co_b",
          publicId: `al-shaie/${COMPANY_A}/signatures/technicians/tech_co_b_${UUID_1}`,
        })
      ).status,
      403
    );

    // Forged non-UUID prefix on master record -> denied
    assert.equal(
      (
        await callDelete("wm_a", {
          purpose: "signature_technician",
          entityId: "tech1",
          publicId: `al-shaie/${COMPANY_A}/signatures/technicians/tech1_notauuid`,
        })
      ).status,
      403
    );

    assert.equal(calls.length, 2);
  });
});
