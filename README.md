# tfcpotrulebreaker

Standalone 1.21.1 prerequisite patch mod for the TFC Nitrary workspace.

Current scope:
- relax TFC `tfc:pot` recipe input handling to support optional fluid input
- relax Firmalife `firmalife:vat` recipe input handling to support optional item and/or fluid input
- keep the original public recipe IDs and recipe types intact
- no 1.20.1 work in this project

## Implemented

- local NeoForge 1.21.1 project scaffold
- mixin bootstrap and config
- optional-input codec and runtime patching for TFC pot recipes
- optional-input codec and runtime patching for Firmalife vat recipes
- constructor-time normalization of missing inputs into zero-count sentinels
- local Patchouli runtime resolution from the Gradle cache to keep `runServer` offline-safe

## Verification

- `gradlew.bat build` succeeds
- `gradlew.bat runServer --no-daemon` reaches server startup and loads TFC, Firmalife, Patchouli, and the patch mod successfully
