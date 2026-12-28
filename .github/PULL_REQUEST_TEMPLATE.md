<!-- TITLE: include the issue number, and start with "Fix" for a bug fix or "Close" for
     anything else:

         Fix #1234: Cheese has the wrong colour gradient
         Close #1234: Added 6 new cheese gradients

     More than one issue is fine: "Close #111, #5329: Added unit history tracking".
     Release notes are generated automatically from pull request titles, so the title is
     what players end up reading. The notes are grouped by "Notes: ..." labels, and a title
     starting with "Fix" gets "Notes: Bug Fix" automatically. -->

## What this changes

<!-- The effect someone actually sees, in plain language. One or two sentences is fine. -->

<!-- Keep this line as well as the number in the title. GitHub only closes an issue from a
     keyword in the description - a number in the title alone does not close anything.

     Any of these close an issue when this merges:
         Close / Closes / Closed
         Fix / Fixes / Fixed
         Resolve / Resolves / Resolved

     Closing more than one needs the keyword repeated in front of each number:
         Fixes #1234, fixes #5678          closes both
         Fixes #1234, #5678                closes only #1234

     For an issue in another repository, qualify it: Fixes MegaMek/megamek#1234 -->
Fixes #

## Testing

<!-- What you ran. Unit tests? Did you load a campaign and exercise this path? -->

## What is not proven yet

<!-- What you did not test, or could not. "Nothing" is a valid answer - say so explicitly. -->

---

- [ ] This PR is focused on one issue or RFE. Large refactoring or accessibility work is in its own PR
- [ ] Every file in the diff has a deliberate change (no stray formatting, no unrelated files)
- [ ] Tests added or updated, if this implements a rule or changes campaign state
- [ ] Javadoc literals use `{@code true}` / `{@code null}` rather than bare or quoted text
- Bug fixes only, tick one:
  - [ ] Backport: the current `releases/` branch needs this fix too, and the **Backport** label is applied
        (on merge it opens the "(PATCH)" pull request for you). Outside contributors: tick this and a
        reviewer adds the label
  - [ ] No backport: this fix is only needed on `main`
- [ ] The result is verified, whether it was written by hand or with AI tools (both are welcome here)
- [ ] One "Notes: ..." label is applied (type "notes" in the label picker), so the release
      notes list this under the right heading: **Notes: New Feature**, **Notes: Improvement**,
      **Notes: Rules**, **Notes: Bug Fix**, **Notes: Behind the Scenes** or **Notes: Skip**.
      Reviewers add it for outside contributors

<!-- Contributions made with AI tools are welcome in this repository. Only if a change is also meant for one of the
     MegaMek repositories, their own rules for AI tools apply there:
     https://github.com/MegaMek/megamek/wiki/Guidelines-for-Developer%E2%80%90Led-AI-Tool-Usage-in-MegaMek -->
