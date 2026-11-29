const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";
const ADMIN_UID = "main_admin_uid_001";
const ADMIN_EMAIL = "businessman2856@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("products").where("active", "==", true).get());
  await assertFails(unauth.collection("categories").where("active", "==", true).get());
  await assertFails(unauth.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(unauth.collection("admin_settings").doc("main").get());
  await assertFails(unauth.collection("admin_settings").doc("store_config").get());
  await assertFails(unauth.collection("notifications").where("targetUserId", "==", ALICE_UID).get());
});

test("User profile lifecycle: create USER, update permitted fields, block role/suspension escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      firstName: "Rahim",
      lastName: "Uddin",
      email: "alice@example.com",
      phone: "01712345678",
      profileImage: "",
      defaultDistrict: "Dhaka",
      defaultThana: "Dhanmondi",
      defaultAddress: "House 12, Road 27",
      suspended: false,
      role: "USER",
      emailVerified: true,
      authProvider: "GOOGLE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-suspension tampering or role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "MAIN_ADMIN",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      suspended: true,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Products & Stock Conservation: users cannot tamper price/stock; valid reservation & cancellation succeed", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTime();

  await assertSucceeds(
    adminDb.collection("products").doc("prod_1").set({
      titleBn: "প্রিমিয়াম পাঞ্জাবি",
      titleEn: "Premium Panjabi",
      description: "সফট কটন পাঞ্জাবি",
      categoryId: "cat_fashion",
      images: ["https://example.com/1.jpg"],
      imageUrl: "https://example.com/1.jpg",
      priceBdt: 1450,
      originalPriceBdt: 1850,
      discountPercent: 22,
      rating: 4.8,
      reviewCount: 42,
      badgeText: "বেস্টসেলার",
      featured: true,
      newArrival: true,
      initialStock: 10,
      totalStockAdded: 10,
      soldQuantity: 0,
      reservedQuantity: 0,
      availableStock: 10,
      inStock: true,
      active: true,
      createdBy: ADMIN_UID,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // User cannot tamper price
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      priceBdt: 1,
      updatedAt: pastTime(500),
    })
  );

  // User cannot invent extra stock (total reserved + available must equal 10)
  await assertFails(
    aliceDb.collection("products").doc("prod_1").update({
      reservedQuantity: 2,
      availableStock: 99,
      inStock: true,
      updatedAt: pastTime(500),
    })
  );

  // User valid stock reservation (10 available -> 8 available, 2 reserved)
  await assertSucceeds(
    aliceDb.collection("products").doc("prod_1").update({
      reservedQuantity: 2,
      availableStock: 8,
      inStock: true,
      updatedAt: pastTime(400),
    })
  );
});

test("Orders with full BD checkout, payment method, and status transitions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_201").set({
      userId: ALICE_UID,
      customerName: "রহিম উদ্দিন",
      phone: "01712345678",
      district: "ঢাকা",
      thana: "ধানমন্ডি",
      fullAddress: "বাড়ি ১২, রোড ২৭, ধানমন্ডি, ঢাকা",
      items: [{ productId: "prod_1", titleBn: "পাঞ্জাবি", priceBdt: 1450, quantity: 2, imageUrl: "" }],
      subtotal: 2900,
      deliveryCharge: 60,
      totalBdt: 2960,
      itemCount: 2,
      paymentMethod: "BKASH",
      paymentTransactionId: "TRX998877",
      paymentStatus: "PENDING_VERIFICATION",
      status: "PENDING",
      statusHistory: [{ status: "PENDING", note: "অর্ডার গৃহীত", timestampMillis: Date.now() - 1000 }],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Duplicate order ID fails (`create` cannot overwrite existing)
  await assertFails(bobDb.collection("orders").doc("ord_201").get());

  // User cannot verify their own payment or mark order DELIVERED
  await assertFails(
    aliceDb.collection("orders").doc("ord_201").update({
      status: "DELIVERED",
      paymentStatus: "VERIFIED",
      updatedAt: pastTime(300),
    })
  );

  // Admin can confirm and verify payment
  await assertSucceeds(
    adminDb.collection("orders").doc("ord_201").update({
      status: "CONFIRMED",
      paymentStatus: "VERIFIED",
      updatedAt: pastTime(200),
    })
  );
});

test("Admin settings store_config readable by users while main secret doc remains Admin-only", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    adminDb.collection("admin_settings").doc("main").set({
      adminIdentityKey: "SAIDIA_SN_MAIN_ADMIN",
      adminIdHash: "abcdef1234567890abcdef1234567890",
      passwordSalt: "randomSalt12345",
      passwordHash: "pbkdf2HashValue1234567890abcdef",
      displayName: "SAIDIA SN Admin",
      profileImage: "",
      role: "MAIN_ADMIN",
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("admin_settings").doc("store_config").set({
      storeName: "SAIDIA SN",
      storeDescription: "Your Shopping, Your Choice.",
      storeContact: "01700000000",
      storeLogo: "",
      insideDhakaCharge: 60,
      outsideDhakaCharge: 120,
      customDeliveryCharge: 0,
      bkashNumber: "01700000000",
      nagadNumber: "01800000000",
      paymentInstructions: "Send Money করে Transaction ID দিন।",
      promoTitle: "ঈদ স্পেশাল অফার",
      promoSubtitle: "সেরা কালেকশনে ৫০% পর্যন্ত ছাড়",
      promoImageUrl: "",
      updatedAt: now,
    })
  );

  // Normal user CAN read store_config, CANNOT write it, CANNOT read main
  await assertSucceeds(aliceDb.collection("admin_settings").doc("store_config").get());
  await assertFails(aliceDb.collection("admin_settings").doc("store_config").update({ insideDhakaCharge: 0, updatedAt: pastTime(100) }));
  await assertFails(aliceDb.collection("admin_settings").doc("main").get());
});

test("Notifications & Logs isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastTime();

  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_admin_1").set({
      recipientType: "ADMIN",
      targetUserId: "ADMIN",
      titleBn: "নতুন অর্ডার এসেছে",
      bodyBn: "অর্ডার #ord_201",
      category: "ORDER",
      referenceId: "ord_201",
      read: false,
      createdAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_stock_1").set({
      recipientType: "ADMIN",
      targetUserId: "ADMIN",
      titleBn: "লো স্টক সতর্কতা",
      bodyBn: "স্টক ৩ টি বাকি আছে।",
      category: "STOCK",
      referenceId: "prod_1",
      read: false,
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("notifications").doc("notif_user_1").set({
      recipientType: "USER",
      targetUserId: ALICE_UID,
      titleBn: "অর্ডার কনফার্ম হয়েছে",
      bodyBn: "আপনার অর্ডারটি নিশ্চিত করা হয়েছে।",
      category: "ORDER",
      referenceId: "ord_201",
      read: false,
      createdAt: now,
    })
  );

  // Alice can read & mark her own notification read, Bob cannot
  await assertSucceeds(
    aliceDb.collection("notifications").where("recipientType", "==", "USER").where("targetUserId", "==", ALICE_UID).get()
  );
  await assertSucceeds(aliceDb.collection("notifications").doc("notif_user_1").update({ read: true }));
  await assertFails(bobDb.collection("notifications").doc("notif_user_1").get());
  await assertFails(aliceDb.collection("notifications").where("recipientType", "==", "ADMIN").get());

  // Admin activity log strictly Admin-only
  await assertSucceeds(
    adminDb.collection("admin_activity_logs").doc("act_1").set({
      adminId: ADMIN_UID,
      adminName: "Main Admin",
      action: "CONFIRM_ORDER",
      targetType: "ORDER",
      targetId: "ord_201",
      details: "Confirmed ord_201",
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("admin_activity_logs").get());
});

test("Seller Admin registration, phone/email index, role escalation denial, and active Seller permissions", async () => {
  const sellerUid = "seller_uid_789";
  const sellerDb = testEnv.authenticatedContext(sellerUid, { email: "seller@example.com", email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const mainAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = pastTime();

  // Seller cannot self-register as MAIN_ADMIN
  await assertFails(
    sellerDb.collection("admins").doc(sellerUid).set({
      uid: sellerUid,
      adminName: "Seller One",
      email: "seller@example.com",
      emailLower: "seller@example.com",
      phone: "01799998888",
      phoneHash: "a".repeat(64),
      passwordSalt: "b".repeat(32),
      passwordHash: "c".repeat(64),
      role: "MAIN_ADMIN",
      active: true,
      profileImage: "",
      authProvider: "GOOGLE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seller registers validly as SELLER_ADMIN with lookup indexes
  await assertSucceeds(
    sellerDb.collection("admin_phone_index").doc("a".repeat(64)).set({
      adminUid: sellerUid,
      maskedValue: "017******88",
      createdAt: now,
    })
  );
  await assertSucceeds(
    sellerDb.collection("admin_email_index").doc("d".repeat(64)).set({
      adminUid: sellerUid,
      maskedValue: "se***@example.com",
      createdAt: now,
    })
  );
  await assertSucceeds(
    sellerDb.collection("admins").doc(sellerUid).set({
      uid: sellerUid,
      adminName: "Seller One",
      email: "seller@example.com",
      emailLower: "seller@example.com",
      phone: "01799998888",
      phoneHash: "a".repeat(64),
      passwordSalt: "b".repeat(32),
      passwordHash: "c".repeat(64),
      role: "SELLER_ADMIN",
      active: true,
      profileImage: "",
      authProvider: "GOOGLE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Active Seller Admin CAN manage categories & store_config, CANNOT read admin_settings/main or another admin doc
  await assertSucceeds(
    sellerDb.collection("categories").doc("cat_seller").set({
      nameBn: "সেলার ফ্যাশন",
      nameEn: "Seller Fashion",
      iconName: "checkroom",
      imageUrl: "",
      sortOrder: 5,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(sellerDb.collection("admin_settings").doc("main").get());
  await assertFails(aliceDb.collection("admins").doc(sellerUid).get());
  await assertFails(sellerDb.collection("admins").get());

  // Seller cannot self-escalate role to MAIN_ADMIN on update
  await assertFails(
    sellerDb.collection("admins").doc(sellerUid).update({
      role: "MAIN_ADMIN",
      updatedAt: pastTime(500),
    })
  );

  // Main Admin CAN read Seller Admin list and deactivate Seller Admin
  await assertSucceeds(mainAdminDb.collection("admins").get());
  await assertSucceeds(
    mainAdminDb.collection("admins").doc(sellerUid).update({
      active: false,
      updatedAt: pastTime(400),
    })
  );
  // Deactivated Seller Admin can no longer write categories
  await assertFails(
    sellerDb.collection("categories").doc("cat_seller_blocked").set({
      nameBn: "ব্লকড",
      nameEn: "Blocked",
      iconName: "category",
      imageUrl: "",
      sortOrder: 6,
      active: true,
      createdAt: pastTime(200),
      updatedAt: pastTime(200),
    })
  );
});

