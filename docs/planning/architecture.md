# Architecture plan

**Status: approved, and being built.** As of December 29, 2026, the swerve drive, four mechanisms and three autos work in simulation. Nothing has run on a real robot. See [Build order](#build-order) for what is left. The facts behind this plan, with links, are in [research.md](research.md).

## The idea in one minute

- Start from AdvantageKit's released Skeleton project and port its 2027 swerve code into it.
- Give every mechanism the same five files, so learning one teaches you all of them.
- Use Commands v2 on `main`. Make a Commands v3 copy later, on its own branch.
- Leave PathPlanner out until it supports the beta. Use simple autos until then.
- Log every sensor, and make every goal and gain changeable while the robot runs.
- Everything runs in simulation. Hardware is only needed to tune and to test.

## Folder tree

```text
circle-city-2027-ri3d/
├── README.md                    The path a new student follows
├── AGENTS.md                    Instructions for AI tools (the only full copy)
├── CLAUDE.md                    One line that imports AGENTS.md
├── LICENSE
├── AdvantageKit-License.md      Required, because we reuse their swerve code
├── build.gradle                 Build settings, from the Skeleton project
├── simgui-ds.json               Keyboard controls for the simulator
├── vendordeps/                  One file per library, with exact versions
├── .github/
│   ├── copilot-instructions.md  Three lines for Copilot tools that can't read AGENTS.md
│   └── workflows/build.yml      Builds the code on every push
├── docs/                        The pages we write (listed below)
└── src/main/java/first/robot/
    ├── Robot.java               Starts logging and runs the commands
    ├── RobotContainer.java      Creates subsystems and connects buttons to commands
    ├── Constants.java           Chooses real robot, simulation or log replay
    ├── CanIds.java              Every CAN ID on the robot, in one list
    ├── autos/
    │   ├── Autos.java           The list of autos. The only file that may use PathPlanner.
    │   └── DriveToPose.java     Drives in a straight line to a spot on the field
    ├── commands/
    │   ├── DriveCommands.java   Joystick driving and drivetrain tuning
    │   └── Superstructure.java  Commands that use more than one mechanism
    ├── subsystems/
    │   ├── drive/               Swerve, from AdvantageKit's template
    │   ├── roller/              Spins: intakes, feeders, shooters. Read this one first.
    │   ├── elevator/            Moves up and down
    │   ├── slide/               Moves in and out
    │   ├── arm/                 Rotates around a pivot
    │   └── vision/              Finds the robot's position using AprilTags
    └── util/
        ├── Tuning.java          Makes numbers you can change live
        └── ...                  Small helpers from the template
```

`src/test/java/first/robot/RobotSimTest.java` drives the whole simulated robot every time the project builds. `Superstructure.java` and `vision/` are not written yet.

**Why one `CanIds.java`?** Two devices with the same ID is a common mistake, and a single list makes it easy to spot. The alternative is keeping IDs in each mechanism's constants, which hides duplicates.

## The subsystem pattern

Each mechanism is one folder with five files:

| File | What goes in it | What never goes in it |
|---|---|---|
| `ElevatorIO.java` | The list of sensor readings and motor actions | Any real code |
| `ElevatorIOSpark.java` | SPARK MAX setup, reading sensors, sending voltage | Decisions about where to move |
| `ElevatorIOSim.java` | The same actions, using WPILib's physics simulation | Anything from REVLib |
| `Elevator.java` | How it moves, plus its commands | Motor controller code |
| `ElevatorConstants.java` | Every number, in four sections | CAN IDs (see `CanIds.java`) |

To see the pattern, read the [`roller`](../../src/main/java/first/robot/subsystems/roller) folder first, then [`elevator`](../../src/main/java/first/robot/subsystems/elevator).

### Constants files

Every mechanism's constants file has the same four sections, in the same order:

| Section | What it holds | Can it change live? |
|---|---|---|
| `Physical` | What you built: motor, gear ratio, weight, size. The simulator uses these. | No |
| `Motor` | Motor direction and current limit | No |
| `Setpoints` | Where it should go, and how close is close enough | Yes |
| `Gains` | How it gets there: PID, feedforward and speed limits | Yes |

- **Each number is typed once.** The simulator and the real robot read the same gear ratio. First guesses for `kV` and `kG` are worked out from `Physical`, so they stay right when the gear ratio changes.
- **Gains can have two values,** one for the real robot and one for simulation, side by side on one line.
- **Swerve adds a `Corner` for each wheel.** It holds that wheel's CAN IDs, encoder port, offset and position, so everything about one corner is in one place.

### Live tuning

`Tuning.number(...)` makes a goal, and `Tuning.gain(...)` makes a gain or a limit. Both appear under "Tunables" in AdvantageScope, where you can change them while the robot runs. AdvantageKit logs each change, so log replay uses the same numbers.

- **Changes are lost when the code restarts.** Copy the good ones into the constants file.
- **Some mistakes are blocked.** Negative gains become 0, and values that aren't real numbers are ignored. Gains that are too big are not blocked.
- **`TUNING_ENABLED` in `Constants.java` turns it off** for competition.

### Choices behind the pattern

**PID runs in our Java code, not on the SPARK MAX.** The same control code then runs on the robot and in simulation, and the IO file stays tiny. The alternative runs faster on the motor controller, but [part of REVLib's own simulation is still wrong in beta-1](https://github.com/wpilibsuite/SystemcoreTesting/issues/425). Swerve is the exception. It keeps the template's approach because steering needs the faster loop.

**Limits live on the SPARK MAX.** The Spark file sets the current limit and the soft limits, which stop the motor at the ends of travel. These still protect the robot if our Java code has a bug. Soft limits only work if the mechanism starts in the right position, so the docs must say that clearly. If a SPARK MAX loses power, it forgets its position. The mechanism then stops and shows an alert.

**Commands only set the goal.** The elevator, arm and slide do their control math in `periodic()`, so they keep holding when a command ends. If the math were inside the command, the motor could get stuck at its last voltage in the middle of an auto.

**Each mechanism's commands live in its own file.** A student only has to open one file to see what the elevator can do. Commands that need two mechanisms go in `Superstructure.java`.

### Should the elevator and linear slide share code?

**No. Keep two separate folders that look almost the same.**

They are nearly the same machine. The main difference is gravity: an elevator needs a constant push to stay up (`kG`), and a level slide doesn't. Sharing code would save about 150 lines. But a beginner would then have to understand a shared parent class before changing anything, and a team with only one of these mechanisms would have to untangle them. With separate folders, a team can copy one and delete the other.

The cost is that a bug fix may need to be made twice. The docs will say so.

## Robot structure

| Thing | Where it lives |
|---|---|
| Commands for one mechanism | In that mechanism's class |
| Commands for several mechanisms | `commands/Superstructure.java` |
| Button bindings | `RobotContainer.java`, in one method |
| Autos | `autos/Autos.java` |
| Settings for one mechanism | Its own `...Constants.java` |
| Robot-wide settings | `Constants.java` and `CanIds.java` |

**Use `LoggedRobot`, not `LoggedOpModeRobot`.** `LoggedRobot` matches the swerve template and most existing examples. The alternative makes each auto and teleop mode its own class. That is worth watching, but it adds a second new idea in the same year as Systemcore.

**Autos are still picked in the Driver Station.** AdvantageKit's `OpModeChooser` helper does this without changing how our code is organized.

**Every "wait until" gets a timeout.** Without one, a broken sensor can freeze an auto for the whole match.

### Autos without PathPlanner

`Autos.java` starts with three examples, from easy to harder:

1. **Do nothing.** This is the default, so nothing moves by surprise.
2. **Drive forward for two seconds.** It needs no position tracking.
3. **Drive to a spot, run a mechanism, drive back.** It uses `DriveToPose`.

`DriveToPose` moves in a straight line, so it cannot steer around obstacles. That is fine for a first auto. When PathPlanner is ready, its autos are added to the same list and these stay as a backup.

## Vision plan

Both camera systems answer the same question: where is the robot on the field? So both fit behind AdvantageKit's `VisionIO` interface, which already supports them.

```text
PhotonVision (coprocessor) ─► VisionIOPhotonVision ─┐
Camera on Systemcore ───────► VisionIOLimelight ────┼─► Vision ─► Drive
Simulated camera ───────────► VisionIOPhotonVisionSim ┘
```

`Vision` throws away bad readings and sends the good ones to `Drive`. `Drive` never knows which camera they came from. Changing cameras means changing one line in `RobotContainer`.

| | PhotonVision on a coprocessor | Camera on Systemcore |
|---|---|---|
| Our role for it | **Main camera** | **Optional second camera** |
| Extra cost | Coprocessor and camera | Camera only |
| Simulation in the template | Yes | No |
| Biggest risk | We depend on a development build | Still under active development |

**Why PhotonVision first?** We can develop with it in simulation. It also keeps the image processing off the robot controller. If the Systemcore camera works well in testing, we should recommend it as the cheapest starting point for low-budget teams. That would be one of the most useful lessons we could publish.

**The robot must drive with no cameras at all.** Vision only improves its position estimate.

**Test before trusting it:** Limelight's notes describe three field coordinate systems, and only some match WPILib's. Put the robot at a measured spot and check that both cameras report it correctly.

## Branch strategy

| Branch | What it is |
|---|---|
| `main` | Commands v2. This is what teams should copy. |
| `commands-v3` | The same robot in Commands v3, made after the Ri3D build |

They must be separate branches because WPILib does not allow both command libraries in one project.

**The rule: the branches may only differ in command code.** We tested this with the sample elevator:

- The IO, SPARK, simulation and constants files were **identical**.
- Only `Elevator.java` changed: its imports, its class line, one line to register `periodic()`, and its command methods.

Files allowed to differ:

- `Robot.java`, `RobotContainer.java`, `autos/` and `commands/`
- The main class of each mechanism, such as `Elevator.java`
- The command library's vendordep file

To keep them in sync:

1. Fix bugs on `main` first.
2. Merge `main` into `commands-v3`. Never merge the other way.
3. Before finishing, run `git diff --stat main commands-v3` and check that only the files above appear.

The README will link to GitHub's comparison of the two branches, so readers can see v2 and v3 side by side.

## README outline

The README is a path, not a reference. Each step ends with something the student can see working.

1. **What this is**, and who it is for. Includes the "we changed our minds" note about AdvantageKit.
2. **Install.** Links to WPILib's guide, plus the exact versions we use. *You'll know it worked when the project builds.*
3. **Run it in simulation.** *Drive the robot around with your keyboard.*
4. **Look around.** Read the roller folder, about 10 minutes. *Change its speed and see it change.*
5. **Configure your swerve.** Search for `TODO` and fill in your numbers. *Your real robot drives.*
6. **Add a mechanism.** Copy a folder and rename it. *It moves in simulation.*
7. **Make an auto.** Start from the three examples. *The robot moves by itself.*
8. **Prepare for competition.** Use the checklist.
9. **Get help.** Where to ask questions, and how to use AI tools to learn.

Steps 1 to 4 need no robot. Teams that already have a working drivetrain can skip to step 6.

## Documentation plan

**We write** what nobody else can: why we chose something, how our code fits together, and what we learned.

| Page | What it covers |
|---|---|
| `docs/how-the-code-works.md` | The IO pattern, explained using the roller |
| `docs/swerve-setup.md` | Thrifty Swerve Narrow, NEO, Pulsar and encoder notes, in setup order |
| `docs/adding-a-mechanism.md` | Copy, rename, test in simulation, then tune |
| `docs/tuning.md` | Changing numbers live, what each gain does, and the order to tune them |
| `docs/competition-checklist.md` | What to check before a match and before an event |
| `docs/using-ai-to-learn.md` | Free and cheap tools, and how to use them without skipping the learning |
| `docs/lessons-learned.md` | Dated notes: what we tried, what happened, what we would do next time |

The last three pages in this table are not written yet.

**We link to** installation, Java basics, command basics, PID tuning, PhotonVision setup and AdvantageScope. The best page for each is listed in [research.md](research.md#4-best-documentation-for-each-topic).

**Lessons learned get written during the build.** Each entry is three lines, added the same day. That is quick enough to do during a three-day build, and we can turn the best ones into full pages later.

## AI file plan

| File | Size | Purpose |
|---|---|---|
| `AGENTS.md` | 60 lines at most | The only full set of instructions |
| `CLAUDE.md` | 1 line: `@AGENTS.md` | So every version of Claude Code reads it |
| `.github/copilot-instructions.md` | 3 lines | Fills a gap in Copilot |

**Is the Copilot file needed?** Yes, but only a tiny one. [GitHub's support table](https://docs.github.com/en/copilot/reference/custom-instructions-support) shows that Copilot Chat in VS Code reads `AGENTS.md`. Copilot Chat on GitHub.com and in Visual Studio, JetBrains, Eclipse and Xcode does not. The three lines will say:

1. Read `AGENTS.md` first.
2. This is 2027 code: use `org.wpilib`, not `edu.wpi.first`.
3. Ask before changing CAN IDs, current limits or soft limits.

VS Code loads both files, so keeping this one tiny avoids paying for the same text twice.

**What goes in `AGENTS.md`:**

- **Teach:** explain your reasoning, make small changes, link to the docs, and ask students what they expect to happen before running code.
- **2027 traps:** the renamed packages, the new field center, and libraries that were removed. Never copy 2026 code without checking it.
- **The pattern:** five files per mechanism, and no REVLib code outside `...IOSpark.java`.
- **Commands to run:** `./gradlew build` to check the code, and `./gradlew run` to simulate.
- **Safety:** ask before changing CAN IDs, current limits, soft limits or motor directions. Never say that code is tested on a robot unless a person says so.
- **Where to look:** read `docs/adding-a-mechanism.md` before adding a mechanism, and `docs/swerve-setup.md` before changing swerve.

**No path-specific files at first.** Claude and Copilot use different formats for them, so we would have to keep two copies in sync. Linking to normal docs pages works in both tools, and the pages only load when needed.

## Build order

✅ = done, and tested in simulation. The README steps still need a new student to try them. The GitHub build check is set up, but it has not run because the code has not been pushed. Kickoff is January 9, 2027 at 12:00 pm ET.

### Code: no hardware needed

| # | Step | Target | Done when |
|---|---|---|---|
| 1 | ✅ Skeleton project, build check on GitHub | Dec 30 | It builds and opens in the simulator |
| 2 | ✅ Roller, with all five files | Dec 31 | It spins in simulation |
| 3 | ✅ Swerve port, without PathPlanner | Jan 2 | You can drive it in simulation |
| | **⭐ Smallest useful version** | | **A team could start from this** |
| 4 | ✅ README steps 1 to 5, AI files, license | Jan 3 | A new student can follow it alone |
| 5 | ✅ Elevator, then arm | Jan 5 | Both reach a target in simulation |
| 6 | ✅ Three example autos | Jan 6 | All three run in simulation |
| 7 | ✅ Linear slide | Jan 7 | It reaches a target in simulation |
| | Rest of README: the competition and "get help" steps are left | Jan 7 | Every README step works |
| | **✂️ Cut line: stop adding features on January 7** | | |
| 8 | Vision with PhotonVision | If time allows | Simulated tags correct the robot's position |
| 9 | Camera on Systemcore | If time allows | It reports a measured spot correctly |
| 10 | PathPlanner | Only if released for the beta | One path runs in simulation |

**January 8 is for testing and rest.** Don't update any library that day unless something is broken.

### Hardware: do this at the same time

| Step | Target | Why it can't wait |
|---|---|---|
| 🔧 Solder the 3.3 V jumper on four encoders and label them | Jan 4 | Needed before swerve can steer |
| 🔧 Update Systemcore, SPARK MAX firmware and the Driver Station laptop | Jan 4 | Mismatched versions waste hours |
| 🔧 Get one swerve module steering, then the other three | Jan 5 | This is the first real test of the Pulsar on a SPARK MAX |
| 🔧 Tune swerve on the real drivetrain | Jan 6 to 8 | Simulation can't find wiring mistakes |
| Push our code to GitHub (the repo is already public) | Before Jan 9, noon ET | [Teams may only reuse older code if it was already public](research.md#6-other-things-we-learned) |
| 🔧 Set up the PhotonVision coprocessor | Before step 8 | Real cameras need calibration |
| 🔧 Check both radios and the Driver Station power supply | Jan 8 | On the meeting's to-do list |

🔧 = needs physical hardware

### After kickoff

1. **First hour:** check the new manual for the Pulsar, the motor limit and the field size.
2. **During the build:** copy the closest mechanism folder, change its constants, and add three-line lessons as we go.
3. **After the build:** make the `commands-v3` branch and write up what we learned.

## Biggest risks

| Risk | What we do about it |
|---|---|
| The Pulsar doesn't run on a SPARK MAX | We only find out on January 5. Ask ThriftyBot for help, then switch controllers. A NEO does not fit our module. |
| The Pulsar isn't legal in 2027 | Check the manual in the first hour after kickoff |
| A beta library changes and breaks our code | Save exact versions, and freeze them on January 7 |
| Our swerve changes have a mistake that simulation can't show | Set up one module first, on blocks |
| Five files per mechanism is too much for beginners | Teach the roller first, and ask a new student to try the README |

## Decisions

| Question | Decision |
|---|---|
| AdvantageKit outside the drivetrain | Yes, for every mechanism, for now. This reverses last year's advice, and the README says why. We may later make a simpler branch that only uses it for the drivetrain. |
| Main focus | Logging and live tuning |
| PathPlanner | Left out for now |
| Pulsar on a SPARK MAX | Use it, with no separate bench test. We can get help from ThriftyBot. |
| Swerve module | Thrifty Swerve **Narrow**, with 24:1 steering |
| Steering encoder | The included 3-wire Thrifty encoder, at 3.3 V into Systemcore |
| License | Keep GPLv3. Teams that reuse code from year to year already have to make it public. |
| Commands v3 | A separate `commands-v3` branch, made in the days after the Ri3D build |

### Choices nobody has objected to

| # | Choice | Main alternative |
|---|---|---|
| 1 | Port swerve from source now | Wait for the official template |
| 2 | PhotonVision as the main camera, Systemcore camera optional | Only the Systemcore camera |
| 3 | `LoggedRobot`, with autos picked in the Driver Station | A class for each OpMode |
| 4 | Separate elevator and slide folders | One shared class |
