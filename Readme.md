FOXUS LAUNCHER

Student Focus OS | Distraction-Free Learning Environment

<p align="center">
  <strong>FOCUS ON WHAT MATTERS.</strong>
  <br/>
  A student-oriented launcher ecosystem designed to make technology serve education.
</p><p align="center">
  <a href="https://github.com/king-k30753577/Foxus_Launcher">Repository</a> ·
  <a href="#installation">Installation</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#roadmap">Roadmap</a>
</p>---

01. Overview

Foxus Launcher is an evolving Student Focus OS project designed to create a structured, distraction-reduced digital environment for students.

The project aims to combine application management, study productivity, customizable interfaces, and intelligent content restrictions into a unified ecosystem.

Its long-term vision extends beyond a conventional Android launcher: a shared-rule architecture will allow Android and Linux environments to follow the same educational restrictions and study policies.

Core Objectives

- Reduce unnecessary digital distractions.
- Encourage structured study sessions.
- Prioritize educational content.
- Provide a clean and customizable interface.
- Support offline-first operation.
- Maintain local control over configuration and study data.
- Establish a common architecture for Android and Linux.

02. Project Architecture

The project is designed around three complementary components.

Component| Responsibility
Web workspace| Development interface and supporting application
Android Launcher| Native mobile launcher and focus enforcement
Student Linux OS| Desktop-based educational environment

One-Source Configuration Strategy

The central architectural principle is to maintain one shared configuration instead of implementing separate restriction rules for each platform.

             SHARED RULES
                  |
             rules.json
                  |
        +---------+---------+
        |                   |
   ANDROID OS           LINUX OS
        |                   |
   App policies        Package rules
   YouTube rules       Domain rules
   Study schedules     Study schedules
        |                   |
   Focus Launcher      Student Desktop

Both platforms should interpret the same validated configuration.

03. Feature Development

The following is the intended feature scope. Implementation status must be verified against the current source code before treating individual features as available.

Android Launcher

- [ ] Customizable home screen.
- [ ] Application drawer.
- [ ] Application search.
- [ ] Favourite application dock.
- [ ] Application folders.
- [ ] Gesture navigation.
- [ ] Widget support.
- [ ] Application icon customization.
- [ ] Multiple home-screen layouts.

Focus Management

- [ ] Timed focus sessions.
- [ ] Persistent focus-session recovery.
- [ ] Scheduled application restrictions.
- [ ] Individual application blocking.
- [ ] Category-based restrictions.
- [ ] Study progress dashboard.
- [ ] Session statistics.

Educational Content Filtering

- [ ] Educational YouTube channel whitelist.
- [ ] Approved video identification.
- [ ] Shorts filtering.
- [ ] Unapproved recommendation filtering.
- [ ] Focus Shield content overlays.
- [ ] Custom sticker collection.

Theme Engine

Planned visual themes:

1. Matte Graphite
2. AMOLED Black
3. Soft Light
4. Matte Sage
5. Midnight Blue
6. Warm Sand
7. Monochrome
8. Grayscale
9. Matte Lavender
10. Forest Slate

Additional customization includes icon packs, typography, spacing, grid dimensions, dock appearance and custom colour palettes.

Offline Architecture

- Local configuration storage.
- Local study statistics.
- Offline application management.
- Local restriction policies.
- Configuration validation.
- Backup and restoration.

04. Technology Stack

The repository currently contains a JavaScript/TypeScript web workspace and an Android project directory.

Technology| Role
React 19| Web interface
TypeScript| Application logic
Vite| Frontend build tooling
TanStack Start| Application framework
Tailwind CSS 4| Interface styling
Kotlin| Intended native Android implementation
Android SDK| Native Android development
Gradle| Android build automation
PGlite| Local database engine
Node.js| JavaScript runtime

The exact Android implementation and dependencies should be verified independently from the "android/" directory.

05. Repository Structure

Foxus_Launcher/
│
├── android/
│   └── Native Android project
│
├── src/
│   └── Web application source
│
├── public/
│   └── Static assets
│
├── server/
│   └── Server-side functionality
│
├── migrations/
│   └── Database migrations
│
├── scripts/
│   └── Development and utility scripts
│
├── screenshots/
│   └── Project screenshots
│
├── artifacts/
│   └── Supporting resources
│
├── package.json
├── package-lock.json
├── vite.config.ts
├── tsconfig.json
└── README.md

06. Installation

Requirements

- Node.js compatible with the installed dependencies.
- npm.
- Git.
- Java 17 or the JDK required by the Android build configuration.
- Android SDK for native Android builds.

Clone Repository

git clone https://github.com/king-k30753577/Foxus_Launcher.git

cd Foxus_Launcher

Install Dependencies

npm install

Start Development Server

npm run dev

Production Build

npm run build

Note: The production build command also executes database migrations. Configure any required environment variables and database settings before running it.

Production Preview

npm run preview

07. Code Quality and Testing

Run the following commands to validate the web workspace.

TypeScript validation

npm run typecheck

Code linting

npm run lint

Automated tests

npm test

Production build verification

npm run build

A successful web build does not automatically verify the Android application. Android compilation and device testing must be performed separately.

08. Building the Android Application

The Android application must be built using its native Android project configuration.

First inspect the Android directory:

cd android
ls -la

If the Gradle wrapper exists, build using:

./gradlew assembleDebug

For a Windows environment:

gradlew.bat assembleDebug

If the native project is correctly configured, the debug APK will normally be generated under:

app/build/outputs/apk/debug/

The actual output location depends on the Gradle module configuration.

For release builds, configure signing credentials securely and build a signed APK or Android App Bundle.

Important: A successful React/Vite build produces web assets, not an Android APK.

09. Multi-Language Integration

Foxus Launcher is intended to use different technologies for different responsibilities.

There is no requirement to convert every programming language into Kotlin.

Recommended Integration Model

Component| Technology| Integration
Web interface| React + TypeScript| Web application
Android launcher| Kotlin| Native Android APIs
Shared configuration| JSON| Common data format
Database| Local database| Repository layer
Linux environment| Shell + Python| System configuration
Backend| Node.js| Optional network services

How They Work Together

1. Kotlin and Android

Kotlin handles native Android functionality, including launcher registration, application discovery, accessibility integration, notifications and permitted system interactions.

2. React and TypeScript

The existing web application can remain a separate web interface.

If it needs to be included inside Android, it can be integrated through a WebView or a suitable hybrid application framework.

3. JSON

JSON provides a common configuration format that both Kotlin and Linux scripts can read.

Example:

{
  "version": 1,
  "focusMode": true,
  "blockedPackages": [],
  "blockedDomains": [],
  "youtubeWhitelist": {
    "channels": [],
    "videos": []
  },
  "studySchedule": []
}

4. Python and Shell

These can handle Linux configuration, package management, system customization and configuration generation.

They do not need to be converted into Kotlin.

10. Android Platform Limitations

Some restrictions require elevated Android management privileges.

- Ordinary launchers cannot guarantee unbreakable device locking.
- Accessibility-based app detection is not equivalent to system-level enforcement.
- Overlay permissions must be granted separately.
- YouTube filtering depends on the accessibility interface remaining compatible.
- Device Owner functionality requires appropriate device provisioning.

All restrictions should include permission checks, failure handling and a documented recovery mechanism.

11. Roadmap

Phase| Development objective
01| Android launcher foundation
02| App drawer and application management
03| Theme engine and customization
04| Focus timer and session recovery
05| Application restriction engine
06| Educational YouTube filtering
07| Focus Shield and sticker overlays
08| Productivity dashboard
09| Shared JSON configuration
10| Linux Student OS integration
11| Compatibility and reliability testing
12| Production release

12. Reliability Standards

Development should follow these principles:

- Modular architecture.
- Minimal unnecessary dependencies.
- Offline-first functionality.
- Persistent configuration.
- Validated JSON rules.
- Recoverable focus sessions.
- Proper permission handling.
- Compatibility with supported Android versions.
- Automated tests wherever practical.
- No fabricated test results.

13. Contributing

Contributions and technical suggestions are welcome.

Before submitting changes:

1. Understand the existing module structure.
2. Avoid duplicate implementations.
3. Make focused changes.
4. Run relevant tests.
5. Document new dependencies.
6. Report known limitations.

Bug reports should include reproduction steps, expected behaviour, actual behaviour and relevant logs.

14. Security and Privacy

Foxus Launcher aims to keep essential focus functionality available offline.

The project should follow these principles:

- Minimize unnecessary permissions.
- Keep sensitive configuration local.
- Never commit passwords or signing credentials.
- Validate imported configuration files.
- Avoid unnecessary collection of personal information.
- Provide transparent permission explanations.

15. License

No open-source license has been specified yet.

Until a license is added, the repository should not be assumed to permit unrestricted reuse, modification or redistribution.

---

<p align="center">FOXUS LAUNCHER

Less Distraction. More Focus. Better Learning.

An evolving project focused on building a better digital learning environment.

"View Repository" (https://github.com/king-k30753577/Foxus_Launcher)

</p>
