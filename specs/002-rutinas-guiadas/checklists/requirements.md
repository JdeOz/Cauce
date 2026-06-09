# Specification Quality Checklist: Rutinas guiadas multi-paso (MVP Cauce)

**Purpose**: Validate specification completeness and quality before proceeding to planning

**Created**: 2026-06-09

**Feature**: [spec.md](../spec.md)

## Content Quality

- [x] No implementation details (languages, frameworks, APIs)
- [x] Focused on user value and business needs
- [x] Written for non-technical stakeholders
- [x] All mandatory sections completed

## Requirement Completeness

- [ ] No [NEEDS CLARIFICATION] markers remain
- [x] Requirements are testable and unambiguous
- [x] Success criteria are measurable
- [x] Success criteria are technology-agnostic (no implementation details)
- [x] All acceptance scenarios are defined
- [x] Edge cases are identified
- [x] Scope is clearly bounded
- [x] Dependencies and assumptions identified

## Feature Readiness

- [x] All functional requirements have clear acceptance criteria
- [x] User scenarios cover primary flows
- [x] Feature meets measurable outcomes defined in Success Criteria
- [x] No implementation details leak into specification

## Notes

- Items marked incomplete require spec updates before `/speckit-clarify` or `/speckit-plan`
- **3 [NEEDS CLARIFICATION] markers remain by design** — they cover the 3 critical unknowns prioritized by impact (scope > UX). They will be resolved by `/speckit-clarify` as the next step in the SDD workflow. The 3 markers are:
  1. Reboot tolerance window — when the device powers on after a routine's trigger time, what delay is acceptable before considering the routine missed?
  2. Overlap loss notification — when a routine is lost because the previous one stayed open >30min, is the user notified silently or not at all?
  3. Onboarding permissions scope — does the onboarding permissions screen also deep-link to the HyperOS checklist from feature 001, or do HyperOS-specific permissions stay accessible only via the existing separate flow?
- Other potential ambiguities were resolved by reasonable defaults documented in the Assumptions section (e.g., Caminata step "Volver a casa" fuses with previous step → 11 effective steps; optional step skipped → registered as "not applicable" distinct from manual skip of mandatory step; "Day complete" state in "Ahora" starts when last activated routine of the day ends/abandons/is lost).
