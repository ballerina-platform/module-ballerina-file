# Change Log
This file contains all the notable changes done to the Ballerina File package through the releases.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.14.1] - 2026-12-23

### Added

- [Add a message, a hint and metadata to each static code analysis rule, and name the code of each issue with scan tool 1.0.0 or later](https://github.com/ballerina-platform/module-ballerina-file/pull/606)

## [1.14.0] - 2026-10-08

### Added

- [Add post-processing actions (`afterProcess` and `afterError`) to the file listener](https://github.com/ballerina-platform/ballerina-library/issues/9146)
- [Add observability support for the directory listener](https://github.com/ballerina-platform/module-ballerina-file/pull/596)
- [Add help URIs and documentation for the static code analysis rules](https://github.com/ballerina-platform/module-ballerina-file/pull/598)

### Changed

- A panic in a listener remote function is printed and no longer stops delivery of the event to the other attached services

### Fixed

- Recognize `file:FileEvent` parameters in the compiler plugin when the module is imported with an alias
- Fix the trigger metadata icons failing to render by removing the license header placed before the XML declaration
- [Exclude path-utility functions from the path injection sink check](https://github.com/ballerina-platform/module-ballerina-file/pull/595)

## [1.13.1] - 2026-09-08

### Changed
- [[#9132] Update Keywords and Reformat README for Connector Store Discoverability](https://github.com/ballerina-platform/ballerina-library/issues/9132)

- [Fix missing error handling in file:copy for non-existent destination directory](https://github.com/ballerina-platform/ballerina-library/issues/5738)
- Add metadata files

## [1.13.0] - 2026-04-16

### Added
- [Allow optional `error?` return type in file listener remote functions](https://github.com/ballerina-platform/ballerina-library/issues/7596)

### Changed
- [Update the static analysis tests to use scan tool's test API](https://github.com/ballerina-platform/ballerina-library/issues/8249)

## [1.12.0] - 2025-03-12

### Added
- [Add static code rules](https://github.com/ballerina-platform/ballerina-library/issues/7283)

## [1.11.0] - 2025-02-17

### Added
- [Change the listener configuration as an included parameter](https://github.com/ballerina-platform/ballerina-library/issues/7494)

## [1.10.0] - 2024-08-20

### Changed
- [API docs updated](https://github.com/ballerina-platform/ballerina-standard-library/issues/3463)

## [1.4.0] - 2022-09-08

### Changed
- [Change the path separator variables' type from private to public](https://github.com/ballerina-platform/ballerina-standard-library/issues/2831)

## [1.1.0] - 2021-12-13

### Added
- [Introduce a distinct File service type](https://github.com/ballerina-platform/ballerina-standard-library/issues/2398)

## [1.1.0-alpha8] - 2021-04-09

### Changed
- [Update the compiler plugin to validate file service](https://github.com/ballerina-platform/ballerina-standard-library/issues/1227)
- [Change the path field in the `ListenerConfig` from optional to mandatory](https://github.com/ballerina-platform/ballerina-standard-library/issues/1235)

## [1.1.0-alpha5] - 2021-03-19

### Changed
- [Update error types](https://github.com/ballerina-platform/ballerina-standard-library/issues/1226)
- [Change APIs to isolated](https://github.com/ballerina-platform/ballerina-standard-library/issues/1226)
