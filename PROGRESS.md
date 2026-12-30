# Progress

## Phase 1: Foundation
- [x] 1.1 Verify environment
- [x] 1.2 Install Node.js 26 and PostgreSQL 18
- [x] 1.3 Repository skeleton
- [x] 1.4 Backend foundation
- [x] 1.5 Frontend foundation
- [x] 1.6 AI service foundation
- [x] 1.7 CI and phase checkpoint

## Phase 2: Backend and database - done

## Phase 3: Authentication - core done
- [x] Edit profile
- [ ] Audit logging
- [ ] Rate limit on registration

## Phase 4: Frontend and authentication - core done
- [ ] Shared API client that attaches and renews the access token (start of Phase 5)
- [ ] shadcn/ui components and icons

## Phase 5: GitHub - core done
- [ ] Pull request metadata
- [ ] Webhooks (need a public address or relay)
- [ ] Keep connect 'state' in the database (now in memory)

## Phase 6: Commit comparison - core done
- [ ] Side-by-side diff view
- [ ] Commit detail endpoints
- [ ] Clean up old repository copies

## Phase 7: Java analysis - core done
- [ ] Field, inheritance and annotation dependencies
- [ ] Method references
- [ ] Reduce unresolved calls and label link confidence
- [ ] Fetch and analyse once per comparison, not once per panel

## Phase 8: Dependency graph - core done
- [x] Link interfaces to their implementations (generic ones not yet)
- [ ] Class and package level views, circular dependency report
- [ ] Store the graph in the database
- [ ] Make graph arrows easier to see

## Phase 9: Impact analysis - core done
- [ ] Separate impact, graph and history endpoints
- [ ] Run analyses in the background with progress
- [ ] Delete old analyses
- [ ] Recommend tests (Phase 11)

## Phase 10: Risk - heuristic done
- [ ] Machine-learning experiment (needs labelled data)
- [ ] Complexity, defect history and test coverage factors

## Phase 11: Test recommendations - core done
- [x] Semantic similarity with Sentence Transformers
- [ ] Copy a command that runs the recommended tests

## Phase 12: Dashboard and design - core done
- [ ] Settings, GitHub integration and Commit details pages
- [ ] Separate commit details, diff, graph, risk and test pages
- [ ] shadcn/ui components
- [ ] Better mobile layout

## Phase 13: Security and reliability
- [x] Audit log and request limits
- [ ] Record the user on logout
- [ ] Keep request limits across restarts
- [ ] Clean up repository copies
- [ ] End-to-end test with Playwright
- [ ] Analyse once per comparison

## Phase 14: Documentation and release - core done
- [x] README and local release build
- [ ] Screenshots in the README
- [ ] Run the browser test in CI
- [ ] Online hosting (HTTPS and hosted database)
