# Changelog

All notable changes to this project will be documented in this file.

This project follows the [Keep a Changelog](https://keepachangelog.com/en/1.0.0/) format and semantic versioning.

---

## [Unreleased]

### Fixed
- Use a stable application ID so releases signed with the repository key can update one installation.
- Stop logging raw share URLs and account attribute values.
- Restrict host blocking to a short list of ad-named hosts and correct OkHttp path matching.

### Removed
- Remove session persistence hooks. They replayed stale authentication responses, blocked logout-related traffic, and prevented every `SharedPreferences.Editor.clear()` call in Spotify.
- Remove unsupported guarantees about complete ad blocking and preventing server-side session actions.

> Earlier entries describe implementation intent at the time; their session-persistence and complete-blocking claims were not validated guarantees.

---

## [v260318] - 2026-03-18

### Added
- Added experimental session-persistence hooks. They were removed in Unreleased: replaying old authentication responses and blocking credential cleanup were unsafe and did not establish that server-side sessions would remain valid.

## [v260317] - 2026-03-17


### Added
- Added an attempt to block dealer WebSocket traffic. This was not verified to prevent server-side logout and was removed with the session hooks in Unreleased.

- Refined a host blocklist. The previous list included shared service hosts and has since been narrowed.

## [v260312] - 2026-03-12

### Added
- Added best-effort OkHttp path hooks for selected `spclient` paths. They depend on Spotify's OkHttp implementation and are not guaranteed across app versions.

## [v260308] - 2026-03-08

### Added
- Added best-effort DNS and UI hooks for selected hosts and Spotify ad surfaces. The old host list included shared Spotify and telemetry services and did not establish complete ad blocking.
- Added a discovery mode that logs selected DNS and OkHttp events; it is not a complete network trace.
- Added player-state and ad-display hooks. Their behavior depends on Spotify internals and has not been verified for every app version.

### Design Notes
- The `ads` account attribute is not in the override list. Other local product-state values are changed, and this code cannot guarantee what later client requests send.
- The old blocklist used exact and subdomain matching. Its coverage and impact were not validated; the current list is narrower.

---

## [v260225] - 2026-02-25

### Added
- Debug build variant (`assembleUniversalDebug`) with `.debug` package suffix and "RVX Spotify (Test)" label for side-by-side installation with the release build.

### Changed
- Product-state and section hooks were changed to return copies. This avoids mutating their input objects but does not guarantee that downstream code will not serialize the returned values.
- The native library and cache were temporarily renamed to avoid simple detection. That concealment code was removed in Unreleased.
- Initialization toast ("ReVanced Xposed is initializing") now only shows in debug builds.

### Fixed
- Attempted to reduce local state inconsistencies associated with forced logouts. This was not verified to control server-side session validity.
- Wrap `AutoValue_PlayerOptionOverrides$Builder` hook in `runCatching` to prevent crashes if the hardcoded class name changes between Spotify versions.

---

## [v1.0.33] - 2026-02-24
### Changed
- Strip `Logger` calls.
- Use application ID instead of build type for cache filename.
- Implement cache using ProtoBuf serialization.

---

### Release process (copy-paste friendly)
1. Update the `Unreleased` section moving appropriate entries under a new header `## [vX.Y.Z] - YYYY-MM-DD`.
2. Update `CHANGELOG.md` and commit the change.
3. Tag the release:
   ```bash
   git tag -a vX.Y.Z -m "Release vX.Y.Z"
   git push origin vX.Y.Z