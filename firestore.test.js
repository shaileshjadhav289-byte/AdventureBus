const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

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

function samplePastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validBookingPayload(userId) {
  const ts = samplePastDate();
  return {
    userId,
    pnr: "BG8X4K2P",
    tripId: "PUN_MUM_0",
    operatorName: "Neeta Primo Express",
    busType: "Volvo 9600 AC Multi-Axle Sleeper (2+1)",
    fromCity: "Pune",
    toCity: "Mumbai",
    travelDate: "19 Dec",
    departureTime: "9:30 PM",
    arrivalTime: "1:00 AM",
    durationText: "3h 30m",
    boardingPoint: "Pune Main Bus Stand (9:30 PM)",
    droppingPoint: "Mumbai Outer Ring Entry (1:00 AM)",
    seats: ["L1", "L2"],
    passengerSummary: "Priya Sharma (28, F), Rohan Sharma (30, M)",
    contactPhone: "9876543210",
    contactEmail: "priya@busgo.app",
    baseFare: 1500,
    gstAmount: 75,
    convenienceFee: 40,
    addonAmount: 49,
    discountAmount: 100,
    totalAmount: 1564,
    couponCode: "BUSGO100",
    paymentMethod: "UPI",
    status: "CONFIRMED",
    refundAmount: 0,
    refundStatus: "NONE",
    freeCancellation: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookings").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("passengers").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Unauth",
      email: "x@y.com",
      gender: "UNSPECIFIED",
      preferredLanguage: "EN",
      createdAt: samplePastDate(),
      updatedAt: samplePastDate(),
    })
  );
});

test("User profile create, update, immutability, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = samplePastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Priya Sharma",
      email: "priya@example.com",
      gender: "UNSPECIFIED",
      preferredLanguage: "EN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "Priya S.",
      phone: "9876543210",
      gender: "FEMALE",
      preferredLanguage: "MR",
      updatedAt: samplePastDate(1000),
    })
  );

  // Reject immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: samplePastDate(500),
      updatedAt: samplePastDate(500),
    })
  );

  // Reject extra ghost field (shadow update)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: samplePastDate(500),
    })
  );

  // Reject cross-user read & write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      name: "Hijacked",
      updatedAt: samplePastDate(500),
    })
  );
});

test("Saved passengers CRUD and schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = samplePastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("passengers").doc("pax_1").set({
      userId: ALICE_UID,
      name: "Rahul Mehta",
      age: 24,
      gender: "MALE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("passengers").doc("pax_1").update({
      name: "Rahul M.",
      age: 25,
      gender: "MALE",
      updatedAt: samplePastDate(1000),
    })
  );

  // Invalid age rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("passengers").doc("pax_2").set({
      userId: ALICE_UID,
      name: "Too Old",
      age: 150,
      gender: "MALE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List works for owner, fails for other user
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("passengers").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("passengers").get()
  );
});

test("Recent searches create, update, and future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = samplePastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recent_searches").doc("pune_mumbai").set({
      userId: ALICE_UID,
      fromCity: "Pune",
      toCity: "Mumbai",
      travelDate: "19 Dec",
      passengerCount: 2,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recent_searches").doc("pune_mumbai").update({
      travelDate: "20 Dec",
      passengerCount: 3,
      updatedAt: samplePastDate(1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("recent_searches").doc("delhi_jaipur").set({
      userId: ALICE_UID,
      fromCity: "Delhi",
      toCity: "Jaipur",
      travelDate: "22 Dec",
      passengerCount: 1,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Bookings create, cancel state machine, terminal lock, and no delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const payload = validBookingPayload(ALICE_UID);
  const bookingRef = aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_1");

  await assertSucceeds(bookingRef.set(payload));

  // Cross-user cannot read Alice's booking
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_1").get()
  );

  // Reject @DocumentId 'id' inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookings").doc("bk_2").set({
      ...validBookingPayload(ALICE_UID),
      id: "bk_2",
    })
  );

  // Valid cancellation transition
  await assertSucceeds(
    bookingRef.update({
      status: "CANCELLED",
      refundAmount: 1425,
      refundStatus: "INITIATED",
      updatedAt: samplePastDate(1000),
    })
  );

  // Terminal state lock: cannot revert cancelled booking back to CONFIRMED
  await assertFails(
    bookingRef.update({
      status: "CONFIRMED",
      refundAmount: 0,
      refundStatus: "NONE",
      updatedAt: samplePastDate(500),
    })
  );

  // Cannot delete booking
  await assertFails(bookingRef.delete());
});

test("Support tickets create as OPEN, no update allowed, owner delete allowed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = samplePastDate();
  const ticketRef = aliceDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("tk_1");

  await assertSucceeds(
    ticketRef.set({
      userId: ALICE_UID,
      bookingPnr: "BG8X4K2P",
      category: "REFUND",
      description: "Need help checking refund timeline for my cancelled ticket.",
      status: "OPEN",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject forging RESOLVED status on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("tk_2").set({
      userId: ALICE_UID,
      category: "OTHER",
      description: "Trying to fake resolved status",
      status: "RESOLVED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Client cannot update status
  await assertFails(
    ticketRef.update({
      status: "RESOLVED",
      updatedAt: samplePastDate(500),
    })
  );

  await assertSucceeds(ticketRef.delete());
});
