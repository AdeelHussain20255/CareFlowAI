# CareFlow AI — Product Requirements Document

**Document type:** as-built product requirements and verification record  
**Product:** CareFlow AI desktop clinic queue system  
**Version:** 1.0  
**Last verified:** 2026-12-11  
**Source of truth:** the checked-in Java source, NetBeans metadata, and prebuilt JAR  
**Change class:** documentation only — no application files modified

---

## 1. Document Control

### 1.1 Purpose

This PRD records what CareFlow AI actually does, why it exists, how it is verified, and what is explicitly out of scope. It is written for:

- the project author and reviewers;
- a Data Structures and Algorithms (DSA) course instructor;
- future maintainers who need to distinguish implemented behaviour from proposals;
- anyone evaluating whether the project is safe or suitable for a real clinic (**it is not** — see §26).

### 1.2 Academic Context

Course: Data Structures (CS-2105)  
Term: Fall 2026  
Instructor: Muhammad Saleem  
Semester: 3, Section C

### 1.3 Project Team

1. Muhammad Huzaifa Faheem | 25F-CS-141
2. Adeel Hussain | 25F-CS-170
3. Muhammad Essa | 25F-CS-155
4. Raza Ali | 25F-CS-165
5. Hassan Jawaid | 25F-CS-132

### 1.4 Status legend

| Label             | Meaning                                                                                 |
| ----------------- | --------------------------------------------------------------------------------------- |
| **[Implemented]** | Present in the checked-in source and observable through the UI or a direct method call. |
| **[Assumption]**  | A condition taken as true for this academic scope; not enforced by code or policy.      |
| **[Limitation]**  | A known gap or undesirable behaviour in the current implementation.                     |
| **[Future]**      | A proposal. It is not implemented and must not be read as a current capability.         |
| **[Verified]**    | Checked against the listed source file or artifact, not inferred from the product name. |

### 1.5 Sources inspected

| Source                                  | Relevance                                                    |
| --------------------------------------- | ------------------------------------------------------------ |
| `src/ai/SymptomAnalyzer.java`           | Keyword lists, matching rules, triage result                 |
| `src/dsa/CircularQueue.java`            | Array-backed FIFO queue, wrap-around, capacity behaviour     |
| `src/dsa/ClinicManager.java`            | Registration, counters, routing, calling, lookup, statistics |
| `src/model/patient.java`                | Patient fields and mutability                                |
| `src/ui/HospitalDashboard.java`         | UI, validation, sample data, table, event handling           |
| `src/ui/HospitalDashboard.form`         | NetBeans UI metadata                                         |
| `nbproject/project.properties`          | Java 25 source/target, main class, dist JAR                  |
| `build.xml`, `nbproject/build-impl.xml` | Ant build and run targets                                    |
| `manifest.mf`, `dist/CareFlowAi.jar`    | Manifest, entry point, build provenance                      |
| `src/icons/`, `test/`                   | UI assets; absence of automated tests                        |

### 1.6 Terminology

- **Emergency lane:** the per-department `CircularQueue` holding patients whose symptom text matched an emergency phrase.
- **Normal lane:** the per-department `CircularQueue` holding all other patients.
- **Active patient:** a patient currently present in a queue and in the lookup map.
- **Treated:** a patient successfully removed by a call action during the current application run.
- **Global call:** `All(Priority)` — emergency queues across all departments, then normal queues across all departments.

---

## 2. Executive Summary

CareFlow AI is a Java Swing desktop application for a small walk-in clinic. A receptionist enters a patient's name, age, and symptoms. A deterministic keyword analyzer suggests one of four departments and an emergency/normal flag. The patient receives a department-prefixed token and is placed into one of eight custom circular queues.

The core academic value is the data-structure work:

- a hand-written array-backed `CircularQueue` with O(1) enqueue/dequeue and modulo wrap-around;
- two FIFO lanes per department, with the emergency lane checked first;
- a `HashMap` for average O(1) active-token lookup;
- `ArrayList` snapshots that preserve FIFO order for the Swing table;
- a fixed-capacity design (8 × 50 = 400 queue slots).

The product is an academic prototype. The "AI" is keyword matching; there is no model, inference service, database, network call, or persistence. The UI is a fixed-size desktop window. There are no automated tests, no user accounts, and no clinical validation.

---

## 3. Problem Statement

Small clinic reception desks often manage walk-ins with paper lists or ad-hoc spreadsheets. This creates three concrete problems in a teaching-scale simulation:

1. **Routing ambiguity.** A receptionist may not know which department should see a patient first.
2. **Priority inversion.** A patient who arrived later with an urgent symptom can wait behind routine cases if the queue is strictly arrival-ordered.
3. **Lookup friction.** Finding an active patient by token in a list becomes slower as the waiting room grows.

CareFlow AI addresses these in a deliberately small, inspectable system:

- keyword rules provide a transparent department suggestion;
- separate emergency lanes let urgent patients bypass normal arrivals;
- a bounded circular queue avoids shifting array elements;
- a hash map makes active-token lookup independent of queue length on average.

The problem statement does **not** claim clinical triage accuracy. It claims a DSA demonstration with a usable desktop workflow.

---

## 4. Goals and Objectives

### 4.1 Product goals

| ID   | Goal                                             | Measure of success                                                                                                                                                                                                                                                                                                                                                                                     | Status        |
| ---- | ------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------- |
| G-01 | Demonstrate a custom circular queue              | Queue passes wrap-around and FIFO checks; no element shifting on dequeue                                                                                                                                                                                                                                                                                                                               | [Implemented] |
| G-02 | Demonstrate emergency-first scheduling           | Emergency lane is always checked before normal lane for a given department. Global calls (`All(Priority)`) scan emergency queues in the fixed order Cardiology → Orthopedics → ENT → General, then all normal queues in the same order. A non-empty emergency queue in an earlier department can delay emergency patients in later departments; the design does not prevent emergency-lane starvation. | [Implemented] |
| G-03 | Demonstrate average O(1) active-token lookup     | Search uses `HashMap`, not a linear scan                                                                                                                                                                                                                                                                                                                                                               | [Implemented] |
| G-04 | Provide a complete registration-to-call workflow | A patient can be registered, tokenised, queued, searched, and called from one window                                                                                                                                                                                                                                                                                                                   | [Implemented] |
| G-05 | Keep the rule engine transparent                 | Keywords and scoring are readable in source; no opaque model                                                                                                                                                                                                                                                                                                                                           | [Implemented] |
| G-06 | Produce source-verified documentation            | Claims trace to files; animations match code behaviour                                                                                                                                                                                                                                                                                                                                                 | [Verified]    |

### 4.2 Learning objectives

- Implement and reason about circular arrays with `front`, `rear`, and `size`.
- Explain why `size` resolves the full/empty ambiguity.
- Combine two queues into a priority policy without losing FIFO within each lane.
- Use a hash map for active-record lookup and articulate its average/worst-case caveats.
- Separate presentation (`HospitalDashboard`) from coordination (`ClinicManager`), analysis (`SymptomAnalyzer`), storage (`CircularQueue`), and data (`patient`).
- Articulate the emergency-first scanning order and its limitations: emergency queues are scanned Cardiology → Orthopedics → ENT → General; only when all emergency lanes are empty does the scan proceed to normal queues. A non-empty emergency queue in an earlier department can delay emergency patients in later departments.

### 4.3 Non-objectives

Goals deliberately excluded: clinical decision support, diagnosis, treatment recommendation, regulatory compliance, multi-user operation, and production deployment. See §5 and §26.

---

## 5. Non-Goals

The following are **not** goals of the current product:

| ID    | Non-goal                                       | Consequence                                                                  |
| ----- | ---------------------------------------------- | ---------------------------------------------------------------------------- |
| NG-01 | Diagnose or treat disease                      | The system only routes by keywords; it must not be used for care decisions.  |
| NG-02 | Replace a clinician or triage nurse            | No severity model, vitals, age weighting, or human override workflow exists. |
| NG-03 | Train or host a machine-learning model         | No model files, inference runtime, or training pipeline exist.               |
| NG-04 | Call external APIs or LLMs                     | The application has no network client.                                       |
| NG-05 | Persist data                                   | Closing the app loses all state.                                             |
| NG-06 | Support multiple concurrent users or terminals | One JVM, one `JFrame`, one in-memory manager.                                |
| NG-07 | Provide authentication or role-based access    | Anyone at the keyboard can register, call, or search.                        |
| NG-08 | Provide billing, inventory, or reporting       | Out of scope.                                                                |
| NG-09 | Guarantee accessibility or localisation        | English keywords; no accessibility audit.                                    |
| NG-10 | Serve as a production scheduling engine        | Fixed capacity, static estimates, no concurrency control.                    |

---

## 6. Target Users

### 6.1 Primary persona — receptionist (simulated)

- **Context:** walk-in clinic front desk, single workstation.
- **Goal:** register a patient quickly, learn the suggested department, hand over a token.
- **Needs:** clear validation, visible token/priority/wait, a queue table that can be filtered.
- **Current support:** registration form, live suggestion, token dialog, filterable table.
- **Gaps:** no patient identity verification, no appointment lookup, no printing.

### 6.2 Secondary persona — clinician / queue caller (simulated)

- **Context:** calls the next patient for a department or globally.
- **Goal:** see the next patient and avoid missing emergencies.
- **Needs:** emergency-first ordering, per-department calling, a "now serving" banner.
- **Current support:** department and `All(Priority)` call modes; banner; emergency-row highlight.
- **Gaps:** no clinician roster, room assignment, or consultation timer.

### 6.3 Reviewer persona — DSA instructor / maintainer

- **Context:** evaluating data-structure choices and code clarity.
- **Goal:** trace behaviour to source and reason about complexity.
- **Needs:** small codebase, explicit algorithms, honest limitations.
- **Current support:** five Java classes, custom queue, this PRD, source-verified README.

### 6.4 Out-of-scope users

Patients do not interact with the system directly. There is no patient portal, SMS, or self-service kiosk. Administrators have no configuration UI.

---

## 7. Scope

### 7.1 In scope — implemented

- Single-window Swing application.
- Registration of name, age, and symptoms.
- Numeric age validation from 1 to 120.
- Rule-based department suggestion and emergency flag.
- Live suggestion preview while typing symptoms.
- Per-department token generation with one counter per department.
- Eight circular queues, capacity 50 each.
- Emergency-first calling per department (emergency lane checked before normal lane). Global calls (`All(Priority)`) scan emergency queues in the fixed order Cardiology → Orthopedics → ENT → General before any normal queue is considered. A non-empty emergency queue in an earlier department can delay emergency patients in later departments; the design does not prevent emergency-lane starvation.
- Wait estimate at registration (10 minutes per patient ahead).
- Active-token search.
- Dashboard counts: total waiting, Cardiology waiting, emergency waiting, treated.
- Queue table with filter and emergency highlighting.
- Three sample patients loaded at startup.

### 7.2 Out of scope — not implemented

- Machine learning, LLMs, external triage APIs.
- Database, files, CSV import/export, audit log.
- Accounts, roles, authentication, authorisation.
- Appointment scheduling, SMS/email, printing.
- Discharge workflow, medical history, prescriptions.
- Multi-clinic or multi-terminal support.
- Configurable departments, capacities, or consultation time.
- Automated tests or CI.

### 7.3 Scope boundary statement

If a behaviour is not listed in §7.1, it should be assumed absent unless this document explicitly marks it **[Future]**. The animations and diagrams explain the implemented scope; they do not add features.

---

## 8. Product Overview

### 8.1 User-facing surface

A single `JFrame` contains:

- a registration area (name, age, symptoms, live AI suggestion);
- a doctor/call console (department selector, `Call Next Patient`, now-serving banner, token search);
- a queue table with a department filter;
- four stat cards;
- custom rounded panels and labels.

### 8.2 Core flow

```text
enter patient data
  -> validate required fields and age
  -> analyze symptoms (emergency scan + department score)
  -> generate token
  -> compute estimated wait
  -> enqueue into emergency or normal lane
  -> add token to active lookup map
  -> refresh table and stat cards
  -> show token dialog
```

### 8.3 Calling flow

```text
select department or All(Priority)
  -> emergency queue for that scope is checked first
  -> dequeue front patient
  -> remove token from lookup map
  -> increment treated count
  -> update now-serving banner
  -> refresh table and stat cards
```

### 8.4 State model

All state is held by a single `ClinicManager` instance created as a field of the dashboard. Restarting the application resets counters, queues, lookup entries, treated count, and the now-serving banner. Sample data is re-created at each launch.

### 8.5 Visual identity

The documentation uses a dark navy visual system with blue for neutral actions, red for emergency, green for normal/completed, and amber for pointer positions. The application itself uses a light Swing form with custom rounded accents and a red emergency row highlight; the GIFs are explanatory diagrams, not UI captures.

---

## 9. Functional Requirements

### 9.1 Requirement register

| ID    | Requirement                                                                     | Priority | Status        | Verification                           |
| ----- | ------------------------------------------------------------------------------- | -------- | ------------- | -------------------------------------- |
| FR-01 | Accept name, age, and symptoms from the registration form.                      | Must     | [Implemented] | UI inspection; `handleRegisterPatient` |
| FR-02 | Reject empty name, age, or symptoms with a message.                             | Must     | [Implemented] | `handleRegisterPatient` validation     |
| FR-03 | Reject non-numeric age and ages outside 1–120.                                  | Must     | [Implemented] | `Integer.parseInt` + range check       |
| FR-04 | Analyze symptoms with keyword rules, returning department + emergency flag.     | Must     | [Implemented] | `SymptomAnalyzer.analyze`              |
| FR-05 | Score four departments and choose the highest score; default to General.        | Must     | [Implemented] | `analyze` scoring loop                 |
| FR-06 | Generate a token from a per-department counter starting at 101.                 | Must     | [Implemented] | `ClinicManager.registerPatient`        |
| FR-07 | Enqueue emergency patients in the emergency lane and others in the normal lane. | Must     | [Implemented] | `registerPatient` queue selection      |
| FR-08 | Reject registrations when the target lane is full.                              | Must     | [Implemented] | `CircularQueue.enqueue` + UI message   |
| FR-09 | Compute estimated wait at registration.                                         | Must     | [Implemented] | `patientsAhead * 10`                   |
| FR-10 | Insert successful registrations into the active lookup map.                     | Must     | [Implemented] | `patientLookupMap.put`                 |
| FR-11 | Show a live department suggestion while symptoms are typed.                     | Should   | [Implemented] | `txtSymptomsKeyReleased`               |
| FR-12 | Show a queue table with token, name, age, department, wait, priority.           | Must     | [Implemented] | `setupTable` + `refreshDashboard`      |
| FR-13 | Filter the table by All or one department.                                      | Must     | [Implemented] | `cmbFilterDeptActionPerformed`         |
| FR-14 | Call the next patient for a selected department, emergency first.               | Must     | [Implemented] | `callNextPatient`                      |
| FR-15 | Call the next patient globally, all emergencies before any normal.              | Must     | [Implemented] | `callNextGlobal`                       |
| FR-16 | Remove called patients from active token lookup.                                | Must     | [Implemented] | `patientLookupMap.remove`              |
| FR-17 | Search active patients by token, case-insensitively.                            | Must     | [Implemented] | `searchByToken`                        |
| FR-18 | Display total waiting, Cardiology waiting, emergency waiting, and treated.      | Must     | [Implemented] | `refreshDashboard`                     |
| FR-19 | Highlight emergency rows distinctly.                                            | Should   | [Implemented] | `setupTable` renderer                  |
| FR-20 | Load three sample patients at startup.                                          | Should   | [Implemented] | `loadSampleData`                       |
| FR-21 | Show a now-serving banner after a successful call.                              | Should   | [Implemented] | `handleCallNext`                       |

### 9.2 Requirement notes

- Priorities are retrospective. Every "Must" is already implemented in this as-built document.
- "Should" items are implemented but not essential to the core queue demonstration.
- No requirement in this table depends on a database, network, or external service.

---

## 10. User Stories

| ID    | Story                                                                                                                                                                                                                    | Acceptance                 |
| ----- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | -------------------------- |
| US-01 | As a receptionist, I want to register a walk-in patient with name, age, and symptoms so that they enter the queue.                                                                                                       | FR-01, FR-02, FR-03, FR-07 |
| US-02 | As a receptionist, I want a suggested department so that I do not have to interpret the symptom text manually.                                                                                                           | FR-04, FR-05, FR-11        |
| US-03 | As a receptionist, I want a token and estimated wait so that I can tell the patient what to expect.                                                                                                                      | FR-06, FR-09               |
| US-04 | As a queue caller, I want emergencies to be seen before routine cases so that urgency is respected.                                                                                                                      | FR-07, FR-14, FR-15        |
| US-05 | As a queue caller, I want to call the next patient for one department so that I can run a specific clinic.                                                                                                               | FR-14                      |
| US-06 | As a queue caller, I want to call the next patient across all departments so that emergency queues are checked first in the fixed order Cardiology → Orthopedics → ENT → General, before any normal queue is considered. | FR-15                      |
| US-07 | As a receptionist, I want to search an active token so that I can answer "where is this patient?".                                                                                                                       | FR-17                      |
| US-08 | As a clinic supervisor, I want waiting and treated counts so that I can see the current load.                                                                                                                            | FR-18                      |
| US-09 | As a reviewer, I want the rule set and complexity documented so that I can assess the DSA work.                                                                                                                          | §11, §21                   |

### 10.1 Story-level constraints

- US-03's estimate is a snapshot, not a live prediction.
- US-06 scans emergency queues in the fixed order Cardiology → Orthopedics → ENT → General; only when all emergency queues are empty does it proceed to normal queues. A continuously non-empty emergency queue in an earlier department can delay emergency patients in later departments. US-06 does not rank emergencies by severity.
- US-07 returns active patients only; a treated patient is intentionally "not found".

---

## 11. Triage Requirements

### 11.1 Functional definition

`SymptomAnalyzer.analyze(String)` must return a `TriageResult` containing:

- `department`: one of `Cardiology`, `Orthopedics`, `ENT`, `General`;
- `isEmergency`: `true` if any emergency phrase matches, otherwise `false`.

### 11.2 Input normalisation

1. If `symptomsText` is `null` or trims to empty, return `("General", false)` immediately.
2. Otherwise use `symptomsText.toLowerCase().trim()` for all matching.

### 11.3 Emergency phrases

The exact list, in source order:

1. `severe chest pain`
2. `chest pain`
3. `bleeding`
4. `unconscious`
5. `heart attack`
6. `shortness of breath`
7. `difficulty breathing`
8. `fracture`
9. `stroke`
10. `critical`

Detection stops at the first match. The result is boolean; the matching phrase is not stored or shown.

### 11.4 Department keywords

| Department  | Count | Exact keywords                                                                                        |
| ----------- | ----: | ----------------------------------------------------------------------------------------------------- |
| Cardiology  |     9 | `chest`, `heart`, `heartbeat`, `palpitation`, `bp`, `blood pressure`, `breath`, `breathing`, `angina` |
| Orthopedics |    10 | `bone`, `fracture`, `joint`, `knee`, `back`, `backache`, `spine`, `sprain`, `shoulder`, `ankle`       |
| ENT         |    10 | `ear`, `throat`, `nose`, `sinus`, `hear`, `hearing`, `tonsil`, `voice`, `sore throat`, `earache`      |
| General     |     9 | `fever`, `flu`, `cold`, `cough`, `headache`, `weakness`, `vomiting`, `stomach`, `fatigue`             |

Total: **38** department keywords.

### 11.5 Scoring

- Initialise `bestDepartment = "General"` and `highestScore = 0`.
- For each department, `score` is the number of that department's keywords for which `matchesWord` returns true.
- Replace the best department only when `score > highestScore`.
- Equal scores do **not** replace the current best.
- Return the best department and the independently computed emergency flag.

### 11.6 Matching rule

```java
private boolean matchesWord(String text, String keyword) {
    return text.matches(".*\\b" + Pattern.quote(keyword) + "\\b.*");
}
```

**Required behaviour of the current rule set:**

| Case                         | Current result                                          | Classification |
| ---------------------------- | ------------------------------------------------------- | -------------- |
| `"fracture"`                 | Orthopedics + emergency                                 | [Implemented]  |
| `"mild fever and headache"`  | General + normal, score 2                               | [Implemented]  |
| `"severe chest pain and bp"` | Cardiology + emergency, score 2                         | [Implemented]  |
| `""` / `null`                | General + normal                                        | [Implemented]  |
| `"headaches"`                | No General match; falls back to General + normal        | [Limitation]   |
| `"no chest pain"`            | Emergency (negation ignored)                            | [Limitation]   |
| `"chest\npain"`              | Potentially no match because `.` does not cross newline | [Limitation]   |
| Equal department scores      | Winner depends on `HashMap` iteration order             | [Limitation]   |

### 11.7 Clinical safety requirement

The analyzer must never be presented as a diagnosis. It is a routing heuristic for a course project. Any UI wording such as "AI Suggested Department" must be understood as branding for keyword matching, not evidence of a trained model.

**Status:** [Limitation] / [Assumption]. No clinical validation exists.

---

## 12. Registration and Validation

### 12.1 Fields

| Field     | Type                         | Requirements             |
| --------- | ---------------------------- | ------------------------ |
| Full name | Text                         | Non-empty after trimming |
| Age       | Text input parsed as integer | Numeric, 1–120 inclusive |
| Symptoms  | Multi-line text              | Non-empty after trimming |

### 12.2 Validation order

1. Trim name, age text, and symptoms.
2. If any is empty, show `"Please fill all fields!"` and stop.
3. Parse age with `Integer.parseInt`.
4. If parsing fails or age ≤ 0 or age > 120, show `"Please enter a valid numeric age (1 - 120)."` with title `"Invalid Age"` and stop.
5. Call `ClinicManager.registerPatient(name, age, symptoms)`.
6. If it returns `null`, show `"Queue is FULL!"` and stop.
7. Clear name, age, and symptoms.
8. Refresh dashboard.
9. Show a dialog with token, department, priority, and estimated wait.

### 12.3 Registration result dialog

Exact fields:

```text
Token: <token>
Department: <department>
Priority: EMERGENCY | NORMAL
Est. Wait: <n> mins
```

### 12.4 Known validation/UX issues

- **Stale live preview after registration.** The fields are cleared, but `updateLiveAiPreview()` is not called. The previous suggestion can remain until the next key release. [Limitation]
- **No duplicate-person detection.** Names are not unique keys; two patients may share a name.
- **No age unit ambiguity.** Age is treated as years.
- **Queue overflow consumes a token number.** See §13.4.
- **No symptom length limit.** Very long input can stress the regex path on the Swing event thread.

---

## 13. Token and Identifier Rules

### 13.1 Format

```text
<prefix>-<counter>
```

The prefix is the uppercase first character of the department name:

| Department  | Prefix | Example |
| ----------- | ------ | ------- |
| Cardiology  | `C`    | `C-101` |
| Orthopedics | `O`    | `O-101` |
| ENT         | `E`    | `E-101` |
| General     | `G`    | `G-101` |

### 13.2 Counter model

- One counter per department, stored in `Map<String, Integer>`.
- All counters initialise to `100`.
- The next number is `current + 1`; the first token is therefore `101`.
- Emergency and normal registrations within the same department **share** the counter.
- Tokens are unique within a department for one application session.

### 13.3 Generation sequence

```text
nextNum = tokenCounters.get(dept) + 1
tokenCounters.put(dept, nextNum)
token = prefix + "-" + nextNum
```

### 13.4 Overflow edge case

The counter is incremented **before** the queue-full check. If the target lane is full:

- `registerPatient` returns `null`;
- no patient is stored;
- the consumed token number is never reused in that session.

**Status:** [Implemented] but [Limitation] from a numbering-consistency perspective. A future version should check capacity before allocating a number.

### 13.5 Lookup key

The active lookup map uses `token.toUpperCase()` as the key. Search trims and uppercases the query. There is no separate patient ID.

---

## 14. Queue and Scheduling Rules

### 14.1 Queue inventory

`ClinicManager` creates eight `CircularQueue` instances:

- `emergencyQueues`: Cardiology, Orthopedics, ENT, General;
- `normalQueues`: Cardiology, Orthopedics, ENT, General.

Each is constructed with `QUEUE_CAPACITY = 50`.

### 14.2 Queue invariants

- `front` points at the oldest element.
- `rear` points at the newest element, or `-1` when empty.
- `size` is the number of stored elements.
- `enqueue` writes at `(rear + 1) % capacity`, then increments `size`.
- `dequeue` reads at `front`, nulls the slot, advances `(front + 1) % capacity`, then decrements `size`.
- `getAllPatients` walks from `front` for `size` steps, preserving FIFO order.
- `isEmpty` checks `size == 0`; `isFull` checks `size == capacity`.

### 14.3 Routing rule

```text
targetQueue = isEmergency
    ? emergencyQueues.get(department)
    : normalQueues.get(department)
```

The department always comes from the analyzer. There is no manual department override in the UI.

### 14.4 Call rules

#### Per department

1. Verify the department exists; otherwise return `null`.
2. If the emergency queue is non-empty, dequeue from it.
3. Otherwise dequeue from the normal queue.
4. If a patient was returned, remove the uppercase token from the lookup map and increment `totalServedCount`.

#### Global `All(Priority)`

1. Iterate emergency queues in the fixed order Cardiology → Orthopedics → ENT → General and call the first non-empty one.
2. If all emergency queues are empty, iterate normal queues in the same fixed order.
3. Return `null` if every queue is empty.

### 14.5 Snapshot order

`getQueueSnapshot(filterDept)` iterates departments in the fixed order Cardiology → Orthopedics → ENT → General. For each matching department it appends:

1. the emergency queue's patients, front to rear;
2. the normal queue's patients, front to rear.

The table therefore groups by department and puts emergency rows before normal rows within each department. This is a **display order**, not a claim that all emergency patients globally precede all normal patients in the table.

### 14.6 Priority semantics

- Emergency is a **lane**, not a numeric triage score.
- Within an emergency lane, order is strictly FIFO.
- Within a normal lane, order is strictly FIFO.
- A global call scans all emergency lanes before any normal lane, so a later-arriving emergency can precede an earlier normal patient in another department.
- There is no starvation protection beyond the global scan.

### 14.7 Filter vs call target

The table filter (`cmbFilterDept`) only affects display. The call target (`cmbCallDept`) is a separate dropdown. Changing the table filter does not change which department `Call Next Patient` uses.

---

## 15. Wait-Time Estimation

### 15.1 Formula

At registration, before enqueue:

```text
AVG_CONSULTATION_MINS = 10

if emergency:
    patientsAhead = emergencyQueue.getSize()
else:
    patientsAhead = emergencyQueue.getSize() + normalQueue.getSize()

estWaitMinutes = patientsAhead * 10
```

### 15.2 Interpretation

- Emergency patients wait only behind the emergency lane.
- Normal patients wait behind the emergency lane **and** the normal lane.
- The estimate assumes each ahead patient takes exactly 10 minutes.
- The estimate is a static snapshot stored on the `patient` object.

### 15.3 Display behaviour

| Surface              | Emergency                                                             | Normal           |
| -------------------- | --------------------------------------------------------------------- | ---------------- |
| Registration dialog  | Numeric `Est. Wait: n mins` (often 0 if the emergency lane was empty) | Numeric `n mins` |
| Queue table          | `Immediate`                                                           | `<n> mins`       |
| Search result dialog | Numeric `Est. Wait: n mins`                                           | Numeric `n mins` |

### 15.4 Known limitations

- Estimates are never recalculated after registration.
- A normal estimate includes emergency patients but does not account for future emergency arrivals.
- There is no service-time variance, no no-show handling, and no clinician availability model.
- "Immediate" in the table is a presentation label; the patient may still wait behind earlier emergency patients.

---

## 16. Search Requirements

### 16.1 Input

- Free-text token field.
- `trim()` applied.
- `toUpperCase()` applied inside `searchByToken`.

### 16.2 Behaviour

| Condition                                             | Result                                                  |
| ----------------------------------------------------- | ------------------------------------------------------- |
| Token exists in active lookup                         | Dialog with token, name, department, estimated wait     |
| Token not active (treated, mistyped, or never issued) | `"Token not found in active queues."`                   |
| Empty input                                           | Lookup misses; same not-found message                   |
| `null` token passed directly                          | `searchByToken` returns `null`                          |
| Lowercase/whitespace variants                         | Normalised and matched                                  |
| Department prefix                                     | Not separately validated; exact token match is required |

### 16.3 Scope

- Search is **active-only**. Called patients are removed from the map immediately.
- There is no history, discharge list, fuzzy match, name search, or partial-token search.
- There is no rate limiting or audit trail.

### 16.4 Complexity

`O(L)` for trim/uppercase plus average `O(1)` for the hash-map lookup, where `L` is the token length. The map may degrade to `O(log n)` under heavy collisions.

---

## 17. Dashboard Metrics

### 17.1 Cards

| Card          | Label produced     | Calculation                                    | Semantics                             |
| ------------- | ------------------ | ---------------------------------------------- | ------------------------------------- |
| Total waiting | `Total Waiting: n` | `patientLookupMap.size()`                      | All active patients across all queues |
| Cardiology    | `Cardiology: n`    | emergency + normal size for Cardiology         | Cardiology only, not all departments  |
| Emergency     | `Emergency: n`     | sum of four emergency queue sizes              | Emergency lane occupancy              |
| Treated       | `Treated: n`       | session counter incremented on successful call | Not persisted; resets on restart      |

### 17.2 Consistency expectations

- A successful registration increases Total Waiting by 1 and the appropriate department/emergency counts.
- A successful call decreases the relevant queue count and Total Waiting by 1, and increases Treated by 1.
- A failed registration (queue full) does not change any count, but may consume a token number.
- Sample patients count as waiting at startup and as treated only after being called.

### 17.3 Limitations

- Total Waiting relies on the lookup map, not on a sum over queues. If an inconsistency were introduced (for example by a future bug), the card would reflect the map.
- There is no separate "normal waiting" card.
- Treated is per session and monotonically non-decreasing until restart.
- Counts update synchronously during `refreshDashboard`.

---

## 18. Queue Table and Filtering

### 18.1 Columns

| Index | Column       | Value                                           |
| ----: | ------------ | ----------------------------------------------- |
|     0 | Token        | Patient token                                   |
|     1 | Patient Name | Name                                            |
|     2 | Age          | Integer age                                     |
|     3 | Department   | Department string                               |
|     4 | Est. Wait    | `Immediate` for emergency, otherwise `<n> mins` |
|     5 | Priority     | `EMERGENCY` or `NORMAL`                         |

### 18.2 Table model

- `DefaultTableModel` with the six columns.
- `isCellEditable` returns `false` for every cell.
- Row height is 30.
- Rows are rebuilt from scratch on each refresh (`setRowCount(0)` then add).
- The table is **not sortable** by header clicks; no row sorter is installed.

### 18.3 Renderer

- Emergency rows: background `#FEE2E2`, foreground `#991B1B`.
- Normal rows: white background, black foreground.
- The renderer reads column 5 to choose colours.
- **Limitation:** the custom colours override normal Swing selection styling, so selected rows may not show the usual highlight.

### 18.4 Filter

`cmbFilterDept` options:

1. `All`
2. `Cardiology`
3. `Orthopedics`
4. `ENT`
5. `General`

Changing the filter calls `refreshDashboard()`, which uses `getQueueSnapshot(filter)`. Filtering is display-only and does not mutate queues.

### 18.5 Empty state

When the filtered snapshot is empty, the table has zero rows and the now-serving banner may still show the last called patient. There is no empty-state illustration or message inside the table.

---

## 19. Data Model

### 19.1 `model.patient`

| Field            | Type      | Mutability         | Notes                              |
| ---------------- | --------- | ------------------ | ---------------------------------- |
| `token`          | `String`  | Set in constructor | Department prefix + counter        |
| `name`           | `String`  | Set in constructor | Not unique                         |
| `age`            | `int`     | Set in constructor | 1–120 via UI validation            |
| `symptoms`       | `String`  | Set in constructor | Original text, not normalised copy |
| `department`     | `String`  | Set in constructor | Analyzer result                    |
| `isEmergency`    | `boolean` | Set in constructor | Analyzer result                    |
| `estWaitMinutes` | `int`     | Mutable setter     | Defaults to 0 until set            |

The class name is lowercase (`patient`) in the source; this document preserves it. There is no `equals`, `hashCode`, ID, timestamp, contact field, or treatment record.

### 19.2 `dsa.ClinicManager` state

| Field              | Type                         | Purpose                 |
| ------------------ | ---------------------------- | ----------------------- |
| `emergencyQueues`  | `Map<String, CircularQueue>` | Four emergency lanes    |
| `normalQueues`     | `Map<String, CircularQueue>` | Four normal lanes       |
| `tokenCounters`    | `Map<String, Integer>`       | Per-department counters |
| `patientLookupMap` | `Map<String, patient>`       | Active token search     |
| `analyzer`         | `SymptomAnalyzer`            | Shared rule engine      |
| `totalServedCount` | `int`                        | Session treated count   |

Constants:

- `QUEUE_CAPACITY = 50`;
- `AVG_CONSULTATION_MINS = 10`.

No field is static except the constants, so state is per `ClinicManager` instance. The dashboard creates exactly one instance.

### 19.3 Identity and equality

Token strings are the only lookup key. Name and age are display data. There is no deduplication and no stable patient ID across sessions.

---

## 20. System Architecture

### 20.1 Components and responsibilities

| Component           | Package | Responsibility                                                                           |
| ------------------- | ------- | ---------------------------------------------------------------------------------------- |
| `HospitalDashboard` | `ui`    | Swing window, controls, table, validation messages, sample data trigger, custom painting |
| `ClinicManager`     | `dsa`   | Registration orchestration, queues, counters, lookup, calls, snapshots, stats            |
| `SymptomAnalyzer`   | `ai`    | Keyword lists, normalisation, emergency detection, department scoring                    |
| `CircularQueue`     | `dsa`   | Fixed-capacity FIFO array queue with wrap-around                                         |
| `patient`           | `model` | Data holder for one registration                                                         |

### 20.2 Dependency direction

```text
ui.HospitalDashboard
  -> dsa.ClinicManager
       -> ai.SymptomAnalyzer
       -> dsa.CircularQueue
       -> model.patient
```

`SymptomAnalyzer` and `CircularQueue` do not depend on the UI. `ClinicManager` does not import Swing. `patient` is a leaf model.

### 20.3 Runtime model

- One JVM process.
- One `JFrame` and one `ClinicManager`.
- All work runs on the Swing event dispatch thread.
- No threads, timers, sockets, files, or database connections.
- `refreshDashboard` rebuilds the table model and updates labels synchronously.

### 20.4 Startup sequence

1. `HospitalDashboard` constructor calls `initComponents()`.
2. Rounded styles are applied to labels, fields, and panels.
3. `setupTable()` configures columns, editability, row height, and renderer.
4. `loadSampleData()` registers Bilal Raza, Sarah Ahmed, and Ali Khan.
5. `updateLiveAiPreview()` sets the initial suggestion for empty symptoms.
6. `refreshDashboard()` populates the table and stat cards.
7. Window size is fixed at 1080 × 680, non-resizable, centred.

### 20.5 Build and packaging

- NetBeans Ant project.
- `javac.source=25`, `javac.target=25`.
- Main class `ui.HospitalDashboard`.
- Distributable `dist/CareFlowAi.jar`.
- No declared third-party dependencies.
- JAR manifest `Created-By: 25.0.2+10-LTS`; empty `Class-Path`.

### 20.6 Architectural limitations

- No persistence boundary, so domain state cannot outlive the process.
- No service layer; UI calls the manager directly.
- Regex work executes on the EDT.
- No dependency injection; the manager is constructed inside the frame.
- No interfaces/abstractions for queues or lookup, which limits substitutability and testing.

---

## 21. Algorithms and Complexity

### 21.1 Circular queue correctness

Let `C = 50`, `n = size`.

- **Empty:** `n == 0`; `front` and `rear` may point anywhere but are not used for emptiness.
- **Full:** `n == C`; `enqueue` refuses.
- **One element:** `front` and `rear` may be equal; `size` disambiguates from full.
- **Wrap:** after `rear = C - 1`, next enqueue sets `rear = 0`.
- **FIFO:** `getAllPatients` visits `(front + i) % C` for `i = 0..n-1`.

These invariants are the basis for the circular-queue animation.

### 21.2 Complexity table

Notation: `n` active patients, `K = 48` keyword checks, `T` text length, `L` token length, `D = 4` departments, `C = 50` capacity.

| Operation        | Method                          | Average             | Worst / notes                                          |
| ---------------- | ------------------------------- | ------------------- | ------------------------------------------------------ |
| Enqueue          | `CircularQueue.enqueue`         | O(1)                | O(1); false when full                                  |
| Dequeue          | `CircularQueue.dequeue`         | O(1)                | O(1); null when empty                                  |
| Peek             | `CircularQueue.peek`            | O(1)                | Unused by UI                                           |
| Queue snapshot   | `getAllPatients`                | O(n)                | Copies references                                      |
| Analyze          | `SymptomAnalyzer.analyze`       | O(K·T) typical      | Regex compilation/backtracking; multiline failure mode |
| Register         | `ClinicManager.registerPatient` | O(K·T + 1) typical  | HashMap worst O(log n) for tree bins                   |
| Call one dept    | `callNextPatient`               | O(1)                | One dequeue + map remove                               |
| Call global      | `callNextGlobal`                | O(D) = O(4)         | Up to 8 emptiness checks                               |
| Search           | `searchByToken`                 | O(L) + O(1) average | Trim/uppercase dominate                                |
| Snapshot all     | `getQueueSnapshot`              | O(n + D)            | Four departments, all active rows                      |
| Refresh          | `refreshDashboard`              | O(n + D)            | Rebuilds rows, updates labels                          |
| Emergency count  | `getEmergencyWaitingCount`      | O(D)                | Four queue sizes                                       |
| Department count | `getDepartmentWaitingCount`     | O(1)                | Two sizes                                              |
| Total waiting    | `getTotalWaitingCount`          | O(1)                | Map size                                               |
| Space            | all state                       | O(D·C + n)          | 400 fixed slots + up to n map entries                  |

### 21.3 Regex cost caveat

`String.matches` compiles a pattern on each call. `analyze` makes up to 48 calls (10 emergency + 38 department). The common-case description `O(K·T)` is a practical approximation, not a formal bound: backtracking and the `.*` wrappers can make individual matches more expensive, and the anchored whole-string match can fail on internal newlines. A production implementation would normalise line breaks and precompile or combine patterns.

### 21.4 HashMap caveat

The lookup is average O(1), not guaranteed O(1). Java `HashMap` can treeify collision bins and degrade operations to O(log n) for comparable keys. Tokens are short strings with low collision risk in this workload.

### 21.5 Space

- Eight queues × 50 references = 400 slots, allocated at startup.
- Lookup map holds at most the number of active patients (bounded by 400 in the absence of inconsistency).
- Each `patient` stores strings and primitives; no history is retained.
- `getQueueSnapshot` allocates a new `ArrayList` per refresh.

---

## 22. Error Handling and Edge Cases

| ID    | Condition                                      | Current behaviour                                           | Classification |
| ----- | ---------------------------------------------- | ----------------------------------------------------------- | -------------- |
| EC-01 | Empty name/age/symptoms                        | Dialog `"Please fill all fields!"`; registration stops      | [Implemented]  |
| EC-02 | Age is non-numeric                             | Dialog `"Please enter a valid numeric age (1 - 120)."`      | [Implemented]  |
| EC-03 | Age ≤ 0 or > 120                               | Same invalid-age dialog                                     | [Implemented]  |
| EC-04 | Target lane full                               | `registerPatient` returns `null`; dialog `"Queue is FULL!"` | [Implemented]  |
| EC-05 | Token counter overflow registration            | Counter already advanced; no patient stored                 | [Limitation]   |
| EC-06 | No patient to call                             | Dialog `"No patients waiting in <dept>"`                    | [Implemented]  |
| EC-07 | Empty `All(Priority)`                          | Same no-patients dialog with `All(Priority)` text           | [Implemented]  |
| EC-08 | Token not active                               | Dialog `"Token not found in active queues."`                | [Implemented]  |
| EC-09 | `searchByToken(null)`                          | Returns `null`                                              | [Implemented]  |
| EC-10 | Unknown department passed to call              | Returns `null`                                              | [Implemented]  |
| EC-11 | Unknown filter value passed to snapshot        | Returns an empty list (no department matches)               | [Implemented]  |
| EC-12 | Empty symptoms passed to analyzer              | Returns General + normal                                    | [Implemented]  |
| EC-13 | Internal newline in symptoms                   | Keyword scan may match nothing due to regex anchoring       | [Limitation]   |
| EC-14 | Plural/inflected symptom                       | May not match the singular keyword                          | [Limitation]   |
| EC-15 | Negated symptom (`no chest pain`)              | Still treated as a positive mention                         | [Limitation]   |
| EC-16 | Equal department scores                        | Winner depends on `HashMap` iteration order                 | [Limitation]   |
| EC-17 | Queue full after token allocation              | Token number is consumed but not issued to a stored patient | [Limitation]   |
| EC-18 | Registration clears fields but preview remains | Previous suggestion can stay visible until next key release | [Limitation]   |
| EC-19 | Very long symptom text                         | Regex work blocks the EDT; UI may feel unresponsive         | [Limitation]   |
| EC-20 | Selected table row                             | Custom renderer may hide selection styling                  | [Limitation]   |

### 22.1 Error-message strings

Exact user-facing strings:

- `"Please fill all fields!"`
- `"Please enter a valid numeric age (1 - 120)."` / title `"Invalid Age"`
- `"Queue is FULL!"`
- `"No patients waiting in " + dept`
- `"Token not found in active queues."`

The registration success dialog format is specified in §12.3.

---

## 23. Non-Functional Requirements

### 23.1 Performance

| ID     | Requirement                                                    | Current status                                          |
| ------ | -------------------------------------------------------------- | ------------------------------------------------------- |
| NFR-P1 | Queue operations must be constant time.                        | [Implemented] O(1)                                      |
| NFR-P2 | Active-token lookup should not scale linearly with queue size. | [Implemented] average O(1) HashMap                      |
| NFR-P3 | The UI should remain responsive for normal symptom lengths.    | [Implemented] for typical input; regex on EDT is a risk |
| NFR-P4 | Startup should be effectively instantaneous.                   | [Implemented] in-memory sample data                     |

### 23.2 Usability

- Single-window workflow with labelled fields and controls.
- Validation messages identify the problem.
- Emergency rows are colour-highlighted.
- **Gaps:** fixed window, no explicit title, no accessible descriptions, colour-only priority cue, stale preview.

### 23.3 Reliability

- Core queue operations handle empty/full states without exceptions.
- Input validation prevents malformed ages from reaching the manager.
- **Gaps:** no automated regression suite; no persistence; no crash recovery.

### 23.4 Portability

- Java 25 and Swing are the only platform requirements.
- NetBeans/Ant is the build path.
- No OS-specific file paths or native libraries in the application code.
- Documentation was produced on Windows; line endings may vary.

### 23.5 Maintainability

- Small codebase (five classes) with clear responsibilities.
- Custom data structure is readable and commented.
- **Gaps:** inconsistent class naming (`patient`), unused `peek`, hard-coded keywords/capacity/sample data, no tests, no configuration.

### 23.6 Security and privacy

- No network access, no credentials, no external storage.
- Patient data exists only in process memory.
- **Gap:** no access control. Anyone at the workstation can read the full queue and call patients.
- **Gap:** no audit trail. "Treated" count is not attributable to a user.
- **Gap:** no encryption at rest because there is no rest.

### 23.7 Accessibility

No accessibility conformance is claimed. Known concerns: fixed size, small text in places, colour-dependent emergency highlighting, and custom-painted labels.

### 23.8 Testability

- Pure queue and analyzer classes are easy to unit test.
- UI event handlers are private and tightly coupled to Swing dialogs, making UI automation harder.
- `test/` is empty; no JUnit dependency is declared.

---

## 24. Assumptions

| ID   | Assumption                                                     | Impact if false                                 |
| ---- | -------------------------------------------------------------- | ----------------------------------------------- |
| A-01 | One clinic, one workstation, one receptionist.                 | Concurrency and identity assumptions break.     |
| A-02 | Four departments are sufficient.                               | New departments need code changes.              |
| A-03 | 50 waiting patients per lane is an acceptable bound.           | Overflow refuses registrations.                 |
| A-04 | 10 minutes is a reasonable average consultation.               | Wait estimates become misleading.               |
| A-05 | Symptoms are entered in English.                               | Non-English text will not match keywords.       |
| A-06 | A keyword hit is an acceptable proxy for department relevance. | Misrouting is likely for atypical phrasing.     |
| A-07 | Emergency is a binary flag.                                    | No severity ordering within the emergency lane. |
| A-08 | Tokens are unique within a department per session.             | Lookup collisions would overwrite map entries.  |
| A-09 | The application is restarted between sessions.                 | No persistence; all state is lost on exit.      |
| A-10 | Users understand this is not a medical device.                 | Unsafe reliance on keyword output.              |

---

## 25. Constraints

| ID   | Constraint                                     | Source                             |
| ---- | ---------------------------------------------- | ---------------------------------- |
| C-01 | Java 25 source/target.                         | `nbproject/project.properties`     |
| C-02 | Java Swing desktop UI.                         | `HospitalDashboard extends JFrame` |
| C-03 | NetBeans Ant build; no Maven/Gradle.           | `build.xml`, `nbproject/`          |
| C-04 | No third-party runtime dependencies.           | Project metadata and JAR manifest  |
| C-05 | In-memory state only.                          | No persistence code exists         |
| C-06 | Fixed capacity of 50 per lane.                 | `QUEUE_CAPACITY`                   |
| C-07 | Fixed window 1080 × 680, non-resizable.        | `HospitalDashboard` constructor    |
| C-08 | Single `ClinicManager` instance per window.    | Field initialisation               |
| C-09 | No automated tests.                            | Empty `test/`                      |
| C-10 | Documentation cannot modify application files. | Project instruction for this pass  |

---

## 26. Limitations and Known Issues

This section is intentionally explicit. These are not hidden behind marketing language.

### 26.1 Triage limitations

| ID   | Limitation                                  | Impact                                                         |
| ---- | ------------------------------------------- | -------------------------------------------------------------- |
| L-01 | No machine learning, LLM, or API.           | "AI" is branding; the rule set is finite and literal.          |
| L-02 | Whole-word matching only.                   | Plurals and inflections miss (`headache` vs `headaches`).      |
| L-03 | No negation/context handling.               | "No bleeding" triggers the bleeding emergency phrase.          |
| L-04 | Internal newlines break the anchored regex. | Multi-line symptom notes may fall back to General/normal.      |
| L-05 | Equal scores depend on `HashMap` order.     | Department choice is not fully deterministic by specification. |
| L-06 | Keyword scores are not severity scores.     | A department can win on incidental word counts.                |
| L-07 | Overlapping keywords double-count evidence. | `shortness of breath` also matches `breath`.                   |
| L-08 | No medical validation.                      | Output must not be used for care decisions.                    |

### 26.2 Scheduling limitations

| ID   | Limitation                               | Impact                                                          |
| ---- | ---------------------------------------- | --------------------------------------------------------------- |
| L-09 | Capacity is fixed at 50 per lane.        | 400 active patients maximum; overflow refuses.                  |
| L-10 | Counter advances before full check.      | A rejected registration consumes a token number.                |
| L-11 | Wait estimates are static.               | They become stale immediately after new arrivals/calls.         |
| L-12 | Normal wait includes emergency patients. | The estimate may surprise users but matches the stated formula. |
| L-13 | No severity ranking inside emergency.    | Later emergency arrivals wait behind earlier emergencies.       |
| L-14 | No history or discharge list.            | Called patients disappear from active views and search.         |
| L-15 | Treated resets on restart.               | No cumulative reporting.                                        |

### 26.3 UI/engineering limitations

| ID   | Limitation                                                        | Impact                                                             |
| ---- | ----------------------------------------------------------------- | ------------------------------------------------------------------ |
| L-16 | Fixed, non-resizable window.                                      | Layout cannot adapt to large text or small screens.                |
| L-17 | No explicit window title.                                         | The OS title bar may show a default/class name.                    |
| L-18 | Live preview can be stale after registration.                     | Old suggestion remains until the next key release.                 |
| L-19 | Table renderer overrides selection colours.                       | Selected-row feedback is weakened.                                 |
| L-20 | Regex runs on the EDT.                                            | Large inputs can delay the UI.                                     |
| L-21 | No tests or CI.                                                   | Regressions are not automatically detected.                        |
| L-22 | No persistence, auth, audit, or export.                           | Unsuitable for real operations.                                    |
| L-23 | Hard-coded departments, capacity, consultation time, and samples. | Changes require edits and rebuilds.                                |
| L-24 | Class `patient` is lowercase.                                     | Inconsistent with Java naming conventions; preserved deliberately. |

### 26.4 Risk statement

CareFlow AI is **not** a medical device, triage protocol, or clinical decision-support system. It has no regulatory clearance, clinical validation, adverse-event handling, or human-factors testing. It must not be used to prioritise real patients.

---

## 27. Future Enhancements

Every item below is **[Future]** and unimplemented. Ordering is a proposal, not a commitment.

### 27.1 Priority 0 — correctness and testability

| ID   | Enhancement                                                                                                       | Rationale                                            |
| ---- | ----------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------- |
| F-01 | Add JUnit tests for queue wrap/full/empty, FIFO, routing, global priority, lookup removal, and triage boundaries. | Protects the core DSA claims.                        |
| F-02 | Precompile keyword patterns or use a combined matcher; normalise line breaks before matching.                     | Reduces regex cost and fixes multiline misses.       |
| F-03 | Reject overflow before incrementing the token counter.                                                            | Preserves token sequence integrity.                  |
| F-04 | Recompute wait estimates on queue changes, or rename them "wait at registration".                                 | Removes a misleading staleness.                      |
| F-05 | Fix stale preview after registration.                                                                             | Aligns the visible suggestion with the cleared form. |
| F-06 | Preserve table selection colours.                                                                                 | Restores expected Swing feedback.                    |

### 27.2 Priority 1 — product usability

| ID   | Enhancement                                                               | Rationale                                               |
| ---- | ------------------------------------------------------------------------- | ------------------------------------------------------- |
| F-07 | Add negation handling, stemming, and a curated synonym list.              | Improves rule quality without pretending to be a model. |
| F-08 | Make departments, capacity, consultation time, and keywords configurable. | Removes hard-coded assumptions.                         |
| F-09 | Add a resizable/accessible layout and a light theme.                      | Broadens usability.                                     |
| F-10 | Add patient name/ID search and an active/history split.                   | Supports real front-desk questions.                     |
| F-11 | Add a discharge/history view and CSV export.                              | Enables reporting while keeping privacy explicit.       |

### 27.3 Priority 2 — platform

| ID   | Enhancement                                               | Rationale                             |
| ---- | --------------------------------------------------------- | ------------------------------------- |
| F-12 | Persist to SQLite with a migration path from sample data. | Enables restart-safe operation.       |
| F-13 | Add authentication and role-based permissions.            | Needed before any shared deployment.  |
| F-14 | Add structured triage levels and an override workflow.    | Moves beyond binary emergency/normal. |
| F-15 | Add automated UI tests and CI packaging.                  | Improves release confidence.          |
| F-16 | Package with `jpackage`/`jlink`.                          | Simplifies distribution.              |

### 27.4 Speculative clinical features

| ID   | Enhancement                                                               | Caution                                                                   |
| ---- | ------------------------------------------------------------------------- | ------------------------------------------------------------------------- |
| F-17 | LLM/API-assisted triage with clinician review and deterministic fallback. | Requires privacy review, validation, monitoring, and regulatory analysis. |
| F-18 | Multilingual symptom capture and vocabulary.                              | Requires translation quality controls and clinical review.                |
| F-19 | Severity scoring using vitals and history.                                | Would be a clinical decision-support system with substantial obligations. |

**Explicit warning:** F-17–F-19 would change the risk class of the product. They must not be presented as current features.

---

## 28. Acceptance Criteria, Verification, and Glossary

### 28.1 As-built acceptance tests

These tests document current behaviour. Tests marked "manual" require the GUI; queue-level tests can be unit tests.

| ID    | Scenario                                                         | Expected current result                                                  | Method        |
| ----- | ---------------------------------------------------------------- | ------------------------------------------------------------------------ | ------------- |
| AT-01 | Launch application                                               | 3 sample patients; Total Waiting 3; Cardiology 1; Emergency 2; Treated 0 | Manual        |
| AT-02 | Register with any field empty                                    | `"Please fill all fields!"`; no queue change                             | Manual        |
| AT-03 | Register age `0`, `121`, or `abc`                                | Invalid-age dialog; no queue change                                      | Manual        |
| AT-04 | Register `fracture`                                              | Orthopedics, emergency, token `O-101` for first Orthopedics registration | Manual / unit |
| AT-05 | Analyze `mild fever and headache`                                | General, normal, score 2                                                 | Unit          |
| AT-06 | Analyze `severe chest pain and bp`                               | Cardiology, emergency, score 2                                           | Unit          |
| AT-07 | Analyze `headaches`                                              | No keyword match; General, normal                                        | Unit          |
| AT-08 | Analyze `no chest pain`                                          | Emergency true (negation ignored)                                        | Unit          |
| AT-09 | Analyze `chest\npain`                                            | Current regex may fail to match; falls back to General, normal           | Unit          |
| AT-10 | Enqueue 50 patients into one queue; enqueue a 51st               | `false`; no element written; size remains 50                             | Unit          |
| AT-11 | Dequeue from an empty queue                                      | `null`; size remains 0                                                   | Unit          |
| AT-12 | Enqueue around the array end, then snapshot                      | Logical order remains front-to-rear; no shifting                         | Unit          |
| AT-13 | Register normal C-101, normal C-102, emergency C-103             | Emergency lane C-103 is called before normal C-101                       | Manual / unit |
| AT-14 | `callNextGlobal` with emergency patients in multiple departments | Cardiology → Orthopedics → ENT → General emergency order                 | Unit          |
| AT-15 | Global call with all emergency lanes empty                       | Normal queues in the same fixed department order                         | Unit          |
| AT-16 | Search `c-101` with surrounding spaces                           | Found if active; case and whitespace normalised                          | Manual        |
| AT-17 | Call C-101, then search C-101                                    | `"Token not found in active queues."`                                    | Manual        |
| AT-18 | Register normal with one emergency and one normal ahead          | Estimate = `2 × 10 = 20` minutes                                         | Unit          |
| AT-19 | Overflow an emergency lane after a token allocation              | Registration fails; token number is already consumed                     | Unit          |
| AT-20 | Filter table to `ENT`                                            | Only ENT rows; emergency rows before normal rows; queue state unchanged  | Manual        |
| AT-21 | Change table filter, then call a different department            | Call target remains the `cmbCallDept` selection                          | Manual        |
| AT-22 | Register a patient successfully, inspect preview                 | Preview may remain stale until the next symptom key release              | Manual        |

### 28.2 Future acceptance criteria — not current

If §27 items are implemented, they should add tests for:

- multiline symptom matching;
- negation handling;
- deterministic tie-breaking;
- capacity check before token allocation;
- wait recalculation after every queue mutation;
- search history/discharge;
- persistence round-trips;
- accessibility and keyboard-only flows;
- authorisation boundaries.

None of these tests exist today.

### 28.3 Verification record

**Method:** static source inspection plus artifact inspection. The GUI was not launched because Java was not available on `PATH` in the documentation environment.

**Artifacts checked:**

- five Java source files;
- `HospitalDashboard.form`;
- `nbproject/project.properties`, `project.xml`, `build-impl.xml`;
- `build.xml`, `manifest.mf`;
- `dist/CareFlowAi.jar` manifest and contents;
- 11 PNG icons;
- empty `test/`.

**Verified facts:**

- Java source/target is **25**.
- Main class is `ui.HospitalDashboard`.
- Zero third-party runtime dependencies.
- Rule-based triage uses exactly 38 department keywords and 10 emergency phrases.
- Eight queues, capacity 50 each.
- Counters start at 100; first token is 101; prefixes are C/O/E/G.
- Emergency lanes are checked before normal lanes; global order is fixed.
- Wait formula is `patients ahead × 10`.
- Active lookup is a `HashMap`; called patients are removed.
- Sample startup state is 3 waiting / 1 Cardiology / 2 emergency / 0 treated.

**File-integrity check:**

- A SHA-256 baseline was captured for 21 application files before documentation work.
- The same 21 files were re-hashed after all documentation and animation work.
- Result: **21 of 21 hashes match; 0 application files changed.**
- New files are documentation-only: `README.md`, `PRD.md`, and five GIFs under `docs/assets/`.
- No Java source, `.form`, icon, build file, project metadata, configuration, or JAR was modified.

**Documentation assets:**

| Asset                            | Frames (approx.) |    Size | Purpose                              |
| -------------------------------- | ---------------: | ------: | ------------------------------------ |
| `docs/assets/header.gif`         |               60 | ~113 KB | Banner and feature summary           |
| `docs/assets/workflow.gif`       |               30 | ~359 KB | Registration-to-treatment storyboard |
| `docs/assets/priority.gif`       |               23 |  ~86 KB | Emergency-first lane behaviour       |
| `docs/assets/circular-queue.gif` |               42 | ~132 KB | Wrap-around and FIFO schematic       |
| `docs/assets/architecture.gif`   |               40 |  ~99 KB | Component request path               |

GIFs are explanatory diagrams, not screenshots. The circular-queue animation uses 8 slots for clarity; the application uses 50.

### 28.4 Glossary

| Term                 | Definition                                                                      |
| -------------------- | ------------------------------------------------------------------------------- |
| **Active patient**   | A patient currently in a queue and in the lookup map.                           |
| **Circular queue**   | A fixed-size array queue where `front` and `rear` wrap using modulo arithmetic. |
| **Department**       | One of Cardiology, Orthopedics, ENT, General.                                   |
| **Emergency lane**   | Per-department queue for patients whose text matched an emergency phrase.       |
| **Emergency phrase** | One of the 10 literal strings checked by `SymptomAnalyzer`.                     |
| **FIFO**             | First in, first out.                                                            |
| **Global call**      | `All(Priority)`: all emergency lanes, then all normal lanes.                    |
| **Lookup map**       | `HashMap` from uppercased token to active `patient`.                            |
| **Normal lane**      | Per-department queue for non-emergency patients.                                |
| **Treated**          | Session count of successful call actions.                                       |
| **Triage**           | In this project, keyword-based department suggestion plus an emergency flag.    |
| **Token**            | Department prefix + counter, e.g. `C-101`.                                      |

### 28.5 Document approval

This is an as-built academic document, not an approved clinical specification. Any change that adds clinical claims, persistence, or external services requires a new risk review and must not be treated as a documentation-only update.

---

**End of PRD.**
