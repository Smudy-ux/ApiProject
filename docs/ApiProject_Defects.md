# ApiProject - Defect Log (DEF-001 to DEF-010)

Source: https://github.com/Smudy-ux/ApiProject/issues · All 10 issues open · Compiled 30 Nov 2026

## Summary

| ID | Title | Severity | Priority | Status | GitHub |
|---|---|---|---|---|---|
| DEF-001 | POST and PUT /api/Spartans ignore courseId and require a course object | High | High | Reproducible: Always | [#7](https://github.com/Smudy-ux/ApiProject/issues/7) |
| DEF-002 | POST /api/Spartans returns 500 even when the spartan is created | High | High | Reproducible: Always | [#5](https://github.com/Smudy-ux/ApiProject/issues/5) |
| DEF-003 | Creating or updating a spartan inserts a duplicate course | High | Medium | Reproducible: Always | [#11](https://github.com/Smudy-ux/ApiProject/issues/11) |
| DEF-004 | Sending an existing course id returns 500 but still saves the spartan | High | Medium | Reproducible: Always | [#12](https://github.com/Smudy-ux/ApiProject/issues/12) |
| DEF-005 | GET by id returns 204 instead of 404 for records that don't exist | Medium | Medium | Reproducible: Always | [#13](https://github.com/Smudy-ux/ApiProject/issues/13) |
| DEF-006 | Name rule (6-50 characters) rejects real names and most of the existing data | Medium | Low | Needs clarification | [#14](https://github.com/Smudy-ux/ApiProject/issues/14) |
| DEF-007 | Existing stream "Data" breaks the stream name length rule | Low | Low | Reproducible: Always | [#15](https://github.com/Smudy-ux/ApiProject/issues/15) |
| DEF-008 | The same spartan can be created more than once | Low | Low | Needs clarification | [#16](https://github.com/Smudy-ux/ApiProject/issues/16) |
| DEF-009 | Courses endpoints don't require a token | Medium | Medium | Needs clarification | [#17](https://github.com/Smudy-ux/ApiProject/issues/17) |
| DEF-010 | Swagger only documents 200 responses | Low | Low | Reproducible: Always | [#18](https://github.com/Smudy-ux/ApiProject/issues/18) |

---

## DEF-001: POST and PUT /api/Spartans ignore courseId and require a course object
GitHub [#7](https://github.com/Smudy-ux/ApiProject/issues/7)

**Severity:** High · **Priority:** High · **Reproducible:** Always

Swagger says you link a spartan to a course with `courseId`, but the API ignores it and asks for a full `course` object instead. So you can't create or update a spartan the way the docs describe.

**Steps**
1. POST `/api/Spartans` with valid details and `"courseId": 2`

**Expected:** spartan is created and linked to course 2
**Actual:** 400 - "The Course field is required."

Same thing happens on PUT, and `courseId: 999` is never checked.

**Screenshot:**

![DEF-001](https://github.com/user-attachments/assets/79bd2bc1-a264-4b1a-81dd-3eb62bfc8dc3)

---

## DEF-002: POST /api/Spartans returns 500 even when the spartan is created
GitHub [#5](https://github.com/Smudy-ux/ApiProject/issues/5)

**Severity:** High · **Priority:** High · **Reproducible:** Always

The spartan gets saved, but the API returns a 500 with an empty body, so the client thinks it failed.

**Steps**
1. POST a valid spartan (using a course object, the DEF-001 workaround)
2. GET `/api/Spartans`

**Expected:** 200 with the new spartan
**Actual:** 500 ("No route matches the supplied values"), but the spartan is in the list

**Screenshot:**

![DEF-002](https://github.com/user-attachments/assets/f71530e1-5013-457e-88ee-c682b82685c4)

---

## DEF-003: Creating or updating a spartan inserts a duplicate course
GitHub [#11](https://github.com/Smudy-ux/ApiProject/issues/11)

**Severity:** High · **Priority:** Medium · **Reproducible:** Always

When you send a course object, the API adds it as a brand new course instead of linking to the existing one. Every POST or PUT adds another "TECH 301".

**Steps**
1. GET `/api/Courses` - there are 5 courses
2. POST the spartan from DEF-002
3. GET `/api/Courses` again

**Expected:** still 5 courses, spartan linked to course 2
**Actual:** 6 courses, spartan linked to the new course 6 (after a few test runs there were 48)

This also breaks the "get all courses" test and the "invalid course id 6" test.

**Screenshot:**

![DEF-003](https://github.com/user-attachments/assets/53bd1e0e-4761-43d9-b2d9-b7b2f29ed9d3)

---

## DEF-004: Sending an existing course id returns 500 but still saves the spartan
GitHub [#12](https://github.com/Smudy-ux/ApiProject/issues/12)

**Severity:** High · **Priority:** Medium · **Reproducible:** Always

If you follow the Swagger example and include a real `course.id`, the API tries to insert that course again and crashes. The spartan still gets saved.

**Steps**
1. POST a spartan with `"course": { "id": 2, ... }`
2. GET `/api/Spartans`

**Expected:** spartan linked to course 2, or a clear 4xx with nothing saved
**Actual:** 500 ("An item with the same key has already been added"), and the spartan is in the list anyway

A failed request shouldn't leave data behind.

**Screenshot:**

![DEF-004](https://github.com/user-attachments/assets/40c8b2b6-e157-4592-93a2-a96b58cfad24)

---

## DEF-005: GET by id returns 204 instead of 404 for records that don't exist
GitHub [#13](https://github.com/Smudy-ux/ApiProject/issues/13)

**Severity:** Medium · **Priority:** Medium · **Reproducible:** Always

Asking for a spartan or course that doesn't exist returns 204 No Content instead of 404. DELETE already returns 404 for the same ids, so the API is inconsistent.

**Steps**
1. GET `/api/Spartans/999`, `/0`, `/-1`
2. Same for `/api/Courses`

**Expected:** 404
**Actual:** 204 every time

**Screenshot:**

![DEF-005](https://github.com/user-attachments/assets/7b759516-151c-45be-aac3-2a7af204f387)

---

## DEF-006: Name rule (6-50 characters) rejects real names and most of the existing data
GitHub [#14](https://github.com/Smudy-ux/ApiProject/issues/14)

**Severity:** Medium · **Priority:** Low · **Status:** Needs clarification

First and last names need at least 6 characters, so normal names like "Jane Smith" or "John Lee" get rejected. Most of the seeded spartans break this rule too (John Lennon, Ringo Starr, Dua Lipa, Tom Hanks…).

**Steps**
1. POST a spartan named Jane Smith

**Expected:** accepted
**Actual:** 400 - "minimum length of 6"

The API matches Swagger, so it's the rule itself that's the problem. Needs checking with the product owner (1–2 characters would be normal).

**Screenshot:**

![DEF-006](https://github.com/user-attachments/assets/2f4f07d9-51b1-48aa-9a6c-66dc8b1ae70e)

---

## DEF-007: Existing stream "Data" breaks the stream name length rule
GitHub [#15](https://github.com/Smudy-ux/ApiProject/issues/15)

**Severity:** Low · **Priority:** Low · **Reproducible:** Always

Swagger says stream names need at least 6 characters, but course 5 (DATA 304) has a stream called "Data", which is only 4.

**Steps**
1. Check the Stream schema in Swagger (name minLength 6)
2. GET `/api/Courses/5`

Either the rule or the data is wrong. Same kind of problem as DEF-006.

**Screenshot:**

![DEF-007](https://github.com/user-attachments/assets/f4e59a60-3fb6-4ac6-8bfc-c33eafedb4b0)

---

## DEF-008: The same spartan can be created more than once
GitHub [#16](https://github.com/Smudy-ux/ApiProject/issues/16)

**Severity:** Low · **Priority:** Low · **Status:** Needs clarification

There's no duplicate check, so sending the same spartan twice creates two identical records. DEF-002 makes this more likely, since clients may retry after the false 500.

**Steps**
1. Send the same POST twice
2. GET `/api/Spartans`

**Expected:** second request rejected (e.g. 409), or duplicates confirmed as allowed
**Actual:** two "Janeee Smithson" records (ids 34 and 35)

No requirement says spartans must be unique, so this needs confirming.

**Screenshot:**

![DEF-008](https://github.com/user-attachments/assets/dc1c2f33-1fa9-4efb-a409-0a5b117c9cb1)

---

## DEF-009: Courses endpoints don't require a token
GitHub [#17](https://github.com/Smudy-ux/ApiProject/issues/17)

**Severity:** Medium · **Priority:** Medium · **Status:** Needs clarification

`/api/Spartans` needs a login, but `/api/Courses` doesn't. Course data includes trainer and spartan names, so personal data is visible to anyone.

**Steps**
1. GET `/api/Courses` and `/api/Courses/1` with no token
2. Compare with GET `/api/Spartans` with no token

**Expected:** 401, same as Spartans
**Actual:** 200 with full course data

**Screenshot:**

![DEF-009](https://github.com/user-attachments/assets/87f87965-444a-42f8-bf26-65b523fe7003)

---

## DEF-010: Swagger only documents 200 responses
GitHub [#18](https://github.com/Smudy-ux/ApiProject/issues/18)

**Severity:** Low · **Priority:** Low · **Reproducible:** Always

Every endpoint in Swagger only lists a 200 response, but the API actually returns 201, 204, 400, 401, 404 and 500. The docs should show the real codes, for example:

- POST `/api/Spartans`: 201, 400, 401
- GET `/api/Spartans/{id}`: 200, 401, 404
- PUT `/api/Spartans/{id}`: 204, 400, 401, 404
- DELETE `/api/Spartans/{id}`: 204, 401, 404

**Screenshot:**

![DEF-010](https://github.com/user-attachments/assets/525c00a0-b52d-4781-992f-b11c779a0634)
