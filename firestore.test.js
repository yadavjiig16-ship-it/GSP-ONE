const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Default deny blocks unknown collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("unknown_collection").doc("doc1").get());
  await assertFails(db.collection("unknown_collection").doc("doc1").set({ foo: "bar" }));
});

test("Store settings: unauthenticated read, create, and update succeed; invalid hex & delete fail", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertSucceeds(
    db.collection("store_settings").doc("config").set({
      brandName: "GSP Mart",
      accentColorHex: "#F59E0B",
      deliveryFee: 30,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("store_settings").doc("config").update({
      brandName: "GSP Mart Fresh",
      accentColorHex: "#10B981",
      deliveryFee: 25,
      updatedAt: new Date(),
    })
  );

  await assertFails(
    db.collection("store_settings").doc("config").update({
      accentColorHex: "not-a-color",
    })
  );

  await assertFails(db.collection("store_settings").doc("config").delete());
});

test("Admin product & category uploads, price updates, list, and delete succeed instantly", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertSucceeds(db.collection("categories").get());
  await assertSucceeds(db.collection("products").get());

  await assertSucceeds(
    db.collection("categories").doc("cat_rice_atta").set({
      name: "Rice & Atta",
      icon: "🌾",
      imageBase64: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("products").doc("prod_atta_10kg").set({
      name: "Aashirvaad Shudh Chakki Atta (10kg)",
      category: "Rice & Atta",
      price: 465,
      discount: 15,
      imageBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    db.collection("products").doc("prod_atta_10kg").update({
      price: 490,
      updatedAt: new Date(),
    })
  );

  await assertFails(
    db.collection("products").doc("prod_neg").set({
      name: "Bad Price",
      category: "Rice & Atta",
      price: -10,
      discount: 0,
    })
  );

  await assertSucceeds(db.collection("products").doc("prod_atta_10kg").delete());
  await assertSucceeds(db.collection("categories").doc("cat_rice_atta").delete());
});

test("Customer Mobile+Password sign-up, login, address & cart sync succeed; passwordHash overwrite, list & delete blocked", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date();
  const mobile = "9876543210";

  await assertSucceeds(
    db.collection("customer_accounts").doc(mobile).set({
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
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(db.collection("customer_accounts").doc(mobile).get());
  await assertFails(db.collection("customer_accounts").get());

  await assertSucceeds(
    db.collection("customer_accounts").doc(mobile).update({
      displayName: "Ravi Kumar",
      addressName: "Ravi Kumar",
      addressPhone: mobile,
      addressHouse: "Ward 4, Station Road",
      addressCity: "Patna",
      addressPincode: "800001",
      updatedAt: new Date(),
    })
  );

  await assertSucceeds(
    db.collection("customer_accounts").doc(mobile).update({
      cartProductIds: ["prod_atta_10kg"],
      cartQuantities: [2],
      updatedAt: new Date(),
    })
  );

  // Immutable passwordHash cannot be overwritten
  await assertFails(
    db.collection("customer_accounts").doc(mobile).update({
      passwordHash: "dGFtcGVyZWRfaGFzaF8xMjM0NTY3ODkwMTIzNDU2Nzg5MDEyMzQ1",
    })
  );

  await assertFails(db.collection("customer_accounts").doc(mobile).delete());
});

test("Orders, cart, and custom user profiles read/write cleanly without Firebase Auth", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date();

  await assertSucceeds(
    db.collection("orders").doc("452189").set({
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
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(db.collection("orders").orderBy("createdAt", "desc").get());
  await assertSucceeds(
    db.collection("orders").doc("452189").update({
      status: "Delivered",
      updatedAt: new Date(),
    })
  );
  await assertFails(
    db.collection("orders").doc("452189").update({
      status: "InvalidStatus",
    })
  );
  await assertSucceeds(db.collection("orders").doc("452189").delete());

  // Custom users and cart collections
  await assertSucceeds(
    db.collection("users").doc("9876543210").set({ name: "Ravi Kumar", mobile: "9876543210" })
  );
  await assertSucceeds(db.collection("users").doc("9876543210").get());
  await assertSucceeds(
    db.collection("cart").doc("9876543210").set({ items: ["prod_atta_10kg"] })
  );
  await assertSucceeds(db.collection("cart").doc("9876543210").get());
});
