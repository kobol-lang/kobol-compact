# Test fixtures

`docs/LANGUAGE_SPEC.md` is a verbatim snapshot of the canonical SPEC used by
`SpecExamplesCompileTest` and `KeywordSpecSyncTest`.

`kobol.tmLanguage.json` is a verbatim copy of the upstream VS Code grammar used
by `GrammarKeywordSyncTest`.

Builds read these files only. They never read a sibling checkout. Refresh both
snapshots when upstream files change.
