# Forgotten Depths (Paper 1.21.11)

Build: `./gradlew build` (needs Gradle + JDK 21) -> `build/libs/ForgottenDepths-1.0.0.jar` -> drop in `plugins/`.

## Commands (op / `forgotten.admin`)
- `/forgotten give <rod|unforgotten|pearl|key|fragment|journal> [amount|volume] [player]`
- `/forgotten enter [player]` / `/forgotten exit [player]`

## How it plays
1. Craft (or `/give`) the Rod of the Forgotten. Cast it into water in the Overworld; every few seconds a roll
   decides whether a dimensional tear opens. Right-click the portal to enter.
2. You arrive on a pavilion with Journal I. Chests in Drowned Kingdom castles hold Keys of the Lost.
3. Sealed vaults (trapped chests) on Shattered Sea islands need a key and may hold the Rod of the Unforgotten.
4. Cast the Unforgotten into water inside the Depths to open the way out.

Tune everything in `config.yml`.

## Putting it on GitHub
1. Create an empty repo on github.com (no README/gitignore).
2. In this folder:
   ```
   git init
   git add .
   git commit -m "Initial commit"
   git branch -M main
   git remote add origin https://github.com/YOUR_USERNAME/ForgottenDepths.git
   git push -u origin main
   ```
3. Open the repo's **Actions** tab. Each push builds the plugin; download the jar from the run's **Artifacts**.
4. If the build fails, open the failed run and copy the error lines to fix them.

Local builds: install Gradle + JDK 21, run `gradle wrapper` once, then `./gradlew build`.
