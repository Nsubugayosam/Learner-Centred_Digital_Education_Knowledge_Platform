# Phase 7 — Notifications, Audit, Analytics, Operational Maturity

**Status:** VERIFIED for local scope (2026-11-05; opened 2026-11-03). **Authority:** roadmap 86-94.
**Exit criterion (roadmap 94):** the platform is operationally mature enough for wider pilots.

## Planned slices

1. Notification service, in-app (CHG-054): built and verified.
2. Audit service (CHG-055): built and verified.
3. Analytics service (CHG-058): built and verified.
4. Operational maturity (roadmap 92-93): Kafka and projection-lag monitoring, DLT replay runbook
   (RISK-025), telemetry standardisation, quality tooling in CI, Grype and NVD review of the new images.

## Reality notes

- Notification-service was copied from organisation-service's skeleton by explicit file. The Gateway
  already declared the notification routes; a duplicate added by mistake was caught by an existing
  test and removed.
- A CI defect was found: the ephemeral credentials omitted three required database passwords.
- Long local test runs are vulnerable to this machine: the laptop enters Modern Standby, and the Docker
  engine is shared with other projects whose containers were stopped at the same moment as these on
  2026-11-05. A keep-awake request does not stop lid-initiated standby. Run regressions in chunks.
- The Gateway answered 500 when Authentication was unreachable; it now fails closed with a retryable
  503 (CHG-057).

## Closed for local scope (2026-11-05)

Slices 4-5 added the operations check, runbook, schema isolation for every service, OS security fixes
and email delivery. The exit criterion is "operationally mature enough for wider pilots". That holds
on the local stack, but a real pilot still needs: a real email provider (needs an owner account),
automatic alerting (RISK-025), the remaining dependency fixes (RISK-012) and removing secrets from
Kafka (RISK-026). Provider settings are environment-only; roadmap 88 asks for a UI later.

## Non-Laboratory follow-up, 2026-11-19 (CHG-077)

The owner paused Phase 8 and delegated the next non-Laboratory task. The admin-created welcome
email from CHG-067 directed people to "Forgot password", but the Next.js login page had no such
control and its same-origin auth proxy did not allow the existing reset endpoints. The login page now
supports email request, emailed code verification, new password and return to sign-in. The proxy
allows only the three existing reset actions, under its existing origin and size checks. The reset
form normalizes the email to lowercase before calling Authentication.

The frontend production image passed lint, TypeScript and build. A disposable-account reset and
sign-in passed in desktop and mobile Chromium (2/2), including a foreign-origin `403` on the reset
proxy. A separate admin-created-user journey passed on both viewports (2/2): local bootstrap admin
authenticated with a Mailpit OTP, provisioned disposable users, their welcome emails arrived with
setup instructions, and each user reset their password and signed in. The bootstrap admin's
credentials and roles were not changed. This verifies the local Mailpit flow, not a real provider.
RISK-026 still tracks reset/sign-in codes in Kafka. Phase 8 remains paused; no Laboratory service
was started for these tests.
On the final uppercase-email run, 3/4 cases passed together; mobile self-signup stayed pending
past the 20-second status assertion. That case passed in isolation, and passed again after the
test began waiting for the signup API's `201` response with a 45-second deadline. This is an
observed shared-host latency issue, not a claim that the combined run passed cleanly.

## Non-Laboratory CI browser coverage follow-up, 2026-11-19 (CHG-078)

The existing admin-created account setup Playwright test required explicit `E2E_ADMIN_*` and Gateway
variables, so the CI browser job skipped it despite starting a fresh stack. The job now supplies the
documented development bootstrap account and loopback Gateway URL. This is confined to CI's disposable
volumes; the production profile still requires separately supplied super-admin credentials. The
workflow YAML parsed, its values matched the development bootstrap settings, and Playwright listed
the admin journey for desktop and mobile. A hosted CI run has not been observed, so this is
CONFIGURED, not a hosted-CI verification claim. Phase 8 remains paused by the owner.

## Non-Laboratory Authentication log privacy follow-up, 2026-11-19 (CHG-079)

`DemoDataInitializer` logged the public development seed password for both demo accounts when it
created them. This violates the security architecture's no-credentials-in-logs rule even though the
initializer is gated outside the production profile. The provisioning log now omits the password;
account seeding and forced password change are unchanged. A focused captured-output test first
failed on the real logged password, then passed after the fix (1/1). `checkstyle:check` completed
with 3,068 service-wide violations under the existing report-only configuration; this is not a
clean-lint claim. No dependency, container image or browser journey changed, so Grype and Playwright
were not rerun under AGENTS.md section 105. Existing historical logs were not purged. Phase 8 stays
paused.
