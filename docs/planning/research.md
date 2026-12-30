# Research: the 2027 FRC software ecosystem

Everything here was checked on **December 29, 2026**. The 2027 software is in beta and changes daily, so recheck versions before you build on them. The plan that uses this research is in [architecture.md](architecture.md).

**How sure are we?** Each claim falls into one of these groups:

- **Confirmed:** we read it on the linked page or in the source code.
- **Compiled:** we also built it against WPILib `2027.1-1.0-beta` in a temporary folder.
- **⚠️ Unconfirmed:** we could not prove it. Every one of these is listed in [section 5](#5-what-we-could-not-confirm).

Nothing here has been tested on a real robot.

**Words used below**

| Word | Meaning |
|---|---|
| Systemcore | The new robot controller. It replaces the roboRIO. |
| Vendordep | A small JSON file that adds a vendor's library to a robot project. |
| IO pattern | Keeping motor and sensor code in its own file, so a simulated version can be swapped in. |
| Absolute encoder | A sensor that knows its angle as soon as it powers on. |
| Relative encoder | A sensor that only counts how far something has moved since power-on. |
| Duty cycle | A digital signal that shows a value by how long each pulse stays on. |
| Coprocessor | A small second computer on the robot, used here for vision. |

## The short version

1. **Most of what we need is ready.** WPILib, AdvantageKit and REVLib all have matching beta releases.
2. **PathPlanner is not ready, and its current version stops the project from building.** Plan for January 9 without it.
3. **We can port the swerve template now.** Its hardware file needed a one-word fix to compile against the current REVLib.
4. **The included Thrifty encoder works at 3.3 V.** It needs one soldered jumper and a small code change.
5. **The Pulsar on a SPARK MAX looks likely to work, but we found no published proof.** It is a recommended steering motor for our module.

## 1. Compatibility table

| Piece | Version to use | Works with the WPILib beta? | Source | Checked |
|---|---|---|---|---|
| WPILib | `2027.1-1.0-beta` (Dec 19) | This is the beta. Needs Java 25. | [Release](https://github.com/wpilibsuite/allwpilib/releases/tag/v2027.1-1.0-beta) | Dec 29, 2026 |
| Systemcore OS | `2027.1.0-beta`, release 271 (Dec 16) | Yes. `2027.1.1` is out too, but only as a pre-release. Use the "beta" image for beta and production units, and the "alpha" image for alpha units. | [Releases](https://github.com/LimelightVision/systemcore-os-public/releases) | Dec 29, 2026 |
| FIRST Driver Station | `2027.1.0-beta` (Dec 19) | Yes. The old NI Driver Station does not work. | [Releases](https://github.com/wpilibsuite/FirstDriverStation-Public/releases) | Dec 29, 2026 |
| AdvantageKit | `27.0.0-beta-1` (Dec 24) | Yes, but only the Skeleton template is published. | [Releases](https://github.com/Mechanical-Advantage/AdvantageKit/releases) | Dec 29, 2026 |
| AdvantageScope | `27.0.0-beta-2` (Dec 24) | Yes | [Releases](https://github.com/Mechanical-Advantage/AdvantageScope/releases) | Dec 29, 2026 |
| REVLib | `2027.0.0-beta-1` | Yes | [Vendordep JSON](https://software-metadata.revrobotics.com/REVLib-2027.json) | Dec 29, 2026 |
| SPARK MAX firmware | `27.0.1`, using REV Hardware Client 2 | Yes, with REVLib 2027 | [REV beta notes](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/REV.md) | Dec 29, 2026 |
| Commands v2 and v3 | Included with WPILib | Yes, but **a project can only have one of them** | [Commands docs](https://docs.wpilib.org/en/latest/docs/software/commandbased/index.html) | Dec 29, 2026 |
| LimelightLib 2 | Included with WPILib | Yes. This is the code for Systemcore's own vision. | [Vision notes](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/LimelightVision.md) | Dec 29, 2026 |
| PhotonLib | Dev build `v2027.0.0-alpha-2-113-g6b9a99a9` | **Probably.** See the conflict below. | [Dev release](https://github.com/PhotonVision/photonvision/releases/tag/Dev) | Dec 29, 2026 |
| PathPlannerLib | None. Newest is `2027.0.0-alpha-4.1`. | **No. The build rejects it.** | [Vendordep JSON](https://3015rangerrobotics.github.io/pathplannerlib/PathplannerLibSystemCoreAlpha.json) | Dec 29, 2026 |
| ChoreoLib | None. Newest is `2027.0.0-alpha-3`. | **No**, for the same reason | [Releases](https://github.com/SleipnirGroup/Choreo/releases) | Dec 29, 2026 |

WPILib's own summary is the [library compatibility table](https://github.com/wpilibsuite/SystemcoreTesting#third-party-library-compatibility-by-wpilib-version). The libraries officially published for the beta are in [vendor-json-repo](https://github.com/wpilibsuite/vendor-json-repo/tree/main/2027.1-1).

**Where sources conflict**

- **PhotonLib:** the compatibility table says there is no beta version. The Dev vendordep, updated today, says it is built for `2027.1-1`. We trust the vendordep because it is newer and is what the build reads. Treat it as untested. "Dev" is replaced often, so save the exact version in the repo.
- **WPILib 1.1:** a `v2027.1-1.1-beta` tag appeared on December 28 with no release page. GitHub shows no code difference from 1.0. Stay on 1.0 until a release is announced.

**Why PathPlanner breaks the build:** its vendordep still uses an old field called `wpilibYear`. The 2027 build tools stop with an error when they see that field. We read this in the build tool's source (native-utils `2027.16.4`), but did not run a full build to watch it fail.

## 2. Adopt, skip or indifferent

| Topic | Call | Why |
|---|---|---|
| WPILib changelog | **Adopt** | We have no choice, and the [changelog](https://docs.wpilib.org/en/latest/docs/yearly-overview/yearly-changelog.html) is the best list of what broke. Read it before copying any 2026 code. |
| New telemetry API | **Adopt Tunables. Skip Telemetry.** | *Tunables* are values you change from a dashboard. AdvantageKit now [logs and replays them automatically](https://docs.advantagekit.org/whats-new). *Telemetry* publishes values, which AdvantageKit's `Logger` already does for us. Two ways to log would confuse students. |
| Vendor updates | **Adopt**, with exact versions saved in the repo | Old vendordeps do not load. Update on purpose, one library at a time, and run the simulator after each. |
| OpModes | **Skip** as the way we organize code | *OpModes* are separate classes for each auto or teleop mode. WPILib says [`TimedRobot` is still fully supported](https://docs.wpilib.org/en/latest/docs/software/basic-programming/opmodes.html). We keep one useful part: picking the auto in the Driver Station, using AdvantageKit's `OpModeChooser` helper. |
| Camera on Systemcore | **Adopt as an optional second camera** | It only costs a USB camera, which suits our audience. It is also marked as [under active development](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/LimelightVision.md), so the robot must work without it. |

## 3. The six problems

### Problem 1: The swerve template is not released

**Recommendation: port it from source now, on top of the released Skeleton project.**

| | Port now | Start from Skeleton and wait |
|---|---|---|
| Ready by January 9? | Yes, if the port goes well | Only if AdvantageKit releases in time |
| Risk | We may need to redo small parts later | No swerve drive at kickoff |

The [2027 swerve source](https://github.com/Mechanical-Advantage/AdvantageKit/tree/main/template_projects/sources/spark_swerve) is complete. PathPlanner is the only library in it without a beta version.

What we compiled: the swerve module's hardware file and the files it needs, with the PathPlanner lines removed and a stand-in for AdvantageKit's logger.

- **As written, it fails with one error.** `turnSpark` is declared as `SparkBase`, but `getAbsoluteEncoder()` now lives on `SparkMax`.
- **With `turnSpark` declared as `SparkMax`, it compiles.**

**Update:** the whole drivetrain now compiles against the real AdvantageKit and drives in simulation, without PathPlanner.

How to port it safely:

1. Copy from one fixed commit ([`80fc536`](https://github.com/Mechanical-Advantage/AdvantageKit/tree/80fc536/template_projects/sources)) and write that commit in the docs.
2. Keep the copyright headers.
3. Move PathPlanner code out of `Drive.java`, `DriveConstants.java` and `RobotContainer.java`. Leave out `LocalADStarAK.java`.
4. Compare our copy with the official template when it is released.

### Problem 2: PathPlanner is the main blocker

**Recommendation: leave PathPlanner off `main` until it has a beta release. The fallback is simple autos made from Commands v2 and a small "drive to pose" command.**

A *pose* is a position plus a direction. "Drive to pose" steers the robot in a straight line to a pose using three PID controllers: X, Y and rotation. Students already need PID for mechanisms, so it teaches nothing they won't reuse.

What we know:

- The author is [rewriting PathPlanner for 2027](https://github.com/mjansen4857/pathplanner/pull/1193). The pull request was updated today and already builds against the WPILib beta.
- Its checklist shows the app, the library, Commands v2 and v3, and simulation as done. Testing and polish are not done.
- It is still a draft with no release date.

So a release near kickoff is possible, but we should not depend on it. **Do not draw paths in the current version.** The path system is being replaced, so they may not carry over.

To make adding it back easy, only one file (`autos/Autos.java`) should ever mention PathPlanner.

Other options we looked at:

- **Choreo:** has the same build problem.
- **WPILib's own trajectory classes:** the old `SwerveControllerCommand` was removed, so we would have to write more code than "drive to pose" needs.

### Problem 3: The steering encoder

**Decision: use the 3-wire Thrifty Absolute Encoder that comes with the module, wired into Systemcore.**

The wiring needs care because of voltage. This encoder can output up to 5 V, but [Systemcore's analog ports](https://docs.wpilib.org/en/latest/docs/hardware/sensors/analog-inputs-hardware.html) and the [SPARK MAX analog input](https://docs.revrobotics.com/brushless/spark-max/specs/data-port) only accept 0 to 3.3 V.

**Wiring:** solder the encoder's 3.3 V jumper, [power it from 3.3 V](https://docs.thethriftybot.com/electrical/thrifty-absolute-encoder/thrifty-absolute-encoder-1.0.0/setup-guide--getting-set-up--using-with-3-3v), and plug it into a Systemcore analog port. Swerve uses 4 of the 6 ports, which leaves 2 for everything else.

> **Warning:** once the 3.3 V jumper is soldered, never power that encoder from 5 V. ThriftyBot advises against it, and the higher signal could damage a 3.3 V input. Label the ones you solder.

**Code change, called *seeding*:** at startup, read the absolute encoder once and copy that angle into the motor's built-in encoder. After that, steer using the built-in encoder. AdvantageKit [documents the exact steps](https://docs.advantagekit.org/getting-started/template-projects/spark-swerve-template). All of it stays inside `ModuleIOSpark.java`.

Two things to watch for with seeding:

- The steering ratio must be exact (24:1 on the Narrow module), or the wheels slowly drift out of line.
- If a SPARK MAX loses power for a moment, it forgets its angle and must be seeded again.

**Other options:**

| Option | Why we didn't pick it |
|---|---|
| Same encoder into the SPARK MAX, through [REV's breakout](https://www.revrobotics.com/rev-11-1278/) | Needs four extra boards. The encoder runs on 5 V with the jumper **not** soldered. Boards bought before January 2020 cut off the top of the signal. |
| [Thrifty 10-Pin Encoder](https://www.thethriftybot.com/products/thrifty-10-pin-magnetic-encoder) ($44.99 each) | Extra cost. It [plugs straight into a SPARK MAX](https://docs.thethriftybot.com/electrical/10-pin-encoder/latest) with no soldering or seeding, so it is a good upgrade if analog ports run out. We have not confirmed that it fits the module. |
| Steering directly from the SPARK MAX's analog input | We could not confirm how it handles the jump from 360° back to 0°. |

### Problem 4: The Pulsar 775 on a SPARK MAX

**Decision: use it. We have the Narrow module, and we are skipping a separate bench test.** Our team is confident the pairing works and can get help directly from ThriftyBot. We found no published test of it, so the table below still marks it as unproven.

| Question | What we found | Status |
|---|---|---|
| Will it mount? | Yes. ThriftyBot [recommends the Pulsar for steering](https://www.thethriftybot.com/products/thrifty-swerve-narrow-module) on the Narrow module. The versions for a NEO drive motor include the matching steering pinion. | Confirmed |
| Will a SPARK MAX run it? | ThriftyBot only mentions its own Nova controller. The Pulsar uses the standard FRC sensor plug. Another library's authors wrote that it is [wired like a NEO](https://github.com/Yet-Another-Software-Suite/YAMS/blob/master/yams/java/yams/core/motorcontrollers/remote/TalonFXSWrapper.java), but for a different controller (Talon FXS). REVLib has no Pulsar setting. | ⚠️ Likely, not proven |
| What current limit? | The template uses 20 A for steering. ThriftyBot designed the motor for 0 to 40 A. | Start at **20 A** |
| Is it legal? | In the [2026 manual](https://firstfrc.blob.core.windows.net/frc2026/Manual/2026GameManual.pdf), rule R501 lists the Pulsar and Table 8-2 allows it on a motor controller. The 2027 manual comes out at kickoff. | ⚠️ 2027 unknown until January 9 |

**No temperature sensor.** The Pulsar cannot report its temperature, so a SPARK MAX cannot protect it from overheating. The current limit is the only protection. Do not raise it without checking the motor by hand after a few minutes of driving.

**The steering ratio is 24:1** on the Narrow module. The standard Thrifty Swerve is 25:1, so teams copying our code must check which one they have.

**Set up one module first.** Get one wheel steering smoothly in both directions before powering the other three. If the motor stutters or grinds, stop and ask ThriftyBot about sensor wire order and commutation advance (a timing setting).

**If it doesn't work, a NEO is not a backup.** The Narrow module takes one 60 mm motor and one 44 mm motor, and a NEO is too big for the steering spot. The better backup is to keep the Pulsars and change the controller:

| Backup | Notes |
|---|---|
| Talon FXS | Another library [already runs the Pulsar on it](https://github.com/Yet-Another-Software-Suite/YAMS/blob/master/yams/java/yams/core/motorcontrollers/remote/TalonFXSWrapper.java), and its vendor library has a beta release. |
| Thrifty Nova | Made for this motor, but its library [has no beta release yet](https://github.com/wpilibsuite/SystemcoreTesting#third-party-library-compatibility-by-wpilib-version). |

Either one means writing a new module IO file, but `Drive.java` would not change.

### Problem 5: 2026 code does not port cleanly

**Recommendation: do not import last year's project. Start fresh and copy ideas, not files.**

Some changes cause compile errors, which are easy to find. These are the dangerous ones, because **the code still compiles but does the wrong thing**:

| Change | What goes wrong |
|---|---|
| The field's (0, 0) point moved to the center, with +X toward the blue alliance | Old coordinates send the robot to the wrong place |
| The template now flips for the **blue** alliance, not red | Old flipping code is backwards |
| Raw timestamps are in nanoseconds | Times are off by a factor of 1,000 or more |
| `Rotation2d` angles now wrap around | Code that counted full turns stops working |
| REVLib removed conversion factors and reports rotations | Positions and speeds are off by the gear ratio |

Common renames:

| 2026 | 2027 |
|---|---|
| `edu.wpi.first...` | `org.wpilib...` |
| `SmartDashboard`, `SendableChooser` | Tunables, `Selectable` |
| `LoggedDashboardChooser`, `LoggedNetworkNumber` | Tunables |
| `ChassisSpeeds` | `ChassisVelocities` |
| `autonomousInit()`, `autonomousExit()` | `autonomousStart()`, `autonomousEnd()` |
| `motor.set()` | `motor.setThrottle()` |
| `new SparkMax(id, type)` | `new SparkMax(canPort, id, type)` |

Sources: the [WPILib changelog](https://docs.wpilib.org/en/latest/docs/yearly-overview/yearly-changelog.html), the [AdvantageKit migration guide](https://docs.advantagekit.org/whats-new/migration-guide) and [REV's notes](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/REV.md).

**What to keep from our 2026 repo:** `TODO` comments marking every value a team must change, the numbered swerve setup steps, the "why this matters" notes, and CAN IDs kept together.

**What was too complicated:** the 617-line game piece simulator, the 413-line `RobotState`, the visualizers, and constants files over 200 lines long.

**What to borrow from Rebuilt2026:** a name on every command, a timeout on every "wait until", and one page listing every CAN ID.

### Problem 6: We are changing our advice

**Recommendation: say so plainly in the README, and make the first mechanism very small.**

Suggested wording:

> **We changed our minds.** In 2026 we told rookie teams and teams with few programmers to use AdvantageKit only for the drivetrain. This year we use its IO pattern for every mechanism. The reason is simulation: it lets you test code before the robot is built, which matters most to teams with little robot time. It costs you more files per mechanism. If that feels like too much, plain [command-based code](https://docs.wpilib.org/en/latest/docs/software/commandbased/commands-v2/index.html) is still a good choice, and many strong teams use it.

How we keep it approachable:

- Every mechanism has the same five files, with the same names.
- The roller comes first, because it is the simplest.
- AdvantageKit's new `@GenerateBlank` writes the empty version used for log replay, so students don't have to.
- Our sample elevator needs only two methods in its IO file: read the sensors, and set a voltage.

## 4. Best documentation for each topic

"Out of date" means the page still shows some 2026 information.

**Use the live pages, not the offline copy that installs with WPILib.** The offline copy is older. For example, it still uses the old OpMode method names.

### Getting started

| Read this | When | Status |
|---|---|---|
| [Zero to Robot](https://frcdocs.readthedocs.io/en/latest/docs/zero-to-robot/introduction.html) | First, if you have never set up a robot | Current. It moved to a new site, so old links show a "page moved" notice. |
| [WPILib installation](https://docs.wpilib.org/en/latest/docs/zero-to-motion/wpilib-setup.html) | Setting up a laptop | Current. Has the beta download. |
| [Imaging your Systemcore](https://docs.wpilib.org/en/latest/docs/zero-to-motion/imaging-your-systemcore.html) | Before the first deploy | **Conflicts with the release notes** about unlabeled units. Trust the [release page](https://github.com/LimelightVision/systemcore-os-public/releases). |
| [Installing the Driver Station](https://frcdocs.readthedocs.io/en/latest/docs/zero-to-robot/step-2/first-driver-station-installation.html) | Before you enable a robot | Current, with some gaps |
| [Learn Java](https://dev.java/learn/) | You are new to Java | Current. Not about robots. |
| [Known issues](https://docs.wpilib.org/en/latest/docs/yearly-overview/known-issues.html) | Something breaks and you don't know why | Current |

### Writing robot code

| Read this | When | Status |
|---|---|---|
| [Commands v2](https://docs.wpilib.org/en/latest/docs/software/commandbased/commands-v2/index.html) | Before writing your first mechanism | Current |
| [Commands v3](https://docs.wpilib.org/en/latest/docs/software/commandbased/commands-v3/index.html) and [migrating from v2](https://docs.wpilib.org/en/latest/docs/software/commandbased/commands-v3/migration-guide.html) | After you are comfortable with v2 | Current |
| [What is AdvantageKit?](https://docs.advantagekit.org/getting-started/what-is-advantagekit) | You want to know why there are so many files | Current |
| [Simulation introduction](https://docs.wpilib.org/en/latest/docs/software/wpilib-tools/robot-simulation/introduction.html) | Running code without a robot | Current |
| [Telemetry guide](https://github.com/wpilibsuite/allwpilib/blob/main/telemetry/doc/telemetry.md) and [Tunables guide](https://github.com/wpilibsuite/allwpilib/blob/main/tunables/doc/tunables.md) | Changing values from a dashboard | Current. The [docs site page](https://docs.wpilib.org/en/latest/docs/software/telemetry/telemetry.html) is **out of date**. |
| [OpModes](https://docs.wpilib.org/en/latest/docs/software/basic-programming/opmodes.html) | You are curious about the other structure | Current |

### Drivetrain and mechanisms

| Read this | When | Status |
|---|---|---|
| [Spark Swerve guide](https://docs.advantagekit.org/getting-started/template-projects/spark-swerve-template) | Configuring and tuning swerve | Current |
| [Tuning an elevator](https://docs.wpilib.org/en/latest/docs/software/advanced-controls/introduction/tuning-elevator.html), [arm](https://docs.wpilib.org/en/latest/docs/software/advanced-controls/introduction/tuning-vertical-arm.html) or [flywheel](https://docs.wpilib.org/en/latest/docs/software/advanced-controls/introduction/tuning-flywheel.html) | Your mechanism moves, but not well | The ideas don't change yearly |
| [REVLib docs](https://docs.revrobotics.com/revlib) | Setting up a SPARK MAX | Check against [REV's 2027 notes](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/REV.md) |
| [SPARK MAX data port](https://docs.revrobotics.com/brushless/spark-max/specs/data-port) | Wiring an encoder | Current |
| [ReCalc](https://www.reca.lc/) | Choosing gear ratios | Current |

### Autos, vision and logs

| Read this | When | Status |
|---|---|---|
| [PathPlanner docs](https://pathplanner.dev/home.html) | After its 2027 release | **Out of date:** the app is being rewritten |
| [PhotonVision quick start](https://docs.photonvision.org/en/latest/docs/quick-start/index.html) | Setting up the coprocessor | Use the 2027 Dev image, not the newest stable one |
| [PhotonVision simulation](https://docs.photonvision.org/en/latest/docs/simulation/simulation-java.html) | Testing vision without a camera | ⚠️ Not checked line by line for 2027 |
| [Systemcore vision](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/LimelightVision.md) | Plugging a camera into Systemcore | Current, changes often |
| [AdvantageKit vision template](https://docs.advantagekit.org/getting-started/template-projects/vision-template) | Understanding our vision code | Current |
| [AdvantageScope](https://docs.advantagescope.org/) | Looking at logs and the 3D field | Current |

### AI tools

| Read this | When |
|---|---|
| [Copilot for students](https://docs.github.com/en/copilot/how-tos/copilot-on-github/set-up-copilot/enable-copilot/set-up-for-students) | You want free access. It needs student verification, and activation can take several days. |
| [Which Copilot features read which files](https://docs.github.com/en/copilot/reference/custom-instructions-support) | Changing our AI instruction files |
| [Claude Code instruction files](https://code.claude.com/docs/en/memory) | Same, for Claude |

## 5. What we could not confirm

| ⚠️ Unknown | How to find out | Needs hardware? |
|---|---|---|
| Does a SPARK MAX run a Pulsar 775? | Set up one swerve module first | Yes |
| Is the Pulsar legal in 2027? | Read the manual on January 9 | No |
| Does the PhotonLib Dev build work with the WPILib beta? | Build it, then test with a coprocessor | Yes, for the full test |
| Does Systemcore vision use the same field (0, 0) as WPILib? Limelight's notes list [three coordinate systems](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/LimelightVision.md). | Point a camera at a tag from a measured spot | Yes |
| How much does a camera slow down Systemcore? | Compare loop times with and without it | Yes |
| When will PathPlanner be released? | Watch the [pull request](https://github.com/mjansen4857/pathplanner/pull/1193) | No |

## 6. Other things we learned

- **2027 projects won't build inside a OneDrive folder.** WPILib's build tool stops with an error. Keep the project in a normal folder.
- **A leftover 2026 setting can break 2027 builds.** If `.gradle/gradle.properties` in your home folder points `org.gradle.java.home` at the 2026 Java, the build fails with "Unsupported major.minor version 69.0".
- **There is a motor limit in 2027.** FIRST's [rule preview](https://www.firstinspires.org/community-blog/2026-event-robot-rule-preview-for-2027-season-part-1) sets a maximum of 18. Swerve uses 8, which leaves 10.
- **Do not trust REVLib's simulated current limit yet.** In beta-1, the smart current limit [can stop working in simulation](https://github.com/wpilibsuite/SystemcoreTesting/issues/471), and [MAXMotion is still wrong](https://github.com/wpilibsuite/SystemcoreTesting/issues/425). Our plan uses WPILib's simulation classes for mechanisms instead.
- **Teams may not need to buy a gyro.** The swerve template uses the one inside Systemcore by default.
- **Our code must be public before kickoff for teams to reuse it.** In the [2026 manual](https://firstfrc.blob.core.windows.net/frc2026/Manual/2026GameManual.pdf), rule R303 only allowed code written before kickoff if its source was public by then. We expect the same in 2027, but the new manual isn't out yet.
- **AdvantageKit's license is [BSD](https://github.com/Mechanical-Advantage/AdvantageKit/blob/main/LICENSE).** Teams can reuse it freely if they keep the copyright notice.
- **Kickoff is confirmed** for [January 9, 2027 at 12:00 pm ET](https://www.firstinspires.org/programs/frc/game-and-season).
- **Systemcore orders:** FIRST expected to start [shipping in late December](https://www.firstinspires.org/community-blog/2026-systemcore-shipping-details).
