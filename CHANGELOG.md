# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- Four pressing rules as EDN data structures: high press, mid-block press, rest-defence press, and counterpressing trigger
- core.logic evaluation engine for pressing rule evaluation against StatsBomb event sequences
- Fatigue-aware pressing via temporal-squad XTDB integration (first cross-project integration in the roadmap)
- Pressing violation report generator: missed press and fatigue-limited events
- Standalone mode with mock fatigue for demos and development
- CLI entry point with `--match-id`, `--use-fatigue`, `--valid-time`, and `--format` flags
- Comprehensive test suite with synthetic data (no real player information)
- GitHub Actions CI pipeline with linting and testing
- ADR-001: Rules as data architectural decision record
