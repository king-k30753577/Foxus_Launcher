<div align="center">

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:111827,50:334155,100:64748b&height=190&section=header&text=FOXUS%20LAUNCHER&fontSize=48&fontColor=ffffff&fontAlignY=38&desc=STUDENT%20FOCUS%20OS&descAlignY=60&descSize=18" width="100%" alt="Foxus Launcher banner" />

### A distraction-free digital environment built around learning.

**FOCUS ON WHAT MATTERS.**

<p>
  <a href="https://github.com/king-k30753577/Foxus_Launcher">
    <img src="https://img.shields.io/badge/GitHub-Repository-181717?style=for-the-badge&logo=github" alt="GitHub repository" />
  </a>
  <img src="https://img.shields.io/badge/Status-In%20Development-orange?style=for-the-badge" alt="Project status: in development" />
  <img src="https://img.shields.io/badge/Platform-Android%20%7C%20Linux-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android and Linux" />
  <img src="https://img.shields.io/badge/Approach-Offline--First-2563eb?style=for-the-badge" alt="Offline first" />
</p>

<p>
  <a href="#-overview">Overview</a> ·
  <a href="#-features">Features</a> ·
  <a href="#-architecture">Architecture</a> ·
  <a href="#-project-structure">Project Structure</a> ·
  <a href="#-getting-started">Getting Started</a> ·
  <a href="#-roadmap">Roadmap</a>
</p>

<img src="https://readme-typing-svg.demolab.com?font=JetBrains+Mono&weight=600&size=16&pause=1200&color=94A3B8&center=true&vCenter=true&width=650&lines=Less+distraction.+More+focus.;One+ecosystem.+Multiple+platforms.;Technology+that+supports+learning." alt="Less distraction. More focus. One ecosystem. Multiple platforms." />

</div>

---

## 📌 Overview

**Foxus Launcher** is an evolving **Student Focus OS** project. Its goal is to turn everyday devices into structured, student-oriented environments that make learning easier and digital distractions less intrusive.

The project is designed to grow beyond a conventional Android launcher. Its long-term direction brings together a native Android experience, a supporting web workspace and a Linux-based student environment under a shared set of configuration rules.

> [!IMPORTANT]
> Foxus Launcher is under active development. The feature lists and roadmap below describe the intended scope; they are not a claim that every feature is already implemented.

### The idea

| 📵 Less distraction | 📚 Learning first | ⚙️ User control | 🌐 Cross-platform |
|:---:|:---:|:---:|:---:|
| Reduce unnecessary interruptions | Prioritize educational workflows | Keep core settings local | Share policies across devices |

---

## 🎯 Project Objectives

- Build a clean, customizable Android launcher for students.
- Make study sessions and focus schedules easier to manage.
- Support configurable application and content restrictions.
- Keep essential features usable without a permanent network connection.
- Store configuration and study data locally where practical.
- Create a shared rules format for Android and Linux.
- Keep the architecture modular, testable and maintainable.

---

## ✨ Features

The following sections describe the planned feature set. Checkboxes should be updated as features are implemented and tested.

### 📱 Android Launcher

- [ ] Customizable home screen
- [ ] Application drawer and application search
- [ ] Favourite application dock
- [ ] Application folders
- [ ] Gesture navigation
- [ ] Widget support
- [ ] Icon-pack and icon customization
- [ ] Multiple home-screen layouts

### 🧠 Focus & Study Management

- [ ] Timed focus sessions
- [ ] Persistent session recovery
- [ ] Scheduled application restrictions
- [ ] Individual application rules
- [ ] Category-based restrictions
- [ ] Study progress dashboard
- [ ] Session history and statistics

### 📺 Educational Content Controls

- [ ] Educational YouTube channel allowlist
- [ ] Approved video identification
- [ ] Shorts filtering
- [ ] Configurable recommendation filtering
- [ ] Focus Shield overlays
- [ ] Custom sticker collection

### 🎨 Theme & Personalization

| Theme | Visual direction |
|:--|:--|
| Matte Graphite | Restrained dark surfaces |
| AMOLED Black | Deep black interface |
| Soft Light | Bright, minimal surfaces |
| Matte Sage | Muted natural green |
| Midnight Blue | Deep blue palette |
| Warm Sand | Warm neutral palette |
| Monochrome | Black-and-white interface |
| Grayscale | Neutral grey palette |
| Matte Lavender | Muted purple palette |
| Forest Slate | Dark nature-inspired palette |

Planned customization includes typography, spacing, grid dimensions, dock appearance, icon packs and custom colour palettes.

---

## 🏛️ Architecture

Foxus is planned as three cooperating components:

| Component | Main responsibility |
|:--|:--|
| **Web workspace** | Development interface and supporting web application |
| **Android launcher** | Native launcher experience and permitted focus controls |
| **Student Linux OS** | Desktop-oriented educational environment |

### Shared rules, platform-specific execution

The core architectural principle is to define policies once and let each platform interpret them using its own native capabilities.

```text
                    FOXUS ECOSYSTEM
                           │
                    SHARED CONFIGURATION
                           │
                       rules.json
                           │
              ┌────────────┴────────────┐
              │                         │
         ANDROID CLIENT             LINUX CLIENT
              │                         │
       ┌──────┼──────┐           ┌──────┼──────┐
       │      │      │           │      │      │
      Apps  Study  Content     Packages Domains Study
       │      │      │           │      │      │
       └──────┴──────┘           └──────┴──────┘
              │                         │
       FOXUS LAUNCHER             STUDENT DESKTOP
```

### Example shared configuration

```json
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
```

The schema is illustrative. A production implementation should define validation, defaults, version migration and platform-specific handling.

---

## 🧰 Technology Stack

The repository's web workspace and intended native components use different technologies for different responsibilities.

<p align="center">
  <img src="https://img.shields.io/badge/React-19-20232A?style=flat-square&logo=react" alt="React 19" />
  <img src="https://img.shields.io/badge/TypeScript-3178C6?style=flat-square&logo=typescript&logoColor=white" alt="TypeScript" />
  <img src="https://img.shields.io/badge/Vite-646CFF?style=flat-square&logo=vite&logoColor=white" alt="Vite" />
  <img src="https://img.shields.io/badge/TanStack_Start-EF4444?style=flat-square" alt="TanStack Start" />
  <img src="https://img.shields.io/badge/Tailwind_CSS-06B6D4?style=flat-square&logo=tailwindcss&logoColor=white" alt="Tailwind CSS" />
  <img src="https://img.shields.io/badge/Kotlin-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/Android_SDK-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android SDK" />
  <img src="https://img.shields.io/badge/Gradle-02303A?style=flat-square&logo=gradle" alt="Gradle" />
  <img src="https://img.shields.io/badge/Node.js-339933?style=flat-square&logo=nodedotjs&logoColor=white" alt="Node.js" />
  <img src="https://img.shields.io/badge/JSON-000000?style=flat-square&logo=json&logoColor=white" alt="JSON" />
</p>

| Technology | Intended role |
|:--|:--|
| React 19 | Web user interface |
| TypeScript | Web application logic |
| Vite | Frontend build tooling |
| TanStack Start | Web application framework |
| Tailwind CSS 4 | Interface styling |
| Kotlin | Native Android implementation |
| Android SDK | Android platform APIs |
| Gradle | Android build automation |
| PGlite | Local database engine |
| Node.js | JavaScript runtime and server-side tooling |
| JSON | Shared configuration format |
| Python / Shell | Linux-side utilities and integration |

> The exact Android modules, dependencies and build configuration should be verified inside `android/` before attempting a native build.

---

## 📂 Project Structure

The tree below reflects the repository layout described for this project. Subdirectories and files may change as development progresses.

```text
Foxus_Launcher/
│
├── android/                  # Native Android project
│   └── ...                   # Gradle modules and Android source
│
├── src/                      # Web application source
│   └── ...                   # Components, routes and application logic
│
├── public/                   # Public static assets
│   └── ...                   # Images, icons and other assets
│
├── server/                   # Server-side functionality
│   └── ...                   # Server modules
│
├── migrations/               # Database migrations
│   └── ...                   # Migration files
│
├── scripts/                  # Development and utility scripts
│   └── ...                   # Automation helpers
│
├── screenshots/              # Project screenshots
│   └── ...                   # UI previews
│
├── artifacts/                # Supporting project resources
│   └── ...                   # Generated or reference artifacts
│
├── package.json              # Project scripts and dependencies
├── package-lock.json         # Locked npm dependency tree
├── vite.config.ts            # Vite configuration
├── tsconfig.json             # TypeScript configuration
└── README.md                 # Project documentation
```

---

## 🚀 Getting Started

### Prerequisites

- Git
- Node.js version compatible with the project dependencies
- npm
- Java JDK required by the Android Gradle configuration
- Android SDK for native Android builds

### 1. Clone the repository

```bash
git clone https://github.com/king-k30753577/Foxus_Launcher.git
cd Foxus_Launcher
```

### 2. Install dependencies

```bash
npm install
```

### 3. Start the development server

```bash
npm run dev
```

### 4. Create a production build

```bash
npm run build
```

> [!NOTE]
> The repository's production build command is described as also executing database migrations. Review the scripts in `package.json` and configure the required environment and database settings before running it.

### 5. Preview the production build

```bash
npm run preview
```

---

## 📲 Building the Android Application

A web build and an Android APK are different outputs. The Android app must be built through its native Gradle project.

```bash
cd android
```

On Linux or macOS, if the Gradle wrapper is present:

```bash
./gradlew assembleDebug
```

On Windows:

```bat
gradlew.bat assembleDebug
```

The APK is commonly generated under:

```text
app/build/outputs/apk/debug/
```

The exact output path depends on the module and Gradle configuration.

For release distribution, configure a secure signing setup and build a signed APK or Android App Bundle. Do not commit signing keys, passwords or other credentials.

---

## 🔌 Multi-Language Integration

There is no need to translate every part of Foxus into one programming language. Keep each component in the technology that best supports its role, and connect components through defined interfaces and shared data formats.

| Layer | Suitable technology | Integration approach |
|:--|:--|:--|
| Web interface | React + TypeScript | Web application |
| Android application | Kotlin | Native Android APIs |
| Shared policy | JSON | Validated configuration |
| Linux integration | Python + Shell | System utilities |
| Local persistence | Project-selected database | Repository/data layer |
| Optional services | Node.js | API or background services |

**Recommended approach:** version the shared configuration schema, validate it on every platform, and keep platform-specific enforcement separate from common policy definitions.

---

## 🧪 Code Quality & Testing

Run the checks supported by the repository:

| Command | Purpose |
|:--|:--|
| `npm run typecheck` | TypeScript validation |
| `npm run lint` | Linting and code-quality checks |
| `npm test` | Automated tests |
| `npm run build` | Production build verification |

A successful web build does not verify Android compilation or device behaviour. Test native functionality separately on supported Android versions and devices.

---

## 🗺️ Roadmap

The roadmap is a development plan, not a statement of completed functionality.

| Phase | Milestone | State |
|:--:|:--|:--:|
| 01 | Android launcher foundation | Planned |
| 02 | Application drawer and management | Planned |
| 03 | Theme engine and customization | Planned |
| 04 | Focus timer and session recovery | Planned |
| 05 | Application restriction engine | Planned |
| 06 | Educational YouTube controls | Planned |
| 07 | Focus Shield and overlays | Planned |
| 08 | Productivity dashboard | Planned |
| 09 | Shared JSON configuration | Planned |
| 10 | Linux Student OS integration | Planned |
| 11 | Compatibility and reliability testing | Planned |
| 12 | Production release | Planned |

---

## 🔐 Security, Privacy & Platform Limitations

Foxus aims to keep essential focus functionality available offline and minimize unnecessary access to personal data.

- Request only permissions required by implemented features.
- Keep sensitive configuration local where practical.
- Validate imported rules and configuration files.
- Never commit credentials or signing secrets.
- Explain permission usage clearly.
- Provide a documented recovery path for restriction failures.

### Android limitations

Android restricts what ordinary applications and launchers can control. In particular:

- A standard launcher cannot guarantee unbreakable device locking.
- Accessibility-based detection is not equivalent to system-level enforcement.
- Overlay functionality requires the relevant permission.
- YouTube interface changes can affect content-filtering compatibility.
- Device Owner capabilities require appropriate device provisioning.

Enforcement must be designed around documented Android APIs, granted permissions and a safe recovery mechanism.

---

## 🤝 Contributing

Technical contributions, bug reports and improvement suggestions are welcome.

1. Review the existing module structure before changing code.
2. Keep changes focused and modular.
3. Avoid unnecessary dependencies.
4. Run relevant checks before submitting.
5. Document new behaviour and known limitations.
6. Include reproduction steps and relevant logs in bug reports.

---

## 📄 License

**No open-source license has been specified yet.**

Until a license is added to the repository, do not assume that the project permits unrestricted reuse, modification or redistribution.

---

<div align="center">

## The vision behind Foxus

### LESS DISTRACTION. MORE FOCUS. BETTER LEARNING.

**FOXUS LAUNCHER** · Student Focus OS

<a href="https://github.com/king-k30753577/Foxus_Launcher">
  <img src="https://img.shields.io/badge/Explore%20the%20Repository-181717?style=for-the-badge&logo=github&logoColor=white" alt="Explore the repository on GitHub" />
</a>

<br/><br/>

<sub>Built with purpose for a better learning experience. 📚</sub>

<img src="https://capsule-render.vercel.app/api?type=waving&color=0:64748b,50:334155,100:111827&height=100&section=footer" width="100%" alt="" />

</div>
