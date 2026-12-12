<p align="center">
  <img src="docs/assets/header.gif" alt="CareFlow AI — rule-based triage, emergency-first queues, average O(1) token lookup" width="100%">
</p>

<p align="center">
  <img alt="Java 25" src="https://img.shields.io/badge/Java-25-ED8B00?style=flat-square&logo=openjdk&logoColor=white">
  <img alt="Java Swing" src="https://img.shields.io/badge/UI-Java%20Swing-0EA5E9?style=flat-square">
  <img alt="Zero runtime dependencies" src="https://img.shields.io/badge/dependencies-0-34D399?style=flat-square">
  <img alt="In-memory only" src="https://img.shields.io/badge/storage-in--memory-64748B?style=flat-square">
  <img alt="Academic DSA project" src="https://img.shields.io/badge/context-DSA%20course%20project-FBBF24?style=flat-square">
</p>

# CareFlow AI

CareFlow AI is a Java Swing desktop application for a small walk-in clinic. It registers patients, suggests a department from the symptoms text, issues a department token, and schedules patients through **eight custom circular queues** — one emergency queue and one normal queue for each of four departments.

The project demonstrates data structures rather than machine learning: the "AI" is a deterministic keyword analyzer built with `String.matches`, a `HashMap`, and a hand-written array-backed `CircularQueue`. There is no model, API call, database, CSV file, or network traffic.

## Project Information

### Academic Context

Course: Data Structures (CS-2105)  
Term: Fall 2026  
Instructor: Mr. Muhammad Saleem  
Semester: 3, Section C

### Project Team

1. Muhammad Huzaifa Faheem | 25F-CS-141
2. Adeel Hussain | 25F-CS-170
3. Muhammad Essa | 25F-CS-155
4. Raza Ali | 25F-CS-165
5. Hassan Jawaid | 25F-CS-132

## Data Structures Used

| Data Structure | How It Is Used in CareFlow AI |
|---|---|
| Custom Circular Queue | Eight queues, two per department, separating Emergency and Normal patients while preserving FIFO order within each lane. |
| Array | Provides fixed-capacity storage inside each Circular Queue. |
| HashMap | Maps departments to queues, patient tokens to active patient records, and departments to token counters. |
| ArrayList | Creates patient-list snapshots for displaying queue records in the JTable. |
| List | Stores department keywords and emergency phrases used by symptom analysis. |

Emergency priority is implemented through separate custom Circular Queues for Emergency and Normal patients. The project does not use Java's built-in `PriorityQueue`.

---

## Contents

- [Overview](#overview)
- [What is implemented](#what-is-implemented)
- [Patient journey](#patient-journey)
- [Triage logic](#triage-logic)
- [Scheduling and emergency priority](#scheduling-and-emergency-priority)
- [Data structures and complexity](#data-structures-and-complexity)
- [Architecture](#architecture)
- [Tech stack](#tech-stack)
- [Getting started](#getting-started)
- [Project structure](#project-structure)
- [Sample data](#sample-data)
- [Limitations and known issues](#limitations-and-known-issues)
- [Future scope](#future-scope)
- [Visual assets](#visual-assets)
- [Project Information](#project-information)
- [Verification notes](#verification-notes)

---

## Overview

A receptionist enters a patient's name, age, and free-text symptoms. `SymptomAnalyzer` lowercases and trims the text, scans ten emergency phrases, and scores the text against 38 department keywords. The highest-scoring department wins; if nothing matches, the result defaults to **General** and **normal priority**.

The patient is placed in the appropriate queue:

| Department | Emergency queue | Normal queue | Token prefix |
|---|---|---|---|
| Cardiology | `CircularQueue(50)` | `CircularQueue(50)` | `C` |
| Orthopedics | `CircularQueue(50)` | `CircularQueue(50)` | `O` |
| ENT | `CircularQueue(50)` | `CircularQueue(50)` | `E` |
| General | `CircularQueue(50)` | `CircularQueue(50)` | `G` |

A token such as `C-101` is `prefix + "-" + counter`, where each department counter starts at `100` and is shared by that department's emergency and normal queues. Emergency and normal are separate FIFO lanes; when a patient is called, the emergency lane is always checked first.

Everything lives in memory. Closing the application discards all patients, counters, and treated counts.

---

## What is implemented

| Capability | Behaviour | Status |
|---|---|---|
| Patient registration | Name, age, symptoms; numeric age restricted to 1–120 | Implemented |
| Keyword triage | 38 department keywords + 10 emergency phrases | Implemented |
| Live department preview | Re-runs on every symptom-field key release | Implemented |
| Token generation | Per-department counter starting at 101 | Implemented |
| Emergency priority | Separate emergency lane per department, checked first | Implemented |
| Custom circular queues | Array-backed, `front`/`rear`/`size`, capacity 50 | Implemented |
| Wait estimate | Patients ahead × 10 minutes, captured at registration | Implemented |
| Token search | `HashMap` lookup, active patients only | Implemented |
| Dashboard metrics | Total waiting, Cardiology waiting, emergency waiting, treated this session | Implemented |
| Queue table | Filter by All / department; emergency rows highlighted | Implemented |
| Call next | Per department or `All(Priority)` across departments | Implemented |
| Sample data | Three patients loaded at startup | Implemented |
| Persistence, users, history | None | Not implemented |
| Automated tests | `test/` is empty | Not implemented |

The UI is a fixed 1080 × 680, non-resizable `JFrame` with custom rounded panels, rounded labels, and a custom table renderer.

---

## Patient journey

<img src="docs/assets/workflow.gif" alt="Animated five-step patient journey: register, analyze, assign department, issue token, queue and serve" width="100%">

The animation follows one registration end to end. The checked-in application starts with three sample patients, so the screenshot-free example above is intentionally separate from startup state.

1. **Register** — name, age, and symptoms are required.
2. **Analyze** — emergency phrases are checked; department keywords are scored.
3. **Assign** — highest score wins; General is the fallback.
4. **Issue token** — the department counter increments and a token is created.
5. **Queue and serve** — the patient joins a FIFO lane; `Call Next` removes the emergency-lane front first.

```mermaid
flowchart TD
    A["Patient arrives"] --> B["Enter name, age, symptoms"]
    B --> C{"Required fields present<br/>and age 1-120?"}
    C -- "No" --> D["Show validation message"]
    D --> B
    C -- "Yes" --> E["SymptomAnalyzer.analyze(text)"]
    E --> F["Trim + lowercase"]
    F --> G["Scan 10 emergency phrases<br/>score 38 department keywords"]
    G --> H["TriageResult:<br/>department + emergency flag"]
    H --> I["Token = prefix + (counter + 1)"]
    I --> J["wait = patients ahead x 10"]
    J --> K{"Target queue full?"}
    K -- "Yes" --> L["Return null<br/>show 'Queue is FULL!'"]
    K -- "No" --> M{"isEmergency?"}
    M -- "Yes" --> N["Enqueue emergency queue"]
    M -- "No" --> O["Enqueue normal queue"]
    N --> P["Add token to lookup map"]
    O --> P
    P --> Q["Refresh table and stat cards"]
    Q --> R["Show token dialog"]
```

---

## Triage logic

`SymptomAnalyzer` is a rule engine, not a trained model.

### Department keywords (38 total)

| Department | Count | Keywords |
|---|---:|---|
| Cardiology | 9 | `chest`, `heart`, `heartbeat`, `palpitation`, `bp`, `blood pressure`, `breath`, `breathing`, `angina` |
| Orthopedics | 10 | `bone`, `fracture`, `joint`, `knee`, `back`, `backache`, `spine`, `sprain`, `shoulder`, `ankle` |
| ENT | 10 | `ear`, `throat`, `nose`, `sinus`, `hear`, `hearing`, `tonsil`, `voice`, `sore throat`, `earache` |
| General | 9 | `fever`, `flu`, `cold`, `cough`, `headache`, `weakness`, `vomiting`, `stomach`, `fatigue` |

### Emergency phrases (10 total)

`severe chest pain`, `chest pain`, `bleeding`, `unconscious`, `heart attack`, `shortness of breath`, `difficulty breathing`, `fracture`, `stroke`, `critical`

### Algorithm

```text
normalize  = input.trim().toLowerCase()
emergency  = any emergency phrase matches normalized
bestDept   = "General"
bestScore  = 0

for each department:
    score = number of that department's keywords that match
    if score > bestScore:
        bestScore = score
        bestDept  = department

return TriageResult(bestDept, emergency)
```

A score counts **distinct keywords**, not occurrences. For example, `severe chest pain and bp` gives Cardiology two points (`chest`, `bp`) and sets the emergency flag because `severe chest pain` and `chest pain` both match. The `isEmergency` flag is independent of department scoring, so a fracture is both Orthopedics and emergency.

### Matching semantics and consequences

The matcher is:

```java
text.matches(".*\\b" + Pattern.quote(keyword) + "\\b.*")
```

This produces several behaviours that matter in real use:

- **Whole-word only.** `headaches` does **not** match `headache`; `ears` does not match `ear`. Plurals and inflections are not handled.
- **No negation handling.** `no chest pain` still sets the emergency flag.
- **Substring phrases count.** `shortness of breath` also matches the Cardiology keyword `breath`. `chest pain` is not a department keyword, but `chest` is.
- **Internal line breaks can defeat the whole scan.** `String.matches` anchors the entire input and `.` does not match a newline, so a symptom entry containing an internal newline can prevent every keyword from matching. Trimming only removes leading/trailing whitespace.
- **Tie-breaking is not specified.** Iteration is over a `HashMap`, and a department replaces the current best only when its score is strictly greater. Equal scores therefore depend on hash iteration order; no explicit priority exists.
- **Score is not a severity score.** It is a keyword-count heuristic, not a clinical risk assessment.

---

## Scheduling and emergency priority

<img src="docs/assets/priority.gif" alt="Animated comparison of emergency and normal lanes: emergency patient arrives later but is called first" width="100%">

Each department owns two independent FIFO lanes:

```text
Cardiology:  emergency[C-...]   normal[C-...]
Orthopedics: emergency[O-...]   normal[O-...]
ENT:         emergency[E-...]   normal[E-...]
General:     emergency[G-...]   normal[G-...]
```

### Rules

- Enqueue at the rear; dequeue from the front.
- `callNextPatient(department)` checks that department's emergency queue first, then its normal queue.
- `callNextGlobal()` checks **all four emergency queues** in the order Cardiology → Orthopedics → ENT → General, then all four normal queues in the same order.
- **Important limitation:** because emergency queues are scanned in a fixed order, a continuously non-empty emergency queue in an earlier department (e.g., Cardiology) can delay emergency patients in later departments (e.g., Orthopedics, ENT, General). The design does not prevent emergency-lane starvation across departments.
- A queued patient is a FIFO position; there is no severity ranking inside the emergency lane.
- The table is ordered by department (Cardiology, Orthopedics, ENT, General); within a department, synchronous emergency patients appear before normal patients.
- The filter is a dropdown (`All`, `Cardiology`, `Orthopedics`, `ENT`, `General`). It filters the table; the table is **not sortable** by clicking headers.
- The `Call Next` dropdown offers `All(Priority)` plus the four departments.

### Wait estimates

At registration:

```text
emergency wait = emergencyQueue.size() * 10
normal wait    = (emergencyQueue.size() + normalQueue.size()) * 10
```

Both are in minutes and assume a 10-minute consultation. The estimate is **captured once**; later arrivals, calls, or emergency insertions do not recalculate it. A normal patient therefore waits behind the department's emergency lane as well as its normal lane. Emergency rows are displayed as `Immediate` in the table even though the registration dialog prints the numeric `Est. Wait` value.

### Tokens, search, and metrics

- Tokens use the first letter of the department: `C`, `O`, `E`, `G`.
- Each department has one counter shared by both lanes; counters start at 100, so the first token is `X-101`.
- `searchByToken` trims and uppercases the query, then performs a `HashMap` lookup. Only active patients are present; called patients are removed from the map. A token for a treated patient is reported as "not found in active queues."
- `Total Waiting` is the size of the active-patient lookup map.
- `Cardiology` is the waiting count for Cardiology only (emergency + normal).
- `Emergency` is the sum of all four emergency queues.
- `Treated` increments only after a successful call; it resets when the application restarts and does not count sample patients until they are called.

### Sample startup state

`loadSampleData()` registers three patients in this order:

| Order | Patient | Age | Symptoms | Result | Token | Lane |
|---:|---|---:|---|---|---|---|
| 1 | Bilal Raza | 34 | `fracture` | Orthopedics, emergency | `O-101` | Orthopedics emergency |
| 2 | Sarah Ahmed | 29 | `mild fever and headache` | General, normal | `G-101` | General normal |
| 3 | Ali Khan | 45 | `severe chest pain and bp` | Cardiology, emergency | `C-101` | Cardiology emergency |

Startup metrics: **3 waiting**, **1 Cardiology**, **2 emergency**, **0 treated**.

---

## Data structures and complexity

### Custom circular queue

<img src="docs/assets/circular-queue.gif" alt="Animated circular queue with front and rear pointers wrapping around an eight-slot schematic array" width="100%">

`dsa.CircularQueue` stores `patient` references in a fixed array and tracks `front`, `rear`, and `size`. The animation uses **eight slots for legibility**; the application constructs every queue with capacity **50**.

```java
public boolean enqueue(patient patient) {
    if (isFull()) return false;
    rear = (rear + 1) % capacity;
    queue[rear] = patient;
    size++;
    return true;
}

public patient dequeue() {
    if (isEmpty()) return null;
    patient removed = queue[front];
    queue[front] = null;
    front = (front + 1) % capacity;
    size--;
    return removed;
}
```

Why a circular queue here:

- Dequeue advances `front` instead of shifting every element, so it stays O(1).
- The array is bounded: eight queues × 50 slots = 400 patient references.
- `size` disambiguates full from empty; `front == rear` is a valid one-element state.
- `getAllPatients()` walks `size` entries from `front`, which preserves FIFO order in the table.

When full, `enqueue` returns `false`. `ClinicManager.registerPatient` then returns `null`, and the UI shows "Queue is FULL!". One sharp edge: **the department counter increments before the enqueue attempt**, so an overflow registration consumes a token number even though no patient is stored.

### Token lookup

`ClinicManager` keeps `Map<String, patient> patientLookupMap`, populated after a successful enqueue and cleared on dequeue. The map key is the uppercased token.

### Complexity

Let `n` be the number of active patients, `K = 48` the total keyword count, `T` the symptoms-text length, `L` the token length, and `D = 4` the number of departments. Queue capacity is fixed at 50 and does not grow.

| Operation | Where | Average | Worst / notes |
|---|---|---|---|
| Enqueue | `CircularQueue.enqueue` | O(1) | O(1); returns false when full |
| Dequeue | `CircularQueue.dequeue` | O(1) | O(1); returns null when empty |
| Peek | `CircularQueue.peek` | O(1) | Implemented but unused by the UI |
| Logical snapshot | `CircularQueue.getAllPatients` | O(n) | Copies n references |
| Triage | `SymptomAnalyzer.analyze` | O(K·T) typical | Regex compilation and backtracking; multiline input can fail to match |
| Register | `ClinicManager.registerPatient` | O(K·T + 1) typical | HashMap worst case O(log n) for tree bins |
| Call one department | `ClinicManager.callNextPatient` | O(1) | One queue check, dequeue, map remove |
| Call global | `ClinicManager.callNextGlobal` | O(D) = O(4) | Up to 8 emptiness checks |
| Token search | `ClinicManager.searchByToken` | O(L) + O(1) | Trim/uppercase dominate; map lookup average O(1) |
| Queue snapshot | `ClinicManager.getQueueSnapshot` | O(n + D) | Iterates four departments, appends every active row |
| Refresh dashboard | `HospitalDashboard.refreshDashboard` | O(n + D) | Rebuilds all table rows, then updates four labels |
| Emergency count | `ClinicManager.getEmergencyWaitingCount` | O(D) = O(4) | Sums four queue sizes |
| Department count | `ClinicManager.getDepartmentWaitingCount` | O(1) | Two `getSize()` calls |
| Total waiting | `ClinicManager.getTotalWaitingCount` | O(1) | `HashMap.size()` |
| Space | all queues + lookup | O(D·C + n) | C = 50, so 400 queue slots plus up to n map entries |

**Regex caveat.** `SymptomAnalyzer.analyze` performs up to 10 emergency phrase checks (stopping at the first match) and up to 38 department keyword checks — a total of up to 48 keyword comparisons. Each `matchesWord` call compiles a new `Pattern` through `String.matches`, which anchors the full input and does not match newlines. The usual cost is proportional to keyword count × input length, but backtracking, pattern compilation, and the `.*` wrappers mean the practical worst case depends on the Java regex engine and the input, especially with multiline symptoms. This is not a linear-time text search. A production version would normalise line breaks and precompile or combine patterns.

| Check type | Count | Behaviour |
|---|---|---|
| Emergency phrases | up to 10 | Stop at first match; whole-word only, no negation |
| Department keywords | up to 38 | Score distinct keywords; equal scores depend on `HashMap` order |
| Total comparisons | up to 48 | May terminate early; no guarantee of all 48 executing |

**HashMap caveat.** Average O(1) assumes a reasonable hash distribution. Under heavy collisions, Java's `HashMap` can treeify bins, giving O(log n) operations for comparable keys. In this application keys are short token strings with low collision risk.

---

## Architecture

```mermaid
flowchart TB
    subgraph UI["Swing presentation - ui.HospitalDashboard"]
        direction LR
        REG["Registration form"]
        TBL["Queue table + filter"]
        ACT["Call next / search"]
        KPI["Stat cards"]
    end

    CM["dsa.ClinicManager<br/>in-memory coordinator"]
    SA["ai.SymptomAnalyzer<br/>38 department keywords<br/>10 emergency phrases"]

    subgraph Q["8 circular queues - capacity 50 each"]
        direction LR
        EQ["Emergency: C / O / E / G"]
        NQ["Normal: C / O / E / G"]
    end

    HM["HashMap<br/>active token -> patient"]
    PT["model.patient<br/>token, name, age, symptoms<br/>department, priority, wait"]

    REG -->|"register(name, age, symptoms)"| CM
    ACT -->|"callNextPatient / callNextGlobal"| CM
    ACT -->|"searchByToken"| CM
    CM -->|"analyze / previewTriage"| SA
    SA -->|"TriageResult"| CM
    CM -->|"enqueue / dequeue"| EQ
    CM -->|"enqueue / dequeue"| NQ
    CM -->|"put / get / remove"| HM
    EQ --- PT
    NQ --- PT
    HM --- PT
    CM -->|"snapshot + counts"| TBL
    CM -->|"counts"| KPI
```

<img src="docs/assets/architecture.gif" alt="Animated request path through the Swing UI, ClinicManager, SymptomAnalyzer, circular queues, and HashMap" width="100%">

The application is a single JVM process with one `JFrame`. `ClinicManager` is created as a field on the frame, loads sample data in the constructor, and owns all mutable state. The UI is the only caller; there are no background workers. "Refresh" is a synchronous rebuild of the table model and labels on the Swing event dispatch thread.

There is no persistence layer, no repository abstraction, no service boundary, and no network client. Those are deliberate omissions for this academic scope, not hidden features.

---

## Tech stack

| Layer | Choice |
|---|---|
| Language | Java 25 (`javac.source=25`, `javac.target=25`) |
| UI toolkit | Java Swing (`JFrame`, `JTable`, `DefaultTableModel`, custom painting) |
| Build | NetBeans Ant project (`build.xml` + `nbproject/build-impl.xml`) |
| Runtime dependencies | None |
| Data structures | Custom array-backed circular queue, `HashMap`, `ArrayList` |
| Persistence | None |
| Automated tests | None (`test/` is empty) |
| Icons | 11 PNGs under `src/icons/` |
| Entry point | `ui.HospitalDashboard` |

The prebuilt `dist/CareFlowAi.jar` manifest reports `Main-Class: ui.HospitalDashboard`, `Created-By: 25.0.2+10-LTS`, and an empty `Class-Path`.

---

## Getting started

### Prerequisites

- **JDK 25** (the project explicitly targets Java 25; older JDKs will reject the source/target level).
- Optional: NetBeans with Ant support, or a standalone Ant installation, if you want to rebuild.

No database, server, API key, or third-party library is required.

### Run the prebuilt JAR

From the project root:

```bash
java -version        # confirm a 25.x runtime
java -jar dist/CareFlowAi.jar
```

### Build and run with Ant

```bash
ant -f build.xml clean jar
ant -f build.xml run
```

`ant -f build.xml run` alone builds what it needs. NetBeans users can open the project and press **Run**; the project metadata already selects `ui.HospitalDashboard` as the main class.

### First-use checklist

1. Confirm the dashboard shows the three sample patients and **Total Waiting: 3**.
2. Register a new patient; the dialog reports token, department, priority, and estimated wait.
3. Change the table filter and press `Call Next Patient` for a department.
4. Use `All(Priority)` to confirm emergency queues are drained before normal queues.
5. Search for an active token, then call that patient and search again — the token should no longer be found.

> The documentation environment did not have Java on `PATH`, so the GUI was **not launched** during this documentation pass. Behaviour was verified by source inspection; the commands above follow the checked-in build metadata and JAR manifest.

---

## Project structure

```text
CareFlowAi/
├── build.xml                     # NetBeans Ant entry point
├── manifest.mf                   # manifest template
├── nbproject/                    # NetBeans project metadata
│   ├── build-impl.xml
│   ├── project.properties        # Java 25, main class, dist jar
│   └── project.xml
├── src/
│   ├── ai/
│   │   └── SymptomAnalyzer.java  # keyword rules + TriageResult
│   ├── dsa/
│   │   ├── CircularQueue.java    # array-backed FIFO queue
│   │   └── ClinicManager.java    # queues, counters, lookup, stats
│   ├── model/
│   │   └── patient.java          # lowercase class name (existing)
│   ├── ui/
│   │   ├── HospitalDashboard.java
│   │   └── HospitalDashboard.form
│   └── icons/                    # 11 PNG assets used by the UI
├── test/                         # empty
├── dist/
│   ├── CareFlowAi.jar            # prebuilt executable JAR
│   └── README.TXT                # NetBeans template
├── docs/
│   └── assets/                   # five original animated diagrams
│       ├── header.gif
│       ├── workflow.gif
│       ├── priority.gif
│       ├── circular-queue.gif
│       └── architecture.gif
├── README.md
└── PRD.md
```

`patient` is intentionally lowercase in the existing source. The documentation preserves that name rather than pretending it is `Patient`.

---

## Sample data

The table below is the exact startup state produced by `loadSampleData()`:

```text
Bilal Raza   / 34 / "fracture"                  -> O-101 / Orthopedics / EMERGENCY
Sarah Ahmed  / 29 / "mild fever and headache"   -> G-101 / General     / NORMAL
Ali Khan     / 45 / "severe chest pain and bp"  -> C-101 / Cardiology  / EMERGENCY
```

Why these results:

- `fracture` is both an Orthopedics keyword and an emergency phrase.
- `fever` + `headache` give General a score of 2; neither is an emergency phrase.
- `chest` + `bp` give Cardiology a score of 2; `severe chest pain` and `chest pain` set the emergency flag.

Sample patients count as waiting, not treated. The startup `Treated` value is 0.

---

## Limitations and known issues

These are properties of the current implementation, not roadmap items disguised as features.

### Triage

- **Not AI in the machine-learning sense.** No model, inference engine, external API, or learning component exists.
- **Keyword brittleness.** Whole-word matching misses plurals and morphological variants (`headache` vs `headaches`, `ear` vs `ears`).
- **No negation or context.** `no bleeding`, `denies chest pain`, and `without fever` are treated like positive mentions.
- **Overlapping keywords inflate evidence.** `shortness of breath` also matches `breath`; both emergency phrases and department keywords may hit the same phrase.
- **Multiline input can silently skip matching.** Internal newlines break the anchored `.*` regex. A symptom note pasted across lines may fall back to General/normal.
- **Ties depend on `HashMap` iteration order.** Equal department scores have no documented, deterministic priority.
- **Scores are counts, not severity.** The highest keyword count wins even if another department's single keyword is more clinically relevant.

### Scheduling

- **Capacity is hard-capped at 50 per lane.** Eight lanes = 400 active patients; overflow returns `null`.
- **Overflow consumes a token number.** The counter increments before the full check.
- **Wait estimates are stale by design.** They are computed once at registration and never recalculated after calls or new arrivals.
- **Normal estimates include emergency patients**, but emergency estimates include only the emergency lane.
- **No appointment scheduling, no consultation rooms, no clinician assignment.** The model is strictly one queue per department/lane.
- **No history or discharge list.** A called patient disappears from active state and from token search.
- **`Treated` resets on restart** and is a session counter, not a persisted record.
- **The emergency flag is binary.** There is no triage level between normal and emergency.

### UI and platform

- **Fixed 1080 × 680, non-resizable window.** There is no responsive layout or scroll fallback for unusually long names/symptoms.
- **No explicit window title is set** in `HospitalDashboard`.
- **The live preview can go stale.** After a successful registration the fields are cleared, but `updateLiveAiPreview()` is not called, so the previous suggestion can remain until the next key release.
- **Selection colours are overridden.** The table renderer repaints emergency/normal backgrounds and does not preserve the normal selection styling.
- **Regex work runs on the Swing event thread.** Extremely large symptom text can delay the UI.
- **No accessibility pass** (keyboard order, screen-reader labels, colour-independent priority cues) is documented or tested.
- **No screenshots are checked in**, so this documentation does not fabricate a UI capture.

### Engineering

- **No automated tests.** `test/` is empty; there is no JUnit configuration or CI.
- **No persistence, export, audit log, authentication, or authorization.**
- **No configuration surface.** Departments, capacity, consultation time, and sample data are hard-coded.
- **Class naming is inconsistent** (`patient` is lowercase) and several fields could be `final`; these are existing code-style issues.

---

## Future scope

The following are proposals. None are implemented in the current code.

### Near term

- Add JUnit tests for triage boundaries, queue wrap-around, overflow, FIFO order, global priority, and lookup removal.
- Precompile keyword patterns or build a single combined matcher; normalize multiline input before matching.
- Add negation handling, simple stemming/synonyms, and a configurable keyword file.
- Recalculate wait estimates on every queue change, or label them explicitly as "at registration".
- Reject overflow registrations before incrementing the token counter.
- Fix the stale preview after registration and preserve table selection colours.

### Product extensions

- Persist patients and visit history in SQLite; add discharge and audit views.
- Add configurable departments, capacities, consultation duration, and triage levels.
- Support CSV import/export for reporting, with explicit privacy safeguards.
- Add role-based access for reception, triage, and clinician workflows.
- Offer a named-patient or token search history instead of active-only lookup.
- Provide a resizable/accessible layout and a light theme.

### Advanced (explicitly speculative)

- Replace keyword rules with a locally hosted or API-backed language model, gated behind clinician review and a clear fallback to deterministic rules.
- Add multilingual symptom capture and a curated medical vocabulary.
- Package with `jpackage`/`jlink` and add automated UI tests.
- Introduce structured triage scores with auditable explanations.

These items would change the product's risk profile. Medical decision support would require validation, regulatory review, and human oversight; none of that is present in this academic prototype.

---

## Visual assets

All five animations are **original explanatory diagrams**, generated for this documentation from the verified source behaviour. They are not screenshots and do not depict the actual Swing chrome.

| Asset | Purpose | Notes |
|---|---|---|
| [`header.gif`](docs/assets/header.gif) | Project banner | Typing effect, feature pills, sample tokens |
| [`workflow.gif`](docs/assets/workflow.gif) | Registration to treatment | Uses the Ali Khan example; startup sample data differs |
| [`priority.gif`](docs/assets/priority.gif) | Emergency vs normal lanes | Shows C-103 overtaking earlier normal patients |
| [`circular-queue.gif`](docs/assets/circular-queue.gif) | Wrap-around and FIFO | 8-slot schematic; the application uses 50 |
| [`architecture.gif`](docs/assets/architecture.gif) | Request path | UI → manager → analyzer/queues/map |

Design system: dark navy canvas, slate panels, blue for neutral actions, red for emergency, green for normal/completed, amber for pointers. Typography uses Segoe UI and Consolas. GIFs use a shared palette per file and are kept under ~360 KB each.

---

## Academic context and credits

CareFlow AI is an academic Data Structures and Algorithms project. Its purpose is to demonstrate:

- a hand-written **circular queue** with constant-time enqueue/dequeue and modular wrap-around;
- **FIFO** scheduling with a separate emergency-priority lane;
- **`HashMap`**-based active-record lookup;
- **`ArrayList`** snapshots for table rendering;
- keyword-based rule evaluation and a simple scoring loop;
- a desktop UI built with Java Swing and NetBeans.

Source headers credit `@author huzai`. The project uses the standard NetBeans Ant structure and Java 25. The icons under `src/icons/` are pre-existing project assets; their original provenance is not documented in the repository. No third-party Java libraries are declared.

Documentation and animations were created as a separate, non-functional addition. The application source, `.form` file, icons, build metadata, and prebuilt JAR were not modified.

---

## Verification notes

- **Source-first documentation.** All technical claims were checked against `src/ai/SymptomAnalyzer.java`, `src/dsa/CircularQueue.java`, `src/dsa/ClinicManager.java`, `src/model/patient.java`, `src/ui/HospitalDashboard.java`, `nbproject/project.properties`, `build.xml`, `manifest.mf`, and the JAR manifest.
- **No runtime claim.** The GUI was not executed in the documentation environment because Java was unavailable on `PATH`. Build/run commands are derived from the checked-in NetBeans metadata.
- **No fabricated screenshots.** Where visual explanation was useful, original GIFs were generated; they are clearly labelled as diagrams.
- **Documentation-only change.** Application file hashes were captured before and after this work; see `PRD.md` §28 for the traceability record.
- **`@author huzai`** is a source-level annotation on individual files; it does not represent the complete project team.

For the full requirement set, edge cases, acceptance criteria, and proposed roadmap, see [`PRD.md`](PRD.md).
