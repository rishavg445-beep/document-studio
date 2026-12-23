# Document Studio

An offline-first native Android document toolkit.

## First milestone
- Native Android app built with Kotlin and Jetpack Compose
- Import images from phone storage
- Convert one or more images into a PDF locally
- On-device OCR foundation for English and Hindi
- No document upload, cloud processing, advertising or analytics

## Build
GitHub Actions builds a debug APK. Open **Actions → Android Debug APK → latest successful run → Artifacts** to download it.

## Development status
- [x] Repository initialized
- [ ] First successful Android build
- [ ] Image picker and image-to-PDF
- [ ] OCR integration and language verification
- [ ] Camera scanner and PDF editing

## Privacy
Document processing is designed to run on-device. The app requests access only to files the user explicitly selects.

## Licensing
Original project code: MIT. Third-party dependencies retain their own licenses. See THIRD_PARTY_NOTICES.md.
