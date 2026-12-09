# Change Log
This file contains all the notable changes done to the Ballerina Confluent Schema Registry package through the releases.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Changed
- Rename the package from `confluent.cregistry` to `confluent.registry`
- Update to Ballerina 2201.12.0 (Swan Lake Update 12)

### Fixed
- Return a `registry:Error` from `Client.init` instead of panicking when `identityMapCapacity` or `baseUrl` is invalid
- Declare the `jackson-annotations`, `jackson-databind` and `guava` dependencies under the `java21` platform

## [0.4.6] - 2026-11-05

### Security
- Bump `guava` to 33.7.2-jre to fix security scan findings
- Bump vulnerable dependencies flagged by Trivy
- Migrate to `security-scan-template`
