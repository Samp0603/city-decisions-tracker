# Browser checks - Sam / frontend

Edge on the combined integration candidate; local acceptance app at `localhost:8082`, backed by PostgreSQL. The separate port keeps the existing demo installation unchanged during testing.

| Check | Observed result |
| --- | --- |
| Reviewer login | Signed in and opened the private upload screen |
| Save private draft | Success message; record remains draft |
| Older tab after second-tab sign-in | Original tab saved successfully without reloading or clearing its form |
| Agenda upload from browser | Existing Document #2 / Meeting #2 reused; extracted pages displayed; duplicate content message |
| Public search | Three expected Dublin records shown; private test draft absent |
| Storm details | Not Verified status, agenda page 5 excerpt and official source links displayed |
| Phone, 390 CSS px | Header wraps; controls fit; table scrolls horizontally; titles, dates and status labels readable |
| Tablet, 768 CSS px | Evidence source, page and excerpt have separate readable columns |
| Laptop, 1536-pixel window | Review form uses two columns; title and Draft badge do not overlap |
| Resource loading | Search HTML, CSS, scripts, session/items API and favicon returned HTTP 200 in Network; no resource HTTP 500 |

These are browser smoke checks and emulated phone/tablet sizes, not tests on physical mobile hardware. The API and automated test reports cover negative/error cases in more depth. The older tab test observes successful UI recovery; the automated tests additionally assert the single CSRF retry and preserved upload body.

## Screenshots

- [Laptop reviewer save](Laptop_Reviewer_Save.png): successful private draft save and separate title/status layout.
- [Browser upload](Browser_Upload_Duplicate.png): agenda duplicate reuse and extracted page controls.
- [Phone header](Phone_Search_Header.png): responsive navigation and search form.
- [Phone results](Phone_Search_Results.png): three published items and readable titles.
- [Phone status columns](Phone_Search_Status.png): horizontal table scrolling with intact dates/status badges.
- [Tablet official evidence](Tablet_Official_Evidence.png): source, page reference, excerpt and official links.

Screenshots intentionally show no passwords, session cookies or CSRF token values.
