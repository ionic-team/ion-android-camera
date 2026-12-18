# Changelog
All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

The changes documented here do not include those from the original repository.

## [Unreleased]

## [1.1.0]

### 2026-12-18

- Fix: declare `junit` as `testImplementation` only. It was also an `implementation` dependency, so the published POM gave it `runtime` scope and every app using the library shipped JUnit and Hamcrest (395 classes, about 100 KB of APK) in its release build.

### 2026-12-16

- Fix: `onChooseFromGalleryResult` and `onChooseFromGalleryEditResult` accept an optional `IONCAMRGalleryParameters` with `targetWidth`, `targetHeight` and `quality`. When set, the picked pictures are scaled down to fit within the target size (keeping their aspect ratio, never scaled up), stored as JPEG with the given quality in a new file, and the result points to that file. The temporary copies used to process them, like the editor's output, are deleted (https://github.com/ionic-team/capacitor-camera/issues/48).
- Fix: `metadata.size` of pictures stored in the app's storage, like edited pictures, is no longer empty.

## [1.0.5]

### 2026-12-08

- Fix: the loading screen no longer stays on screen after choosing from the gallery when processing finishes before the loading activity is created (https://outsystemsrd.atlassian.net/browse/RMET-5696).

## [1.0.4]

### 2026-12-04

- Fix: the image editor keeps the rotate/flip state and the crop when the screen rotates (https://outsystemsrd.atlassian.net/browse/RMET-4411).

## [1.0.3]

### 2026-10-30

- Chore: Update dependencies and build tooling (AGP 8.13.0, androidx libraries, Material 1.13.0, gson, coroutines 1.9.0, test libraries).

## [1.0.2]

### 2026-07-08

- Fix: combine `FLAG_ACTIVITY_NO_HISTORY` and `FLAG_GRANT_READ_URI_PERMISSION` with `or` in `playVideo` to prevent the no-history flag from being silently overwritten ([RMET-5241](https://outsystemsrd.atlassian.net/browse/RMET-5241)).

### 2026-07-07

- Fix: explicitly grant `FLAG_GRANT_READ_URI_PERMISSION` (in addition to the existing write permission) when launching camera capture intents, required for Android 18's implicit URI grant restriction ([RMET-5241](https://outsystemsrd.atlassian.net/browse/RMET-5241)).

## [1.0.1]

### 2026-04-27

- Fix: gallery multiple selection returning duplicate `uri` and `webPath` on Android devices where the MediaStore `_data` column is unavailable. Each selected image now gets a unique cache filename via `UUID.randomUUID()`.

## [1.0.0]

### 2026-04-10

- Add implementation for whole library, including `takePhoto`, `recordVideo`, `deleteVideoFilesFromCache`, `createCaptureFile`, `processResultFromCamera`, `processResultFromVideo`, `editImage`, `editURIPicture`, `openCropActivity`, `processResultFromEdit`, `chooseFromGallery`, `onChooseFromGalleryResult`, `onChooseFromGalleryEditResult`, `extractUris`, and `playVideo`.
- The methods above are spread into different managers with differenr responsibilities: `IONCAMRCameraManager`, `IONCAMREditManager`, `IONCAMRGalleryManager` and `IONCAMRVideoManager`.

### 2026-02-19

- Create repository.

