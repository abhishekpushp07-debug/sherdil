# Decisions

## Units are plain numbers

2026-12-21

Use plain `number` values for seconds and pixels. This keeps the code smaller, and the field comments already state the units.

Revisit this decision if mixing units causes a real bug.

## Strict flags

- `strict`
- `noUncheckedIndexedAccess`
- `noImplicitReturns`
- `noFallthroughCasesInSwitch`
- `noUnusedLocals`
- `noUnusedParameters`
- `exactOptionalPropertyTypes`
