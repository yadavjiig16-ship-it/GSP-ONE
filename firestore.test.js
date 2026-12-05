const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_store_owner";
const BOB_UID = "bob_other_user";
const ADMIN_UID = "admin_gauraj_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any GSP Mart collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastTime();

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/categories`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/customer_accounts`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/orders`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/products`).doc("p1").set({
      userId: ALICE_UID,
      name: "Unauthorized Item",
      category: "Rice & Atta",
      price: 100,
      discount: 0,
      imageBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Store settings: valid Kotlin create & update succeed; invalid hex, ghost fields, and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").set({
      userId: ALICE_UID,
      brandName: "GSP Mart",
      accentColorHex: "#F59E0B",
      deliveryFee: 30,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update mirroring Kotlin repository
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").update({
      brandName: "GSP Mart Fresh",
      accentColorHex: "#10B981",
      deliveryFee: 25,
      updatedAt: pastTime(1000),
    })
  );

  // Reject invalid accent color hex
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").update({
      accentColorHex: "not-a-color",
      updatedAt: pastTime(500),
    })
  );

  // Reject Shadow Update ghost field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").update({
      brandName: "GSP Mart",
      isVerified: true,
      updatedAt: pastTime(500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/store_settings`).doc("config").update({
      deliveryFee: 0,
      updatedAt: pastTime(500),
    })
  );
});

test("Categories and Products: valid Kotlin create/update/list/delete succeed; rejects extra id field & future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  // Empty subcollection list queries must succeed for owner
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/categories`).get());
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/products`).get());

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/categories`).doc("cat_rice_atta").set({
      userId: ALICE_UID,
      name: "Rice & Atta",
      icon: "🌾",
      imageBase64: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_atta_10kg").set({
      userId: ALICE_UID,
      name: "Aashirvaad Shudh Chakki Atta (10kg)",
      category: "Rice & Atta",
      price: 465,
      discount: 15,
      imageBase64: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Inline price update from Admin Studio
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_atta_10kg").update({
      price: 490,
      updatedAt: pastTime(1000),
    })
  );

  // Reject @DocumentId 'id' inside write payload
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_bad_id").set({
      id: "prod_bad_id",
      userId: ALICE_UID,
      name: "Invalid Product",
      category: "Rice & Atta",
      price: 100,
      discount: 5,
      imageBase64: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/products`).doc("prod_future").set({
      userId: ALICE_UID,
      name: "Future Product",
      category: "Rice & Atta",
      price: 100,
      discount: 5,
      imageBase64: "",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob cannot list or delete Alice's products
  await assertFails(bobDb.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/products`).doc("prod_atta_10kg").delete());
});

test("Customer Mobile+Password accounts: valid signup, address & cart sync succeed; immutable passwordHash & cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);
  const mobile = "9876543210";

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/customer_accounts`).doc(mobile).set({
      userId: ALICE_UID,
      mobile,
      displayName: "Ravi Kumar",
      passwordSalt: "c2FsdF8xMjM0NTY3ODkwMTIzNDU2",
      passwordHash: "aGFzaF8xMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM=",
      addressName: "Ravi Kumar",
      addressPhone: mobile,
      addressHouse: "",
      addressCity: "",
      addressPincode: "",
      cartProductIds: [],
      cartQuantities: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Address update action
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/customer_accounts`).doc(mobile).update({
      displayName: "Ravi Kumar",
      addressName: "Ravi Kumar",
      addressPhone: mobile,
      addressHouse: "Ward 4, Station Road",
      addressCity: "Patna",
      addressPincode: "800001",
      updatedAt: pastTime(2000),
    })
  );

  // Cart sync action
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/customer_accounts`).doc(mobile).update({
      cartProductIds: ["prod_atta_10kg"],
      cartQuantities: [2],
      updatedAt: pastTime(1000),
    })
  );

  // Reject mutating immutable passwordHash via update
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/customer_accounts`).doc(mobile).update({
      passwordHash: "dGFtcGVyZWRfaGFzaF8xMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1",
      updatedAt: pastTime(500),
    })
  );

  // Reject invalid mobile doc ID
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/customer_accounts`).doc("12345").set({
      userId: ALICE_UID,
      mobile: "12345",
      passwordSalt: "c2FsdF8xMjM0NTY3ODkwMTIzNDU2",
      passwordHash: "aGFzaF8xMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1Njc4OTAxMjM=",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot read PII in Alice's customer_accounts
  await assertFails(bobDb.collection(`users/${ALICE_UID}/customer_accounts`).doc(mobile).get());
});

test("Orders: lifecycle transitions, terminal state lock, verified admin override, and spoofed email denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "sk7006593681@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "sk7006593681@gmail.com",
    email_verified: false,
  }).firestore();

  const created = pastTime(10000);

  // Create order in Pending state
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).doc("4521").set({
      userId: ALICE_UID,
      customerMobile: "9876543210",
      customerName: "Ravi Kumar",
      customerPhone: "9876543210",
      customerHouse: "Ward 4, Station Road",
      customerCity: "Patna",
      customerPincode: "800001",
      itemsSummary: "Aashirvaad Atta (x1)",
      subtotal: 395,
      deliveryFee: 30,
      total: 425,
      status: "Pending",
      orderDate: "2026-12-05",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Kotlin repository query alignment
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).orderBy("createdAt", "desc").get()
  );

  // Valid progression Pending -> Packed -> Delivered
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).doc("4521").update({
      status: "Packed",
      updatedAt: pastTime(3000),
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/orders`).doc("4521").update({
      status: "Delivered",
      updatedAt: pastTime(2000),
    })
  );

  // Terminal state lock: regular owner cannot mutate Delivered order back to Pending
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/orders`).doc("4521").update({
      status: "Pending",
      updatedAt: pastTime(1000),
    })
  );

  // Spoofed unverified admin email MUST fail
  await assertFails(
    spoofedAdminDb.collection(`users/${ALICE_UID}/orders`).doc("4521").update({
      status: "Pending",
      updatedAt: pastTime(900),
    })
  );

  // Verified admin override succeeds
  await assertSucceeds(
    verifiedAdminDb.collection(`users/${ALICE_UID}/orders`).doc("4521").update({
      status: "Cancelled",
      updatedAt: pastTime(800),
    })
  );

  // Bob cannot read or list Alice's orders
  await assertFails(bobDb.collection(`users/${ALICE_UID}/orders`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/orders`).doc("4521").get());
});
