# Change Log
This file contains all the notable changes done to the Ballerina Confluent Schema Registry package through the releases.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed
- Build and publish with Ballerina Swan Lake Update 12 (`2201.12.0`) so that dependents no longer report it as published with an older distribution ([#9974](https://github.com/ballerina-platform/ballerina-library/issues/9974))

## [0.4.6] - 2026-11-05

### Security
- Bump `guava` to 33.7.2-jre to fix security scan findings
- Bump vulnerable dependencies flagged by Trivy
- Migrate to `security-scan-template`
