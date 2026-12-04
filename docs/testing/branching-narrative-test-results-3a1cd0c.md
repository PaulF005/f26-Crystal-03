# Branching Narrative — Initial System Testing Results

**Project:** Knowledge Is Power (KIP)  
**Test date:** December 4, 2026  
**Tester:** Rachel Thomas  
**Baseline commit:** `3a1cd0c`  
**Integration PR:** #49 — Branching Narrative Integration  
**Test branch:** `docs/branching-narrative-testing`  
**Status:** Initial testing — further investigation pending

## 1. Objective

Verify the functionality of the Branching Narrative game following its integration into the main branch. Testing focused on narrative progression, answer evaluation, terminal outcomes, database persistence, performance calculations, dashboard integration, and Fact or Fiction regression testing.

## 2. Test Environment

- Spring Boot development profile
- Angular frontend
- Docker-hosted MySQL database
- Database: `kip`
- Test account: `admin`
- User profile ID: `1501`
- Existing database retained to evaluate integration with previously recorded gameplay

## 3. Database Baseline

Prior to gameplay, the database contained the following Branching Narrative data:

| Attribute | Value |
|---|---|
| Game ID | 11 |
| Scenario ID | 31001 |
| Scenario | Paul's Highway Merge |
| Topic ID | 104 |
| Topic | Virginia Driving Law |
| Starting stage | 32001 |
| Available stages | 2 |
| Available answers | 4 |
| Existing game sessions | 0 |
| Existing game progress records | 0 |

## 4. Narrative Path Testing

All three available narrative paths were exercised twice.

| Session ID | Selected Answer IDs | Expected Resolution | Accuracy |
|---|---|---|---|
| 1504 | 34001 → 34004 | Negative | 50% |
| 1505 | 34001 → 34003 | Positive | 100% |
| 1507 | 34001 → 34003 | Positive | 100% |
| 1508 | 34002 | Negative | 0% |
| 1509 | 34001 → 34004 | Negative | 50% |
| 1510 | 34002 | Negative | 0% |

Database records confirmed that the selected answers, stage transitions, and correctness values matched the expected narrative relationships.

**Result:** PASS — all available narrative paths exercised and verified through persisted stage attempts.

## 5. Database Persistence

| Metric | Expected | Actual | Result |
|---|---|---|---|
| Sessions reflected in game progress | 6 | 6 | PASS |
| Stage attempts | 10 | 10 | PASS |
| Correct decisions | 6 | 6 | PASS |
| Incorrect decisions | 4 | 4 | PASS |
| Average session performance | 50% | 50% | PASS |
| Independent game progress record | Present | Present | PASS |

The Branching Narrative game progress record was created with ID `1502` and correctly associated with game ID `11` and user profile ID `1501`.

### Performance Calculation

The recorded performance is consistent with the arithmetic mean of individual session scores:

(50% + 100% + 100% + 0% + 50% + 0%) / 6 = 50%

This matches the stored performance value of `0.5`.

## 6. Positive Terminal Resolution

The positive narrative completion screen displayed:

- Story succeeded!
- Paul checks that the lane is clear and merges safely.
- Your results were saved successfully.
- View Progress button
- Play Again button

The displayed outcome text matched the database value associated with answer ID `34003`.

**Result:** PASS — positive terminal resolution and save confirmation displayed correctly.

## 7. Dashboard Integration

Following the first Branching Narrative session:

- The Games Played counter displayed four completed games, consistent with three previous Fact or Fiction sessions and one Branching Narrative session.
- Branching Narrative appeared under Recent Activity.
- Virginia Driving Law appeared as the strongest topic.

The dashboard displayed an average performance of 47%. The precise aggregation and rounding behavior requires further investigation.

## 8. Fact or Fiction Regression Testing

One additional Fact or Fiction session was completed with 100% accuracy following Branching Narrative integration.

| Metric | Before | After |
|---|---|---|
| Sessions played | 3 | 4 |
| Average performance | 46.67% | 60% |

The updated performance was consistent with the expected cumulative session average.

Fact or Fiction and Branching Narrative maintained separate game progress records.

**Result:** PASS — basic Fact or Fiction gameplay and progress persistence remain functional.

## 9. Observed Discrepancy

### BN-BUG-001 — Branching Narrative History Not Displayed on Games Page

**Status:** Under investigation  
**Suggested severity:** Medium

**Expected behavior:**

The Choose the Outcome game card should display the user's recorded Branching Narrative gameplay history and performance.

**Observed behavior:**

The game card displayed:

- History: Never played
- Experience: No performance recorded

This occurred despite previously verified Branching Narrative session and progress records.

The Fact or Fiction card correctly displayed its updated gameplay history and performance.

**Additional evidence:**

Subsequent database verification confirmed six Branching Narrative sessions reflected in game progress and an average performance of 50%.

**Root cause:** Not established.

Further testing is required to determine whether the discrepancy originates from frontend state, game mapping, API response handling, or another integration component.

## 10. Legal Source System

Application startup logs confirmed that the legal source checker successfully retrieved the Virginia Driver's Manual and saved its initial fingerprint.

- Source ID: 4
- HTTP response: 200 OK
- Status: FIRST_CHECK
- Reported error: None

This provides evidence of successful initial source retrieval and fingerprint creation. Branching Narrative-specific source associations and source presentation during gameplay remain unverified.

## 11. Test Summary

| Test | Result |
|---|---|
| Application startup | PASS |
| Positive narrative path | PASS |
| Immediate negative path — database verification | PASS |
| Delayed negative path — database verification | PASS |
| Stage transitions | PASS |
| Answer evaluation | PASS |
| Stage attempt persistence | PASS |
| Initial completed session persistence | PASS |
| Game progress persistence | PASS |
| Cumulative performance | PASS |
| Repeated gameplay | PASS |
| Positive resolution UI | PASS |
| Dashboard recent activity | PASS |
| Fact or Fiction regression | PASS |
| Initial legal source fingerprint check | PASS |
| Branching Narrative game card history | INVESTIGATE |
| Dashboard performance aggregation | INVESTIGATE |
| Negative terminal resolution UI | PENDING |
| Completion timestamps for remaining sessions | PENDING |
| Early exit handling | PENDING |
| Standard user testing | PENDING |
| Narrative legal source display | PENDING |
| Adaptive difficulty | LIMITED COVERAGE |
| Scenario curation | LIMITED COVERAGE |

## 12. Limitations

The current database contains one Branching Narrative scenario with two stages. Although all available narrative paths were exercised, this does not establish comprehensive coverage of the entire game engine.

Additional scenario data is required to comprehensively evaluate scenario curation, adaptive difficulty, topic selection, and more complex narrative structures.

## 13. Initial Conclusion

Initial testing indicates that the core Branching Narrative gameplay and persistence functionality are operating as expected for the available scenario.

All three available narrative paths were exercised twice, with persisted stage attempts and performance values matching expected results.

Basic Fact or Fiction regression testing also passed.

The primary outstanding concern is the discrepancy between persisted Branching Narrative progress and the gameplay history displayed on the Games page. Further investigation is required before determining the root cause.

These findings represent an initial system testing assessment rather than final acceptance of the integration.