Login going from 97ms → 1961ms (a ~20x jump) roughly tracks with going from 20 to 200 concurrent users — that's expected
degradation under 10x load. But check-token going from 4ms → 1790ms is a ~450x jump, wildly out of proportion to the
load increase. When one specific endpoint degrades disproportionately worse than everything else, that's usually a sign
it's doing more work per call than it needs to, and that extra work becomes the bottleneck first.

Here's what's actually happening, based on the code we reviewed earlier today: every authenticated request pays for the
same account lookup twice.

JwtAuthenticationFilter runs on every request and calls deviceServices.checkAuthorizationDevice(tokenId) — one database
query — then userDetailsService.loadUserById(userId) — a second database query, fetching the full Account.
Then the controller method runs. For /check-token and /check-info, AccountServicesImpl.checkToken()/checkInfo() call
findAccountByToken(token), which re-validates the token and re-fetches the same Account a third time, from scratch,
ignoring the fact that the filter already loaded it two steps earlier and attached it to the SecurityContext.

So a single call to /check-token — which conceptually should be "look up one row and say yes/no" — is currently doing
three sequential database round trips. Under low concurrency (20 VUs), your database has spare capacity to absorb that
waste and you never notice it (hence the misleadingly fast 4ms at load-test scale). Under high concurrency (200 VUs),
all those redundant round trips start competing for the same limited pool of database connections (Spring Boot's default
connection pool caps at 10 connections unless you've changed it), and that's exactly the kind of bottleneck that
produces the pattern you're seeing: fine for most requests, but a small number get stuck waiting for a free connection
and their latency spikes enormously — which is also why logout_duration's average is only 28.5ms but its max hit 2488ms
in the same test. That's not random noise; that's the signature of connection-pool queuing.

The concrete fix, in priority order:

Stop re-fetching the account in the controller layer when the filter already did it. The filter can attach the
already-loaded CustomUserDetails to the request/SecurityContext, and checkToken()/checkInfo() should read from there (
SecurityContextHolder.getContext().getAuthentication().getPrincipal()) instead of calling findAccountByToken() and
re-parsing the JWT a second time. This alone removes one of the three redundant lookups from every authenticated call.
Check your actual HikariCP pool size. If you haven't explicitly configured spring.datasource.hikari.maximum-pool-size in
application.yml, you're on the default of 10 — deliberately conservative, meant to be tuned per workload. Given this is
a hospital system that will have real concurrent staff/patient traffic, this is worth setting explicitly (a common
starting point is (core_count * 2) + effective_spindle_count, but for a cloud Postgres instance like Supabase, check
what connection limit your plan actually allows before raising this — Supabase's connection pooler, which we set up
earlier, is exactly the tool for handling more concurrent app-side connections without exhausting the database's own
connection limit).
Once #1 is fixed, consider whether checkAuthorizationDevice needs to hit the database on literally every single request.
This check answers "has this session been remote-logged-out," which doesn't change from one request to the next within
the same few seconds. A short-lived in-memory cache (even a few seconds' TTL) would let you skip the database entirely
for the vast majority of requests, only re-checking when the cache entry expires — a meaningful win specifically because
this runs on every authenticated request in your app, not just the auth endpoints.

On the error test — the "83% failure rate" you're seeing is a false alarm, not a real problem. Look at the actual
numbers: checks passed 2616/2616 (100%), but http_req_failed shows 83.2%. That's because k6's built-in http_req_failed
metric counts any non-2xx/3xx response as "failed" — and this test deliberately sends wrong passwords, missing fields,
bad tokens, and malformed JSON expecting 400/401/404 responses. Five out of your six scenarios per iteration are
designed to fail, so of course the generic "did this fail" metric shows mostly failures — it's measuring the wrong thing
for this specific test. Your own check() assertions are the metric that actually matters here, and they're perfect. Two
small fixes worth making:

Use k6's responseCallback: http.expectedStatuses(200, 400, 401, 404) option on requests where a non-2xx is the correct
answer, so http_req_failed stops conflating "the API is broken" with "the API correctly rejected bad input."
The one genuine threshold failure (p(95)<800: false) is suspicious given the actual aggregate p95 you got was 78ms —
nowhere near 800ms. This is very likely an artifact of the 15-second ramp-up period: k6 evaluates thresholds
continuously, and a handful of slow first-hit requests (JVM warming up, first database connections being established)
during a tiny early sample size can trip a percentile threshold that the full run's data would never have failed. Worth
adding a short warm-up period before the window where thresholds are actually evaluated, so cold-start noise doesn't
produce a false failure.

One observability gap worth fixing while you're in these scripts: auth-stress-test.js and auth-spike-test.js call
/check-info but never wrap it in its own duration trend (unlike login_duration/token_check_duration/logout_duration), so
you currently have no visibility into whether it also suffers the same disproportionate blowup as check-token — which,
given they likely share the same findAccountByToken redundant-lookup pattern, it probably does. Worth adding a
checkInfoDuration trend metric alongside the others so your next run actually shows you that data point.

#####

Same FREETEXT problem we found on StaffRepository/PatientProfileRepository earlier — this is SQL Server-only syntax, and
it will fail outright against Postgres/Supabase. This is now the third repository with the exact same issue, confirming
it's a project-wide pattern from before the database migration, not a one-off.

Also worth flagging: findAll() is redeclared here with no changes, which is pointless — JpaRepository<Patient, UUID>
already provides findAll() returning List<Patient>. Redeclaring it does nothing except add visual noise; safe to remove.

java
package com.Hospital.api.repository;

import com.Hospital.api.entity.Patient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatientRepository extends JpaRepository<Patient, UUID> {

    Optional<Patient> findByIdentityNumberAndDeletedIsFalse(String identityNumber);

    Page<Patient> findPaginationByOrderByDeleted(Pageable pageable);

    // TODO: rewrite for Postgres — FREETEXT is SQL Server-only and will fail on Supabase.
    // Same migration needed as StaffRepository/PatientProfileRepository's full-text search.
    List<Patient> findFullTextSearchByFullNameOrPhoneNumberContainingOrIdentityNumberContaining(
            String fullName,
            String phoneNumber,
            String identityNumber
    );

    Optional<Patient> findPatientByPatientCodeAndDeletedIsFalse(String patientCode);

}

Given this is the third occurrence of the exact same FREETEXT/Postgres incompatibility, it's genuinely worth solving
once, centrally, rather than patching each repository independently as it surfaces. Since all three cases search on
full_name (a Vietnamese, diacritic-heavy field) with a mix of exact-match fallback fields (phone_number,
identity_number, patient_code), a single reusable approach — Postgres full-text search with a 'simple' config plus a GIN
index, as I sketched for StaffRepository — would cover Patient, PatientProfile, and Staff all the same way once
designed. This is a good candidate for the "calmer day, dedicated task" list alongside the pagination-wrapper
consolidation, rather than something to solve piecemeal under today's time pressure. When you're ready to tackle it,
flag it and I'll design the one shared solution properly (including the Vietnamese-diacritics question I raised back
then, which is still open) rather than writing three slightly-different one-off fixe

#####

// TODO: in-memory locks only protect a single JVM instance and this map never
// evicts entries (slow memory leak). Consider a DB-level unique constraint on
// (hospital_admission_id, hospitalization_date) + handling the conflict on insert,
// or a pessimistic lock on the repository query, if this service is ever scaled
// horizontally.

Giả sử business rule là:

Một HospitalAdmission chỉ được có một HospitalizationDetail cho một ngày.

Thì database nên enforce:

hospitalAdmissionId + hospitalizationDate
↓
UNIQUE

Ví dụ conceptually:

UNIQUE(hospital_admission_id, hospitalization_date)

Khi đó dù có:

Server A
Server B
Server C

cùng insert:

Admission A + 2026-10-02

database vẫn đảm bảo chỉ có một record.

Đây là điểm quan trọng:

Application lock bảo vệ logic; database constraint bảo vệ data integrity.

Tốt nhất thường là có cả hai nếu cần tối ưu contention, nhưng DB constraint mới là source of truth.
