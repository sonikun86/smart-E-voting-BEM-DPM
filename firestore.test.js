const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_soni";
const ADMIN_EMAIL = "soni.2024@mhs.unisda.ac.id";
const VOTER_1_UID = "voter_andi_1";
const VOTER_2_UID = "voter_budi_2";
const CYCLE_ID = "2026-bem-dpm";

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function voterContext(uid, email = "mahasiswa@gmail.com") {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function nowMinus(ms = 2000) {
  return new Date(Date.now() - ms);
}

async function seedConfigAndDptAndCandidates(opts = {}) {
  const {
    enableBem = true,
    enableDpmUniv = false,
    enableDpmFak = false,
    activeDpmFaculties = ["Teknik"],
    votingOpen = true,
  } = opts;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(5000);

    await db.collection("electionConfig").doc("current").set({
      campusName: "Universitas Nusantara",
      campusAliasKeywords: "UNUS, Universitas Nusantara",
      nimFormatHint: "9-12 digit angka",
      supportedFaculties: ["Teknik", "Ekonomi dan Bisnis", "Ilmu Komputer"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Pemilu Raya Mahasiswa 2026",
      votingOpen,
      showLiveResultsToVoters: true,
      enableBem,
      bemScheduleText: "20-22 November 2026",
      enableDpmUniv,
      dpmUnivScheduleText: "10-12 Desember 2026",
      enableDpmFak,
      activeDpmFaculties,
      dpmFakScheduleText: "15-17 Desember 2026",
      updatedAt: ts,
    });

    await db.collection("dpt").doc("210401001").set({
      nim: "210401001",
      fullName: "Andi Pratama",
      normalizedName: "andi pratama",
      faculty: "Teknik",
      studyProgram: "Teknik Informatika",
      eligible: true,
      updatedAt: ts,
    });

    await db.collection("dpt").doc("210401002").set({
      nim: "210401002",
      fullName: "Siti Rahmawati",
      normalizedName: "siti rahmawati",
      faculty: "Ekonomi dan Bisnis",
      studyProgram: "Manajemen",
      eligible: false,
      updatedAt: ts,
    });

    await db.collection("candidates").doc("cand_bem_1").set({
      category: "BEM_UNIV",
      faculty: "",
      ballotNumber: 1,
      leaderName: "Raka Mahendra",
      deputyName: "Dina Kartika",
      tagline: "Kampus Transparan & Inovatif",
      vision: "Mewujudkan BEM yang responsif, transparan, dan berdaya saing.",
      missions: ["Digitalisasi layanan advokasi", "Transparansi anggaran ormawa"],
      featuredPrograms: [{ title: "Portal Aspirasi", description: "Kanal pengaduan 24 jam" }],
      active: true,
      voteCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });

    await db.collection("candidates").doc("cand_dpm_fak_teknik").set({
      category: "DPM_FAK",
      faculty: "Teknik",
      ballotNumber: 1,
      leaderName: "Bagus Setiawan",
      deputyName: "",
      tagline: "Legislasi Teknik Kuat",
      vision: "Mengawal aspirasi mahasiswa Teknik secara akuntabel.",
      missions: ["Audit berkala lembaga fakultas"],
      featuredPrograms: [{ title: "Forum Teknik", description: "Sidang terbuka bulanan" }],
      active: true,
      voteCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  await seedConfigAndDptAndCandidates();
  const db = testEnv.unauthenticatedContext().firestore();

  await assertFails(db.collection("electionConfig").doc("current").get());
  await assertFails(db.collection("dpt").doc("210401001").get());
  await assertFails(db.collection("candidates").where("active", "==", true).get());
  await assertFails(
    db.collection("voters").doc(VOTER_1_UID).set({
      userId: VOTER_1_UID,
      email: "x@gmail.com",
      verificationStatus: "unverified",
      votedCategories: [],
      updatedAt: nowMinus(),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofDb.collection("electionConfig").doc("current").set({
      campusName: "Fake",
      supportedFaculties: ["Teknik"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Fake",
      votingOpen: true,
      showLiveResultsToVoters: true,
      enableBem: true,
      enableDpmUniv: false,
      enableDpmFak: false,
      activeDpmFaculties: [],
      updatedAt: nowMinus(),
    })
  );
});

test("Admin Panitia can configure active election categories, import DPT, and create candidates", async () => {
  const db = adminContext().firestore();
  const ts = nowMinus();

  await assertSucceeds(
    db.collection("electionConfig").doc("current").set({
      campusName: "Universitas Nusantara",
      campusAliasKeywords: "UNUS",
      nimFormatHint: "9 digit",
      supportedFaculties: ["Teknik", "Ekonomi dan Bisnis"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Pemira 2026",
      votingOpen: true,
      showLiveResultsToVoters: true,
      enableBem: true,
      bemScheduleText: "20 Nov 2026",
      enableDpmUniv: false,
      dpmUnivScheduleText: "Belum dibuka",
      enableDpmFak: false,
      activeDpmFaculties: [],
      dpmFakScheduleText: "Belum dibuka",
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("dpt").doc("210401009").set({
      nim: "210401009",
      fullName: "Nadia Kusuma",
      normalizedName: "nadia kusuma",
      faculty: "Teknik",
      studyProgram: "Teknik Elektro",
      eligible: true,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    db.collection("candidates").doc("cand_new_1").set({
      category: "BEM_UNIV",
      faculty: "",
      ballotNumber: 2,
      leaderName: "Fajar Nugroho",
      deputyName: "Laras Putri",
      tagline: "Bersama Bergerak",
      vision: "Kampus inklusif dan kolaboratif bagi seluruh mahasiswa.",
      missions: ["Beasiswa riset mahasiswa"],
      featuredPrograms: [{ title: "Inkubator Karya", description: "Pendanaan UKM" }],
      active: true,
      voteCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Voter cannot list DPT or escalate verificationStatus without atomic nimClaim", async () => {
  await seedConfigAndDptAndCandidates();
  const v1Db = voterContext(VOTER_1_UID).firestore();

  // Voter cannot list entire DPT directory (PII protection)
  await assertFails(v1Db.collection("dpt").get());
  // Voter can lookup specific NIM by ID
  await assertSucceeds(v1Db.collection("dpt").doc("210401001").get());

  // Voter cannot mark themselves verified without creating nimClaim atomically
  await assertFails(
    v1Db.collection("voters").doc(VOTER_1_UID).set({
      userId: VOTER_1_UID,
      email: "andi@gmail.com",
      nim: "210401001",
      fullName: "Andi Pratama",
      faculty: "Teknik",
      studyProgram: "Teknik Informatika",
      verificationStatus: "verified",
      votedCategories: [],
      updatedAt: nowMinus(),
    })
  );

  // Voter cannot claim ineligible NIM (210401002 has eligible: false)
  const batchIneligible = v1Db.batch();
  batchIneligible.set(v1Db.collection("voters").doc(VOTER_1_UID), {
    userId: VOTER_1_UID,
    email: "andi@gmail.com",
    nim: "210401002",
    fullName: "Siti Rahmawati",
    faculty: "Ekonomi dan Bisnis",
    studyProgram: "Manajemen",
    verificationStatus: "verified",
    votedCategories: [],
    updatedAt: nowMinus(),
  });
  batchIneligible.set(v1Db.collection("nimClaims").doc("210401002"), {
    nim: "210401002",
    userId: VOTER_1_UID,
    faculty: "Ekonomi dan Bisnis",
    claimedAt: nowMinus(),
  });
  await assertFails(batchIneligible.commit());
});

test("Atomic 1-NIM-1-Account claim succeeds once and blocks second Google account", async () => {
  await seedConfigAndDptAndCandidates();
  const v1Db = voterContext(VOTER_1_UID).firestore();
  const v2Db = voterContext(VOTER_2_UID, "budi@gmail.com").firestore();
  const ts = nowMinus();

  // Voter 1 claims NIM 210401001 atomically
  const batch1 = v1Db.batch();
  batch1.set(v1Db.collection("voters").doc(VOTER_1_UID), {
    userId: VOTER_1_UID,
    email: "andi@gmail.com",
    nim: "210401001",
    fullName: "Andi Pratama",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    detectedCampusName: "Universitas Nusantara",
    ocrConfidence: 96,
    ocrNotes: "KTM valid dan cocok DPT",
    votedCategories: [],
    updatedAt: ts,
  });
  batch1.set(v1Db.collection("nimClaims").doc("210401001"), {
    nim: "210401001",
    userId: VOTER_1_UID,
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertSucceeds(batch1.commit());

  // Voter 2 attempts to use same NIM 210401001 -> MUST FAIL
  const batch2 = v2Db.batch();
  batch2.set(v2Db.collection("voters").doc(VOTER_2_UID), {
    userId: VOTER_2_UID,
    email: "budi@gmail.com",
    nim: "210401001",
    fullName: "Andi Pratama",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    votedCategories: [],
    updatedAt: ts,
  });
  batch2.set(v2Db.collection("nimClaims").doc("210401001"), {
    nim: "210401001",
    userId: VOTER_2_UID,
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertFails(batch2.commit());
});

test("Verified voter can vote once in enabled BEM_UNIV, cannot vote twice, and cannot vote in disabled DPM_FAK", async () => {
  await seedConfigAndDptAndCandidates({
    enableBem: true,
    enableDpmUniv: false,
    enableDpmFak: false,
  });
  const v1Db = voterContext(VOTER_1_UID).firestore();
  const ts = nowMinus();

  // Verify Voter 1
  const verifyBatch = v1Db.batch();
  verifyBatch.set(v1Db.collection("voters").doc(VOTER_1_UID), {
    userId: VOTER_1_UID,
    email: "andi@gmail.com",
    nim: "210401001",
    fullName: "Andi Pratama",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    votedCategories: [],
    updatedAt: ts,
  });
  verifyBatch.set(v1Db.collection("nimClaims").doc("210401001"), {
    nim: "210401001",
    userId: VOTER_1_UID,
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertSucceeds(verifyBatch.commit());

  // Attempt to vote in disabled DPM_FAK -> MUST FAIL
  const receiptIdDpmFak = `${VOTER_1_UID}_${CYCLE_ID}_DPM_FAK`;
  const failDpmBatch = v1Db.batch();
  failDpmBatch.set(v1Db.collection("ballotReceipts").doc(receiptIdDpmFak), {
    userId: VOTER_1_UID,
    nim: "210401001",
    electionCycleId: CYCLE_ID,
    category: "DPM_FAK",
    faculty: "Teknik",
    receiptHash: "a1b2c3d4e5f60708192a",
    votedAt: ts,
  });
  failDpmBatch.update(v1Db.collection("candidates").doc("cand_dpm_fak_teknik"), {
    voteCount: 1,
    updatedAt: ts,
  });
  failDpmBatch.update(v1Db.collection("voters").doc(VOTER_1_UID), {
    votedCategories: [`${CYCLE_ID}_DPM_FAK`],
    updatedAt: ts,
  });
  await assertFails(failDpmBatch.commit());

  // Vote in enabled BEM_UNIV -> MUST SUCCEED
  const receiptIdBem = `${VOTER_1_UID}_${CYCLE_ID}_BEM_UNIV`;
  const voteBemBatch = v1Db.batch();
  voteBemBatch.set(v1Db.collection("ballotReceipts").doc(receiptIdBem), {
    userId: VOTER_1_UID,
    nim: "210401001",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    receiptHash: "ff112233445566778899",
    votedAt: ts,
  });
  voteBemBatch.update(v1Db.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: ts,
  });
  voteBemBatch.update(v1Db.collection("voters").doc(VOTER_1_UID), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: ts,
  });
  await assertSucceeds(voteBemBatch.commit());

  // Attempt second vote in BEM_UNIV -> MUST FAIL
  const doubleVoteBatch = v1Db.batch();
  doubleVoteBatch.set(v1Db.collection("ballotReceipts").doc(receiptIdBem), {
    userId: VOTER_1_UID,
    nim: "210401001",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    receiptHash: "aa112233445566778899",
    votedAt: nowMinus(500),
  });
  doubleVoteBatch.update(v1Db.collection("candidates").doc("cand_bem_1"), {
    voteCount: 2,
    updatedAt: nowMinus(500),
  });
  await assertFails(doubleVoteBatch.commit());

  // Attempt direct candidate voteCount tampering without receipt -> MUST FAIL
  await assertFails(
    v1Db.collection("candidates").doc("cand_bem_1").update({
      voteCount: 99,
      updatedAt: nowMinus(500),
    })
  );
});

test("Client queries align with security rules", async () => {
  await seedConfigAndDptAndCandidates();
  const v1Db = voterContext(VOTER_1_UID).firestore();

  await assertSucceeds(v1Db.collection("candidates").where("active", "==", true).get());
  await assertSucceeds(v1Db.collection("ballotReceipts").where("userId", "==", VOTER_1_UID).get());
  // Unfiltered queries on top-level protected collections must fail
  await assertFails(v1Db.collection("ballotReceipts").get());
  await assertFails(v1Db.collection("voters").get());
  await assertFails(v1Db.collection("adminEmails").get());
});

test("Campus email verification works without physical KTM and rejects mismatched emails", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(5000);
    await db.collection("dpt").doc("210401088").set({
      nim: "210401088",
      fullName: "Dewi Anggraini",
      normalizedName: "dewi anggraini",
      faculty: "Teknik",
      studyProgram: "Teknik Informatika",
      campusEmail: "dewi.210401088@mhs.unus.ac.id",
      eligible: true,
      updatedAt: ts,
    });
  });

  // Wrong email tries to claim NIM 210401088 via campus_email -> MUST FAIL
  const wrongDb = voterContext("wrong_uid", "penyusup@gmail.com").firestore();
  const ts = nowMinus();
  const failBatch = wrongDb.batch();
  failBatch.set(wrongDb.collection("voters").doc("wrong_uid"), {
    userId: "wrong_uid",
    email: "penyusup@gmail.com",
    nim: "210401088",
    fullName: "Dewi Anggraini",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    verificationMethod: "campus_email",
    votedCategories: [],
    updatedAt: ts,
  });
  failBatch.set(wrongDb.collection("nimClaims").doc("210401088"), {
    nim: "210401088",
    userId: "wrong_uid",
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertFails(failBatch.commit());

  // Matching verified campus email claims NIM 210401088 without KTM -> MUST SUCCEED
  const dewiDb = voterContext("dewi_uid", "Dewi.210401088@mhs.unus.ac.id").firestore();
  const okBatch = dewiDb.batch();
  okBatch.set(dewiDb.collection("voters").doc("dewi_uid"), {
    userId: "dewi_uid",
    email: "Dewi.210401088@mhs.unus.ac.id",
    nim: "210401088",
    fullName: "Dewi Anggraini",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    verificationMethod: "campus_email",
    detectedCampusName: "Akun Email Kampus Resmi",
    ocrConfidence: 100,
    ocrNotes: "Terverifikasi otomatis via Email Kampus & DPT.",
    votedCategories: [],
    updatedAt: ts,
  });
  okBatch.set(dewiDb.collection("nimClaims").doc("210401088"), {
    nim: "210401088",
    userId: "dewi_uid",
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertSucceeds(okBatch.commit());
});

test("Admin whitelist (/adminEmails) grants Panitia access only to whitelisted verified accounts", async () => {
  const mainAdminDb = adminContext().firestore();
  const panitiaEmail = "ketua.kpu@unus.ac.id";
  const studentDb = voterContext(VOTER_1_UID, "mhs1@mhs.unus.ac.id").firestore();
  const panitiaDb = voterContext("panitia_uid", panitiaEmail).firestore();
  const ts = nowMinus();

  // Student cannot add themselves to adminEmails
  await assertFails(
    studentDb.collection("adminEmails").doc("mhs1@mhs.unus.ac.id").set({
      email: "mhs1@mhs.unus.ac.id",
      displayName: "Hacker",
      roleLabel: "Admin",
      active: true,
      addedByUid: VOTER_1_UID,
      createdAt: ts,
    })
  );

  // Bootstrapped admin adds Ketua KPU email
  await assertSucceeds(
    mainAdminDb.collection("adminEmails").doc(panitiaEmail).set({
      email: panitiaEmail,
      displayName: "Ketua KPU",
      roleLabel: "Ketua Panitia",
      active: true,
      addedByUid: ADMIN_UID,
      createdAt: ts,
    })
  );

  // Whitelisted Panitia can manage DPT, while student cannot
  await assertSucceeds(
    panitiaDb.collection("dpt").doc("210401099").set({
      nim: "210401099",
      fullName: "Rizky Hakim",
      normalizedName: "rizky hakim",
      faculty: "Teknik",
      studyProgram: "Teknik Mesin",
      campusEmail: "rizky@mhs.unus.ac.id",
      eligible: true,
      updatedAt: ts,
    })
  );
  await assertFails(
    studentDb.collection("dpt").doc("210401077").set({
      nim: "210401077",
      fullName: "Fake",
      normalizedName: "fake",
      faculty: "Teknik",
      studyProgram: "TI",
      eligible: true,
      updatedAt: ts,
    })
  );
});

test("Strict UNISDA campus format blocks non-campus @gmail.com and malformed emails while allowing nama.2024@mhs.unisda.ac.id", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(5000);
    await db.collection("electionConfig").doc("current").set({
      campusName: "UNISDA Lamongan",
      campusAliasKeywords: "UNISDA",
      nimFormatHint: "9-12 digit",
      allowedCampusEmailDomains: ["mhs.unisda.ac.id"],
      requireCampusEmailDomain: true,
      supportedFaculties: ["Teknik"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Pemira UNISDA 2026",
      votingOpen: true,
      showLiveResultsToVoters: true,
      enableBem: true,
      enableDpmUniv: false,
      enableDpmFak: false,
      activeDpmFaculties: [],
      updatedAt: ts,
    });
    await db.collection("dpt").doc("240401001").set({
      nim: "240401001",
      fullName: "Rama Pratama",
      normalizedName: "rama pratama",
      faculty: "Teknik",
      studyProgram: "Teknik Informatika",
      campusEmail: "rama.2024@mhs.unisda.ac.id",
      eligible: true,
      updatedAt: ts,
    });
  });

  const ts = nowMinus();

  // Personal @gmail.com student must fail claim when requireCampusEmailDomain == true
  const gmailDb = voterContext("gmail_uid", "rama.2024@gmail.com").firestore();
  const gmailBatch = gmailDb.batch();
  gmailBatch.set(gmailDb.collection("voters").doc("gmail_uid"), {
    userId: "gmail_uid",
    email: "rama.2024@gmail.com",
    nim: "240401001",
    fullName: "Rama Pratama",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    verificationMethod: "ktm_ocr",
    votedCategories: [],
    updatedAt: ts,
  });
  gmailBatch.set(gmailDb.collection("nimClaims").doc("240401001"), {
    nim: "240401001",
    userId: "gmail_uid",
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertFails(gmailBatch.commit());

  // Valid UNISDA format rama.2024@mhs.unisda.ac.id succeeds
  const unisdaDb = voterContext("unisda_uid", "rama.2024@mhs.unisda.ac.id").firestore();
  const unisdaBatch = unisdaDb.batch();
  unisdaBatch.set(unisdaDb.collection("voters").doc("unisda_uid"), {
    userId: "unisda_uid",
    email: "rama.2024@mhs.unisda.ac.id",
    nim: "240401001",
    fullName: "Rama Pratama",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    verificationStatus: "verified",
    verificationMethod: "campus_email",
    votedCategories: [],
    updatedAt: ts,
  });
  unisdaBatch.set(unisdaDb.collection("nimClaims").doc("240401001"), {
    nim: "240401001",
    userId: "unisda_uid",
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertSucceeds(unisdaBatch.commit());
});

test("1-Device-1-Student lock binds device once, blocks second student on same device, blocks device switching, and allows admin reset", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(5000);
    await db.collection("electionConfig").doc("current").set({
      campusName: "Universitas Islam Darul 'Ulum (UNISDA)",
      campusAliasKeywords: "UNISDA",
      nimFormatHint: "9-12 digit",
      allowedCampusEmailDomains: ["mhs.unisda.ac.id"],
      requireCampusEmailDomain: true,
      enforceSingleDevicePerVoter: true,
      supportedFaculties: ["Teknik"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Pemira UNISDA 2026",
      votingOpen: true,
      showLiveResultsToVoters: true,
      enableBem: true,
      enableDpmUniv: false,
      enableDpmFak: false,
      activeDpmFaculties: [],
      updatedAt: ts,
    });
    await db.collection("dpt").doc("240401001").set({
      nim: "240401001",
      fullName: "Ahmad Fauzi",
      normalizedName: "ahmad fauzi",
      faculty: "Teknik",
      studyProgram: "Teknik Informatika",
      campusEmail: "ahmad.2024@mhs.unisda.ac.id",
      eligible: true,
      updatedAt: ts,
    });
    await db.collection("dpt").doc("240401002").set({
      nim: "240401002",
      fullName: "Budi Santoso",
      normalizedName: "budi santoso",
      faculty: "Teknik",
      studyProgram: "Teknik Sipil",
      campusEmail: "budi.2024@mhs.unisda.ac.id",
      eligible: true,
      updatedAt: ts,
    });
    await db.collection("candidates").doc("cand_bem_1").set({
      category: "BEM_UNIV",
      faculty: "",
      ballotNumber: 1,
      leaderName: "Raka Mahendra",
      deputyName: "Dina Kartika",
      tagline: "Kampus Transparan",
      vision: "Mewujudkan BEM yang responsif dan akuntabel.",
      missions: ["Transparansi anggaran"],
      featuredPrograms: [{ title: "Portal Aspirasi", description: "Kanal 24 jam" }],
      active: true,
      voteCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const ts = nowMinus();
  const device1 = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa";
  const device2 = "bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb";

  const student1Db = voterContext("uid_ahmad", "ahmad.2024@mhs.unisda.ac.id").firestore();
  const student2Db = voterContext("uid_budi", "budi.2024@mhs.unisda.ac.id").firestore();
  const panitiaDb = adminContext().firestore();

  // 1. Student 1 binds device1 atomically on login
  const bindBatch1 = student1Db.batch();
  bindBatch1.set(student1Db.collection("voters").doc("uid_ahmad"), {
    userId: "uid_ahmad",
    email: "ahmad.2024@mhs.unisda.ac.id",
    nim: "",
    fullName: "",
    faculty: "",
    studyProgram: "",
    deviceHash: device1,
    verificationStatus: "unverified",
    verificationMethod: "none",
    detectedCampusName: "",
    ocrConfidence: 0,
    ocrNotes: "",
    votedCategories: [],
    updatedAt: ts,
  });
  bindBatch1.set(student1Db.collection("deviceClaims").doc(device1), {
    deviceHash: device1,
    userId: "uid_ahmad",
    emailMasked: "ahm***@mhs.unisda.ac.id",
    nim: "",
    deviceModel: "Pixel 8",
    claimedAt: ts,
    updatedAt: ts,
  });
  await assertSucceeds(bindBatch1.commit());

  // 2. Student 2 tries to bind same device1 -> MUST FAIL
  const bindBatch2 = student2Db.batch();
  bindBatch2.set(student2Db.collection("voters").doc("uid_budi"), {
    userId: "uid_budi",
    email: "budi.2024@mhs.unisda.ac.id",
    deviceHash: device1,
    verificationStatus: "unverified",
    votedCategories: [],
    updatedAt: ts,
  });
  bindBatch2.set(student2Db.collection("deviceClaims").doc(device1), {
    deviceHash: device1,
    userId: "uid_budi",
    emailMasked: "bud***@mhs.unisda.ac.id",
    nim: "",
    deviceModel: "Pixel 8",
    claimedAt: ts,
    updatedAt: ts,
  });
  await assertFails(bindBatch2.commit());

  // 3. Student 1 cannot switch voter profile to device2
  await assertFails(
    student1Db.collection("voters").doc("uid_ahmad").update({
      deviceHash: device2,
      updatedAt: nowMinus(500),
    })
  );

  // 4. Student 1 verifies NIM 240401001 atomically with device1 -> MUST SUCCEED
  const verifyBatch = student1Db.batch();
  verifyBatch.update(student1Db.collection("voters").doc("uid_ahmad"), {
    nim: "240401001",
    fullName: "Ahmad Fauzi",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    deviceHash: device1,
    verificationStatus: "verified",
    verificationMethod: "campus_email",
    detectedCampusName: "Akun Kampus",
    ocrConfidence: 100,
    ocrNotes: "Verified",
    updatedAt: ts,
  });
  verifyBatch.update(student1Db.collection("deviceClaims").doc(device1), {
    nim: "240401001",
    deviceModel: "Pixel 8",
    updatedAt: ts,
  });
  verifyBatch.set(student1Db.collection("nimClaims").doc("240401001"), {
    nim: "240401001",
    userId: "uid_ahmad",
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertSucceeds(verifyBatch.commit());

  // 5. Voting from spoofed device2 fails; voting from bound device1 succeeds
  const receiptId = `uid_ahmad_${CYCLE_ID}_BEM_UNIV`;
  const wrongDevVote = student1Db.batch();
  wrongDevVote.set(student1Db.collection("ballotReceipts").doc(receiptId), {
    userId: "uid_ahmad",
    nim: "240401001",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    deviceHash: device2,
    receiptHash: "112233445566778899aa",
    votedAt: ts,
  });
  wrongDevVote.update(student1Db.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: ts,
  });
  wrongDevVote.update(student1Db.collection("voters").doc("uid_ahmad"), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: ts,
  });
  await assertFails(wrongDevVote.commit());

  const okVote = student1Db.batch();
  okVote.set(student1Db.collection("ballotReceipts").doc(receiptId), {
    userId: "uid_ahmad",
    nim: "240401001",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    deviceHash: device1,
    receiptHash: "112233445566778899aa",
    votedAt: ts,
  });
  okVote.update(student1Db.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: ts,
  });
  okVote.update(student1Db.collection("voters").doc("uid_ahmad"), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: ts,
  });
  await assertSucceeds(okVote.commit());

  // 6. Admin Panitia can unlock device1 and clear voter deviceHash
  const unlockBatch = panitiaDb.batch();
  unlockBatch.delete(panitiaDb.collection("deviceClaims").doc(device1));
  unlockBatch.update(panitiaDb.collection("voters").doc("uid_ahmad"), {
    deviceHash: "",
    updatedAt: nowMinus(100),
  });
  await assertSucceeds(unlockBatch.commit());

  // 7. Existing voter with empty deviceHash can bind device2 atomically (Branch 5)
  await assertSucceeds(
    student2Db.collection("voters").doc("uid_budi").set({
      userId: "uid_budi",
      email: "budi.2024@mhs.unisda.ac.id",
      nim: "",
      fullName: "",
      faculty: "",
      studyProgram: "",
      deviceHash: "",
      verificationStatus: "unverified",
      verificationMethod: "none",
      detectedCampusName: "",
      ocrConfidence: 0,
      ocrNotes: "",
      votedCategories: [],
      updatedAt: nowMinus(50),
    })
  );
  // Cannot spoof deviceHash via pending_review update
  await assertFails(
    student2Db.collection("voters").doc("uid_budi").update({
      deviceHash: device2,
      verificationStatus: "pending_review",
      updatedAt: nowMinus(40),
    })
  );
  // Atomic Branch 5 update + deviceClaims create succeeds
  const bindExistingBatch = student2Db.batch();
  bindExistingBatch.update(student2Db.collection("voters").doc("uid_budi"), {
    deviceHash: device2,
    updatedAt: nowMinus(30),
  });
  bindExistingBatch.set(student2Db.collection("deviceClaims").doc(device2), {
    deviceHash: device2,
    userId: "uid_budi",
    emailMasked: "bud***@mhs.unisda.ac.id",
    nim: "",
    deviceModel: "Pixel 9",
    claimedAt: nowMinus(30),
    updatedAt: nowMinus(30),
  });
  await assertSucceeds(bindExistingBatch.commit());
});

test("Panitia is also restricted to 1 device while still allowed to verify 1 NIM and vote once", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const ts = nowMinus(5000);
    await db.collection("electionConfig").doc("current").set({
      campusName: "Universitas Islam Darul 'Ulum (UNISDA)",
      campusAliasKeywords: "UNISDA",
      nimFormatHint: "9-12 digit",
      allowedCampusEmailDomains: ["mhs.unisda.ac.id"],
      requireCampusEmailDomain: true,
      enforceSingleDevicePerVoter: true,
      supportedFaculties: ["Teknik"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Pemira UNISDA 2026",
      votingOpen: true,
      showLiveResultsToVoters: true,
      enableBem: true,
      enableDpmUniv: false,
      enableDpmFak: false,
      activeDpmFaculties: [],
      updatedAt: ts,
    });
    await db.collection("dpt").doc("240401999").set({
      nim: "240401999",
      fullName: "Soni Kuncoro",
      normalizedName: "soni kuncoro",
      faculty: "Teknik",
      studyProgram: "Teknik Informatika",
      campusEmail: ADMIN_EMAIL,
      eligible: true,
      updatedAt: ts,
    });
    await db.collection("candidates").doc("cand_bem_1").set({
      category: "BEM_UNIV",
      faculty: "",
      ballotNumber: 1,
      leaderName: "Raka Mahendra",
      deputyName: "Dina Kartika",
      tagline: "Kampus Transparan",
      vision: "Mewujudkan BEM yang responsif dan akuntabel.",
      missions: ["Transparansi anggaran"],
      featuredPrograms: [{ title: "Portal Aspirasi", description: "Kanal 24 jam" }],
      active: true,
      voteCount: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const ts = nowMinus();
  const deviceAdmin = "cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc";
  const deviceOther = "dddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddddd";

  const panitiaDb = adminContext().firestore();
  const studentDb = voterContext("uid_mhs_other", "other.2024@mhs.unisda.ac.id").firestore();

  // 1. Panitia cannot claim NIM without binding a device first when enforceSingleDevicePerVoter is true
  const noDevVerifyBatch = panitiaDb.batch();
  noDevVerifyBatch.set(panitiaDb.collection("voters").doc(ADMIN_UID), {
    userId: ADMIN_UID,
    email: ADMIN_EMAIL,
    nim: "240401999",
    fullName: "Soni Kuncoro",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    deviceHash: "",
    verificationStatus: "verified",
    verificationMethod: "campus_email",
    votedCategories: [],
    updatedAt: ts,
  });
  noDevVerifyBatch.set(panitiaDb.collection("nimClaims").doc("240401999"), {
    nim: "240401999",
    userId: ADMIN_UID,
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertFails(noDevVerifyBatch.commit());

  // 2. Panitia binds deviceAdmin atomically and verifies 1 NIM -> MUST SUCCEED
  const adminBindAndVerify = panitiaDb.batch();
  adminBindAndVerify.set(panitiaDb.collection("voters").doc(ADMIN_UID), {
    userId: ADMIN_UID,
    email: ADMIN_EMAIL,
    nim: "240401999",
    fullName: "Soni Kuncoro",
    faculty: "Teknik",
    studyProgram: "Teknik Informatika",
    deviceHash: deviceAdmin,
    verificationStatus: "verified",
    verificationMethod: "campus_email",
    detectedCampusName: "Akun Kampus",
    ocrConfidence: 100,
    ocrNotes: "Verified",
    votedCategories: [],
    updatedAt: ts,
  });
  adminBindAndVerify.set(panitiaDb.collection("deviceClaims").doc(deviceAdmin), {
    deviceHash: deviceAdmin,
    userId: ADMIN_UID,
    emailMasked: "son***@mhs.unisda.ac.id",
    nim: "240401999",
    deviceModel: "Panitia Phone",
    claimedAt: ts,
    updatedAt: ts,
  });
  adminBindAndVerify.set(panitiaDb.collection("nimClaims").doc("240401999"), {
    nim: "240401999",
    userId: ADMIN_UID,
    faculty: "Teknik",
    claimedAt: ts,
  });
  await assertSucceeds(adminBindAndVerify.commit());

  // 3. Another student cannot bind Panitia's phone (deviceAdmin)
  const stealPhoneBatch = studentDb.batch();
  stealPhoneBatch.set(studentDb.collection("voters").doc("uid_mhs_other"), {
    userId: "uid_mhs_other",
    email: "other.2024@mhs.unisda.ac.id",
    deviceHash: deviceAdmin,
    verificationStatus: "unverified",
    votedCategories: [],
    updatedAt: ts,
  });
  stealPhoneBatch.set(studentDb.collection("deviceClaims").doc(deviceAdmin), {
    deviceHash: deviceAdmin,
    userId: "uid_mhs_other",
    emailMasked: "oth***@mhs.unisda.ac.id",
    nim: "",
    deviceModel: "Panitia Phone",
    claimedAt: ts,
    updatedAt: ts,
  });
  await assertFails(stealPhoneBatch.commit());

  // 4. Panitia cannot vote from another phone (deviceOther)
  const receiptId = `${ADMIN_UID}_${CYCLE_ID}_BEM_UNIV`;
  const wrongPhoneVote = panitiaDb.batch();
  wrongPhoneVote.set(panitiaDb.collection("ballotReceipts").doc(receiptId), {
    userId: ADMIN_UID,
    nim: "240401999",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    deviceHash: deviceOther,
    receiptHash: "aabbccddeeff00112233",
    votedAt: ts,
  });
  wrongPhoneVote.update(panitiaDb.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: ts,
  });
  wrongPhoneVote.update(panitiaDb.collection("voters").doc(ADMIN_UID), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: ts,
  });
  await assertFails(wrongPhoneVote.commit());

  // 5. Panitia votes once from bound deviceAdmin -> MUST SUCCEED
  const okAdminVote = panitiaDb.batch();
  okAdminVote.set(panitiaDb.collection("ballotReceipts").doc(receiptId), {
    userId: ADMIN_UID,
    nim: "240401999",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    deviceHash: deviceAdmin,
    receiptHash: "aabbccddeeff00112233",
    votedAt: ts,
  });
  okAdminVote.update(panitiaDb.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: ts,
  });
  okAdminVote.update(panitiaDb.collection("voters").doc(ADMIN_UID), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: ts,
  });
  await assertSucceeds(okAdminVote.commit());

  // 6. Panitia cannot vote a second time -> MUST FAIL
  const secondAdminVote = panitiaDb.batch();
  secondAdminVote.set(panitiaDb.collection("ballotReceipts").doc(receiptId), {
    userId: ADMIN_UID,
    nim: "240401999",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    deviceHash: deviceAdmin,
    receiptHash: "ffeeddccbbaa99887766",
    votedAt: nowMinus(10),
  });
  secondAdminVote.update(panitiaDb.collection("candidates").doc("cand_bem_1"), {
    voteCount: 2,
    updatedAt: nowMinus(10),
  });
  secondAdminVote.update(panitiaDb.collection("voters").doc(ADMIN_UID), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`, `${CYCLE_ID}_BEM_UNIV`],
    updatedAt: nowMinus(10),
  });
  await assertFails(secondAdminVote.commit());
});

test("Only primary admin soni.2024 can unlock devices, reset deviceHash, or disable single-device lock", async () => {
  const mainAdminDb = adminContext().firestore();
  const delegatedEmail = "panitia.lain@mhs.unisda.ac.id";
  const delegatedUid = "uid_delegated_panitia";
  const delegatedDb = voterContext(delegatedUid, delegatedEmail).firestore();
  const studentUid = "uid_mhs_target";
  const studentDevice = "eeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeeee";
  const delegatedDevice = "ffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffffff";
  const ts = nowMinus(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("electionConfig").doc("current").set({
      campusName: "UNISDA Lamongan",
      campusAliasKeywords: "UNISDA",
      nimFormatHint: "9-12 digit",
      allowedCampusEmailDomains: ["mhs.unisda.ac.id"],
      requireCampusEmailDomain: true,
      enforceSingleDevicePerVoter: true,
      supportedFaculties: ["Teknik"],
      electionCycleId: CYCLE_ID,
      electionTitle: "Pemira UNISDA 2026",
      votingOpen: true,
      showLiveResultsToVoters: true,
      enableBem: true,
      enableDpmUniv: false,
      enableDpmFak: false,
      activeDpmFaculties: [],
      updatedAt: ts,
    });
    await db.collection("adminEmails").doc(delegatedEmail).set({
      email: delegatedEmail,
      displayName: "Panitia Lain",
      roleLabel: "Anggota KPU",
      active: true,
      addedByUid: ADMIN_UID,
      createdAt: ts,
    });
    await db.collection("voters").doc(studentUid).set({
      userId: studentUid,
      email: "peserta.2024@mhs.unisda.ac.id",
      nim: "240401111",
      fullName: "Peserta Rusak HP",
      faculty: "Teknik",
      studyProgram: "TI",
      deviceHash: studentDevice,
      verificationStatus: "verified",
      verificationMethod: "campus_email",
      votedCategories: [],
      updatedAt: ts,
    });
    await db.collection("deviceClaims").doc(studentDevice).set({
      deviceHash: studentDevice,
      userId: studentUid,
      emailMasked: "pes***@mhs.unisda.ac.id",
      nim: "240401111",
      deviceModel: "Xiaomi 13",
      claimedAt: ts,
      updatedAt: ts,
    });
    await db.collection("nimClaims").doc("240401111").set({
      nim: "240401111",
      userId: studentUid,
      faculty: "Teknik",
      claimedAt: ts,
    });
    await db.collection("voters").doc(delegatedUid).set({
      userId: delegatedUid,
      email: delegatedEmail,
      nim: "240401222",
      fullName: "Panitia Lain",
      faculty: "Teknik",
      studyProgram: "TI",
      deviceHash: delegatedDevice,
      verificationStatus: "verified",
      verificationMethod: "campus_email",
      votedCategories: [],
      updatedAt: ts,
    });
    await db.collection("deviceClaims").doc(delegatedDevice).set({
      deviceHash: delegatedDevice,
      userId: delegatedUid,
      emailMasked: "pan***@mhs.unisda.ac.id",
      nim: "240401222",
      deviceModel: "Samsung A54",
      claimedAt: ts,
      updatedAt: ts,
    });
  });

  // Delegated Panitia can still do normal Panitia duties (e.g. toggle votingOpen without touching enforceSingleDevicePerVoter)
  await assertSucceeds(
    delegatedDb.collection("electionConfig").doc("current").update({
      votingOpen: false,
      enforceSingleDevicePerVoter: true,
      updatedAt: nowMinus(100),
    })
  );

  // Delegated Panitia CANNOT disable enforceSingleDevicePerVoter
  await assertFails(
    delegatedDb.collection("electionConfig").doc("current").update({
      enforceSingleDevicePerVoter: false,
      updatedAt: nowMinus(90),
    })
  );

  // Delegated Panitia CANNOT list deviceClaims, delete deviceClaims, reset deviceHash, or delete nimClaims
  await assertFails(delegatedDb.collection("deviceClaims").get());
  await assertFails(delegatedDb.collection("deviceClaims").doc(studentDevice).delete());
  await assertFails(
    delegatedDb.collection("voters").doc(studentUid).update({
      deviceHash: "",
      updatedAt: nowMinus(80),
    })
  );
  await assertFails(delegatedDb.collection("nimClaims").doc("240401111").delete());

  // Primary admin soni.2024 CAN list deviceClaims and one-click unlock both student & delegated Panitia devices
  await assertSucceeds(mainAdminDb.collection("deviceClaims").get());

  const unlockStudentBatch = mainAdminDb.batch();
  unlockStudentBatch.delete(mainAdminDb.collection("deviceClaims").doc(studentDevice));
  unlockStudentBatch.update(mainAdminDb.collection("voters").doc(studentUid), {
    deviceHash: "",
    updatedAt: nowMinus(70),
  });
  await assertSucceeds(unlockStudentBatch.commit());

  const unlockDelegatedBatch = mainAdminDb.batch();
  unlockDelegatedBatch.delete(mainAdminDb.collection("deviceClaims").doc(delegatedDevice));
  unlockDelegatedBatch.update(mainAdminDb.collection("voters").doc(delegatedUid), {
    deviceHash: "",
    updatedAt: nowMinus(60),
  });
  await assertSucceeds(unlockDelegatedBatch.commit());
});

test("Voting schedule window (votingStartAt & votingEndAt) blocks early/expired votes even when votingOpen is true", async () => {
  await seedConfigAndDptAndCandidates({ votingOpen: true });

  const panitiaDb = adminContext().firestore();
  const studentDb = voterContext("uid_sched", "sched.2024@mhs.unisda.ac.id").firestore();
  const ts = nowMinus();

  // Verify student first
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("dpt").doc("240401777").set({
      nim: "240401777",
      fullName: "Dewi Jadwal",
      normalizedName: "dewi jadwal",
      faculty: "Teknik",
      studyProgram: "Informatika",
      campusEmail: "sched.2024@mhs.unisda.ac.id",
      eligible: true,
      updatedAt: ts,
    });
    await db.collection("voters").doc("uid_sched").set({
      userId: "uid_sched",
      email: "sched.2024@mhs.unisda.ac.id",
      nim: "240401777",
      fullName: "Dewi Jadwal",
      faculty: "Teknik",
      studyProgram: "Informatika",
      deviceHash: "",
      verificationStatus: "verified",
      verificationMethod: "campus_email",
      votedCategories: [],
      updatedAt: ts,
    });
  });

  // Invalid config: votingEndAt <= votingStartAt must be rejected
  await assertFails(
    panitiaDb.collection("electionConfig").doc("current").update({
      votingStartAt: new Date(Date.now() + 3600_000),
      votingEndAt: new Date(Date.now() + 1800_000),
      updatedAt: nowMinus(50),
    })
  );

  // 1. Schedule in the future -> voting MUST FAIL
  await assertSucceeds(
    panitiaDb.collection("electionConfig").doc("current").update({
      votingStartAt: new Date(Date.now() + 3600_000),
      votingEndAt: new Date(Date.now() + 7200_000),
      updatedAt: nowMinus(40),
    })
  );

  const receiptId = `uid_sched_${CYCLE_ID}_BEM_UNIV`;
  const earlyVote = studentDb.batch();
  earlyVote.set(studentDb.collection("ballotReceipts").doc(receiptId), {
    userId: "uid_sched",
    nim: "240401777",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    receiptHash: "11223344556677889900",
    votedAt: nowMinus(30),
  });
  earlyVote.update(studentDb.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: nowMinus(30),
  });
  earlyVote.update(studentDb.collection("voters").doc("uid_sched"), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: nowMinus(30),
  });
  await assertFails(earlyVote.commit());

  // 2. Schedule already ended (even with votingOpen: true) -> voting MUST FAIL
  await assertSucceeds(
    panitiaDb.collection("electionConfig").doc("current").update({
      votingStartAt: new Date(Date.now() - 7200_000),
      votingEndAt: new Date(Date.now() - 60_000),
      updatedAt: nowMinus(20),
    })
  );

  const lateVote = studentDb.batch();
  lateVote.set(studentDb.collection("ballotReceipts").doc(receiptId), {
    userId: "uid_sched",
    nim: "240401777",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    receiptHash: "11223344556677889900",
    votedAt: nowMinus(10),
  });
  lateVote.update(studentDb.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: nowMinus(10),
  });
  lateVote.update(studentDb.collection("voters").doc("uid_sched"), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: nowMinus(10),
  });
  await assertFails(lateVote.commit());

  // 3. Schedule currently open -> voting MUST SUCCEED
  await assertSucceeds(
    panitiaDb.collection("electionConfig").doc("current").update({
      votingStartAt: new Date(Date.now() - 3600_000),
      votingEndAt: new Date(Date.now() + 3600_000),
      updatedAt: nowMinus(5),
    })
  );

  const openVote = studentDb.batch();
  openVote.set(studentDb.collection("ballotReceipts").doc(receiptId), {
    userId: "uid_sched",
    nim: "240401777",
    electionCycleId: CYCLE_ID,
    category: "BEM_UNIV",
    faculty: "",
    receiptHash: "11223344556677889900",
    votedAt: nowMinus(1),
  });
  openVote.update(studentDb.collection("candidates").doc("cand_bem_1"), {
    voteCount: 1,
    updatedAt: nowMinus(1),
  });
  openVote.update(studentDb.collection("voters").doc("uid_sched"), {
    votedCategories: [`${CYCLE_ID}_BEM_UNIV`],
    updatedAt: nowMinus(1),
  });
  await assertSucceeds(openVote.commit());
});




