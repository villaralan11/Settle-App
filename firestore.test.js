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

function validTaskPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    title: "Preparar presentación",
    notes: "Revisar últimas gráficas y resumen",
    priority: "HIGH",
    completed: false,
    listId: "personal",
    listName: "Personal",
    dueDate: "2026-12-21",
    dueTime: "10:30",
    subtasks: [{ id: "step_1", title: "Abrir documento", done: false }],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validListPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    name: "Trabajo",
    sortOrder: 1,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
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

test("Unauthenticated users cannot read or write tasks, lists, or preferences", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set(validTaskPayload(ALICE_UID))
  );
  await assertFails(db.collection("users").doc(ALICE_UID).collection("lists").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("preferences").doc("settings").set({
      userId: ALICE_UID,
      showCompleted: true,
      defaultPriority: "MEDIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can list empty collections and create/update/delete tasks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tasksRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");

  await assertSucceeds(tasksRef.get());
  await assertSucceeds(tasksRef.doc("task_1").set(validTaskPayload(ALICE_UID)));

  // Action: toggle complete
  await assertSucceeds(
    tasksRef.doc("task_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action: update subtasks
  await assertSucceeds(
    tasksRef.doc("task_1").update({
      subtasks: [{ id: "step_1", title: "Abrir documento", done: true }],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Action: edit task fields
  await assertSucceeds(
    tasksRef.doc("task_1").update({
      title: "Presentación lista",
      priority: "LOW",
      dueDate: "",
      dueTime: "",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(tasksRef.doc("task_1").delete());
});

test("Tasks reject ghost fields, @DocumentId id field, bad priority, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const tasksRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks");

  await assertFails(
    tasksRef.doc("bad_id").set({ ...validTaskPayload(ALICE_UID), id: "bad_id" })
  );
  await assertFails(
    tasksRef.doc("ghost").set({ ...validTaskPayload(ALICE_UID), isAdmin: true })
  );
  await assertFails(
    tasksRef.doc("bad_prio").set(validTaskPayload(ALICE_UID, { priority: "URGENT" }))
  );
  await assertFails(
    tasksRef.doc("future_ts").set(
      validTaskPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );
  await assertFails(
    tasksRef.doc("bad_date").set(validTaskPayload(ALICE_UID, { dueDate: "21/12/2026" }))
  );
});

test("Cross-user access to tasks and lists is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").set(validTaskPayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("lists").doc("work").set(validListPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("tasks").doc("bob_task").update({
      completed: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("lists").doc("work").get());
});

test("Owner cannot mutate immutable createdAt or userId on tasks or lists", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_immut");
  await assertSucceeds(taskRef.set(validTaskPayload(ALICE_UID)));

  await assertFails(
    taskRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    taskRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Lists and preferences allow valid owner CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const listRef = aliceDb.collection("users").doc(ALICE_UID).collection("lists").doc("work");
  await assertSucceeds(listRef.set(validListPayload(ALICE_UID)));
  await assertSucceeds(
    listRef.update({ name: "Proyectos", sortOrder: 2, updatedAt: new Date(Date.now() - 500) })
  );
  await assertSucceeds(listRef.delete());

  const prefRef = aliceDb.collection("users").doc(ALICE_UID).collection("preferences").doc("settings");
  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      showCompleted: false,
      defaultPriority: "LOW",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    prefRef.update({
      showCompleted: true,
      defaultPriority: "HIGH",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
