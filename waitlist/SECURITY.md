# Security review · 24 December 2026

## Intended use

Run this single-process assessment with synthetic data on a trusted machine.
The listener binds to 127.0.0.1. There is no authentication, TLS or per-learner
authorization. Local callers can view and modify all enrollment state. Host
and Origin checks are browser safeguards and cannot identify a user. Do not
expose the port through a proxy, tunnel or public network.

## Build review

The POM pins five plugins for clean verify. JUnit is test-only. The clean
and resources plugins pin Plexus Utils 4.0.3 and 3.6.4 respectively to address
CVE-2025-67030 (https://github.com/advisories/GHSA-6fmv-xxpf-w3cw).
No extra repositories, passwords, tokens or external process hooks were found
in the project POM. The executable JAR contains only project classes and metadata.

Maven 3.9.9 ran clean verify with strict checksums and an empty local repository.
The final server adjustment was rebuilt offline using those same artifacts.
The 56 resolved JAR coordinates, including plugin and test dependencies, were
checked against the OSV Maven querybatch API. No matching advisories were
returned. See osv-results.json for each coordinate and its response. No project
source or learner data was submitted to OSV.

This is a point-in-time coordinate check. It does not cover the JDK, Maven
installation, IDE, operating system, unexecuted Maven goals or undisclosed
vulnerabilities. Use patched tools and repeat dependency checks after updates.

## Application review

The standalone main configures JDK server limits of 64 connections, 15 seconds
per request and response, and 64 request headers with a 16 KiB header limit.
The worker pool has eight threads and a bounded 64-entry queue. Embedded
callers must configure JVM properties before server initialization. Resource
limits reduce exposure and do not guarantee availability under load.

Requests must use a local host and port, with a matching Origin if supplied.
The HTTP handler rejects unexpected bodies, queries and oversized paths. JSON
responses are non-cacheable and disallow MIME sniffing. No runtime shell commands,
database queries, deserialization or client-controlled file access were found.

All 15 tests passed. A packaged-JAR check verified rejection of a foreign Host,
then replayed all 14 Postman requests successfully on the same HTTP client.
