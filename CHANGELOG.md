# Changelog
All notable changes to this project will be documented in this file.

## [2.8.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.8.0)
Released on 2026-12-29.
### Added
- Offline packs are stored in noBackupFilesDir, so Android Auto Backup no longer includes them.
- SDK logs hide the API key and the key/mtsid URL values, including logs sent to custom loggers.
- 
### Fixed
- Offline satellite tiles are saved with their real format and served with the correct MIME type.
- Pausing and quickly resuming a download no longer lets the earlier run change the pack's state or progress.

## [2.7.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.7.0)
Released on 2026-12-01.
### Added
- Geolocation and location tracking updated to use proper client.
### Fixed
- Telemetry flag in config is now properly propagated.

## [2.6.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.6.0)
Released on 2026-11-23.
### Added
- Map navigation methods now contain experimental tile preloading feature.
### Fixed
- Attributions are now being fully sanitazed.

## [2.5.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.5.0)
Released on 2026-11-06.
### Added
- New `MTLayerQuery` class introduced allowing simple layer querying and legend creation.

## [2.4.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.4.0)
Released on 2026-10-30.
### Added
- Estimation API now calcuates with improved accurracy using calibrated snapshots.
- Default Offline Pack Glyph ranges are changed to .latinGreekCyrillic and new .all case is added.

## [2.3.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.3.0)
Released on 2026-10-27.
### Added
- Users now have option to set EU endpoint for the API in addition to the default one.

## [2.2.2](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.2.2)
Released on 2026-10-19.
### Fixed
- Fill layer opacity serilazation updated to properly handle alpha values.

## [2.2.1](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.2.1)
Released on 2026-09-25.
### Fixed
- Updated bridge API to support custom layer types.

## [2.2.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.2.0)
Released on 2026-09-22.
### Added
- Module support functions added.

## [2.1.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.1.0)
Released on 2026-07-23.
### Added
- Option to set application identifier.
- Feature querying.

## [2.0.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/2.0.0)
Released on 2026-07-10.
### Added
- New MTOfflinePack API providing options for map region downloads for the offline usage. Download and serve map regions while not connected to the internet. Supports all the base styles and glyph ranges.
- Replaced Basic style with Base style.
- Added new v4 base map styles.

## [1.3.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/1.3.0)
Released on 2026-02-27.
### Added
- Polygon, Polyline and Heatmap helpers: Simple way to add data to the map
- New layers: Hillside, Fill Extrusion and Heatmap
- New sources: Raster DEM, Image and Video
- New performance presets added for more robust settings customization

## [1.2.1](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/1.2.1)
Released on 2026-02-06.
### Fixed
- Performance improvements on low/mid devices (leaner defaults, reduced event wiring overhead, optional throttling for high‑frequency events).

### Added
- MTDeviceProfile: device‑aware lean defaults applied only when options are unset.
- MTPerformancePresets: ready‑to‑use `leanPerformance`, `balancedPerformance`, `highFidelity` helpers.
- Event levels: `MTEventLevel` with `ESSENTIAL`, `CAMERA_ONLY` (default), `ALL`, `OFF`, plus `highFrequencyEventThrottleMs` for throttling.
- Docs: README updated to explain event levels and when to use `ALL` vs `CAMERA_ONLY`.

## [1.2.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/1.2.0)
Released on 2025-12-12.
### Added
- Raster source: Custom raster and raster DEM data can now be added to the map.
- Raster layer: New raster layer allows visualization of custom raster data.
- MTCircle layer: Added new type of layer for visualizing data as circles.
- Clustering filters: MTCircle and MTSymbol layers now support clustering filters and expressions.

## [1.1.1](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/1.1.1)
Released on 2025-11-10.
### Fixed
- GeoJSON parsing now works with json strings as well as remote URL.

## [1.1.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/1.1.0)
Released on 2025-10-20.
### Added
- Space: The space option allows customizing the background environment of the globe, simulating deep space or skybox effects.
- Halo: The halo option adds a gradient-based atmospheric glow around the globe, simulating the visual effect of Earth's atmosphere when viewed from space.

## [1.0.0](https://github.com/maptiler/maptiler-sdk-kotlin/releases/tag/1.0.0)
Released on 2025-10-16.
### Added
- Initial public release
