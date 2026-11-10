# Changes made to Hospital_Management_System

NOTE: these changes could not be compiled or run in my environment (no access to Maven Central).
Java files were syntax-checked and templates tag-balance-checked only. Run `mvn clean spring-boot:run` and tell me about any error.

## Sidebar / navigation
- One shared header + sidebar: `templates/fragments/layout.html`, used by all 44 admin pages (always shows ALL modules, highlights the current page).
- `GlobalControllerAdvice` supplies `user` + `activePage` to every admin page (the header used to depend on each handler).
- Removed dead links (Sports, Transport, Total Report, Representative, Authentication, Inbox, ...). Logout now points to /logout.
- `/` redirects to the right dashboard; `/admin/profile` page (+ change password) added; login "Forgot password" dead link removed.

## Invoices / Payments
- add-payment form bound `invoice` instead of `invoice.id`; forms crashed on null `patient` / `invoice`. Fixed.
- Invoice: auto invoice number, remaining/status computed server-side, patient resolved from DB, unique number check, search, details page (`/invoices/{id}`) with its payments, "Add payment" shortcut.
- Payment: validates amount <= remaining, edit/delete recalculates the invoice (paid / remaining / status).
- Errors are shown as messages instead of 500 pages. REST `/api/**` returns JSON errors, no more infinite JSON loop.
- `/invoices/**`, `/payments/**`, `/api/**` now ADMIN only.

## Other
- Dashboard: invoice / billed / collected / outstanding cards, real department count.
- Appointment forms: dropdowns for patient / doctor / department.
- Patient with invoices can't be deleted anymore (clear message instead of error).
- Fixed JPQL search queries missing a space before OR; fixed malformed HTML (dashboard spans, pharmacist-list).
- application.properties: Gmail credentials removed (ROTATE that app password, it was committed), `createDatabaseIfNotExist=true`.
- `add-payment-test.html` renamed to `add-payment.html` (old unused one removed).
