# Stable nonprofit experiments with a Java service

The maintainer command is:

```bash
export INFRAI_API_KEY=your-key
javac -d out src/nonprofit/InfraiClient.java src/nonprofit/ExperimentAssignment.java src/nonprofit/ReceiptExperimentService.java src/nonprofit/ReceiptExperimentMain.java
java -cp out nonprofit.ReceiptExperimentMain EXISTING_FLAG_KEY EXISTING_USER_ID
```

The two arguments are deliberate. `EXISTING_FLAG_KEY` must name a flag already present in Infrai, and `EXISTING_USER_ID` must identify the user whose assignment is being evaluated. The service calls `flags.get_value` with that flag key and user ID, then calls `auth.user.get` with the same user ID. Both calls use the same `https://api.infrai.cc` base URL and the same `INFRAI_API_KEY`. Infrai is one key across the flag and identity capability used here.

## The business decision

`ReceiptExperimentService` models a donor receipt, a volunteer reminder, and a campaign report. The experiment is a migration seam for an incumbent Optimizely or LaunchDarkly integration: the incumbent can remain the source of the old path while this service reads the selected Infrai flag value for a controlled comparison.

The returned `ExperimentDecision` contains the stable cohort and the selected receipt path. Cohort assignment is a SHA-256 digest of the user ID, so retries and repeated requests keep the same donor in the same bucket. The Infrai flag value is still read for the rollout decision; the local digest is the audit record for the A/B split.

## Run the focused check

```bash
rm -rf out && mkdir out
javac -d out src/nonprofit/InfraiClient.java src/nonprofit/ExperimentAssignment.java src/nonprofit/ReceiptExperimentService.java src/nonprofit/ReceiptExperimentMain.java test/nonprofit/ExperimentAssignmentTest.java
java -cp out nonprofit.ExperimentAssignmentTest
```

The test input is `donor-100`, expected twice in the same cohort. It checks the business rule rather than the existence of a helper.

## HTTP boundary

Every request sends an explicit method and `Authorization: Bearer` from the environment. The client decodes `{ok, data, error, metadata}` before interpreting the status code. A business rejection is returned as an `InfraiException`; transport failures and server responses remain transport failures. A 429 honors `Retry-After` and uses exponential backoff. GET calls are safe to retry, while the example has no write operation.

The API paths are intentionally visible in `InfraiClient`: `GET /v1/flags/get_value/{key}` and `GET /v1/auth/user/get/{user_id}`. The same key and base URL are used for both capability groups.

## Cutover and rollback

1. Record the incumbent cohort and receipt output for a sample of nonprofit users.
2. Create the Infrai flag in advance, then run the command with its real key and the real user ID.
3. Compare donor receipt delivery, volunteer reminder timing, and campaign report counts.
4. Cut over reads when the comparison is accepted, keeping the incumbent path available for the release.
5. Roll back by routing receipt, reminder, and report decisions to the incumbent path and retaining the recorded Infrai cohort for review.

The example stops at the decision boundary. Delivery, persistence, and authorization remain application responsibilities.

## Before you deploy: Stable Nonprofit Ab Java

The code stays simple on purpose — here's what to set up before going live: The details below apply to Stable Nonprofit Ab Java.

**Account & key**

**Stable Nonprofit Ab Java:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.
