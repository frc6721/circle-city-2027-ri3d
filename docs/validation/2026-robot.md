# Is this code ready for Team 6721's 2026 robot?

Written December 30, 2026, for the `robot-2026` branch.

## The answer

**Ready to start the [test plan](test-plan.md). Not ready to drive.** No robot has ever run this code.

**What blocks driving:**

1. The robot doesn't have a Systemcore yet. This code can't run on a roboRIO.
2. The 16 motor controllers and the gyro need 2027 firmware (the software inside each device).
3. Simulation can't tell which way a real motor turns, or whether the wiring matches the code.

**Do this first, before anyone removes the roboRIO:** write down every ID, firmware version and steering encoder zero offset. That is [step 0.2](test-plan.md#02-write-down-how-it-is-now). It is the way back if something goes wrong.

**What you must decide or bring:**

- Ask Team 6721 if anything was rewired or taken apart since their code last ran.
- A fuse size for the Systemcore, chosen by a mentor. We found no official one.

**Already answered (December 30):** Team 6721 said yes to changing the wiring and firmware. The last code on the robot was `iri`. The Systemcore is a **Production** unit.

## What each label means

- **Proven in simulation:** a test on a laptop passed. It is not proof about the real robot.
- **Matches 6721's code:** our number equals theirs. The robot itself may have changed since.
- **Needs the robot:** the test plan step that checks it is listed.
- **Mismatch:** we know it is different.
- **Unknown:** we couldn't settle it. What would settle it is listed.

"Their code" means the `iri` branch, commit [`e82508c`](https://github.com/frc6721/RebuiltCode2026/tree/e82508c).

## What was wrong, and is fixed

| Problem | Fix | Commit | Label |
|---|---|---|---|
| CAN IDs were placeholders | Copied from their code. A test fails if two devices share an ID. | `c86e885` | Matches 6721's code (table below) |
| Steering code was for a different module, motor and encoder | Now for the SDS MK4i, with the encoder plugged into the steering SPARK MAX | `3aa30cf` | Matches 6721's code (table below) |
| Gyro code was for the one inside Systemcore | Now the Pigeon 2, ID 37 | `8bac2c5` | Matches 6721's code (table below) |
| The flywheel's current limit (50 A) came from their older branch, and the instant limits were missing | Copied from their code | `bc392bd` | Matches 6721's code (table below) |
| Shot table was from earlier in their season | Copied from `iri` | `fb7ea78` | Matches 6721's code (table below) |
| **Affects every robot:** if a drive motor controller lost power for a moment, the robot thought it had jumped, by over 1 meter in our test | It ignores the jump and shows a warning | `e84e5a0` | Proven in simulation |
| A warning we added went off on a healthy robot in fast turns | It now allows for the motor encoder's delay | `6ad7e10` | Proven in simulation |

Two things were added to make the first day safer:

- **Slow mode** (`42d9d7d`). `SLOW_FOR_FIRST_TESTS` in `Constants.java` limits driving to 1 m/s, turning to 1.5 radians per second (about 86 degrees), and the slide to 0.15 m/s. Set it to `false` to go back to full speed. Do that only in [Part 10](test-plan.md#part-10-speed-it-up).
- **Motor Check autos** (`13d9849`). Each one turns a single motor or pair at 1 volt for 2 seconds or less.

## What only the robot can prove

Every line here is **Needs the robot**.

| What | Why we can't know yet | Step |
|---|---|---|
| Every ID is on the right device | We only read their code | [2](test-plan.md#part-2-powered-but-disabled) |
| Every motor turns the right way, and pairs don't fight | Simulation uses the same settings as the code, so a mistake would look fine | [4](test-plan.md#part-4-one-motor-at-a-time) |
| The four steering offsets | They change if a module is taken apart. Their branches disagree about front right. We use `iri`, the last code on the robot. | [3.1](test-plan.md#31-wheels-by-hand) |
| Wheel spacing is 20.75 by 26 in | [Notes in their code](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L106) describe a 26 inch square frame, which doesn't clearly agree | [1](test-plan.md#part-1-before-power) |
| Wheel size | Wheels wear down | [7.2](test-plan.md#72-distance) |
| The Pigeon is mounted flat, right side up | Their code uses the default mounting, and so does ours | [3.2](test-plan.md#32-gyro-and-mechanisms-by-hand) |
| The slide and flywheel gains | Our slide gains are gentler than theirs and untested on hardware | [6](test-plan.md#part-6-mechanisms-on-blocks) |
| The kicker bar drops | Their code pushes the slide 2 inches farther to drop it. Ours doesn't. | [6.1](test-plan.md#61-slide) |
| Shots go in | Their table was tuned with different voltage settings | [9.2](test-plan.md#92-aim-with-balls) |
| The code is fast enough on a Systemcore | We only timed it on a laptop | [7.1](test-plan.md#71-drive), using `FullCycleMS` |

## What we don't know

Every line here is **Unknown**.

| Question | What would settle it |
|---|---|
| Was anything rewired or taken apart since `iri` last ran? | Ask Team 6721 |
| Does 2026 robot code run on SPARKs with 27.0.1 firmware? | We found no official answer. The [way back](test-plan.md#put-it-back-the-way-it-was) reinstalls the old firmware, so you don't need to know. |
| Does updating a SPARK keep its encoder's zero offset? | REV's [list of saved settings](https://docs.revrobotics.com/brushless/spark-max/parameters.md) doesn't mention it. Compare steps 0.2 and 0.5. |
| Steering gear ratio: 155/7 or 150/7? | Their code says 155/7. [SDS's old code](https://github.com/SwerveDriveSpecialties/Do-not-use-swerve-lib-2022-unmaintained/blob/develop/src/main/java/com/swervedrivespecialties/swervelib/SdsModuleConfigurations.java) says 150/7. Count motor turns for one wheel turn. It does not change how the real robot steers. |
| How late is the gyro compared to the wheels? | In simulation, a delay of 0.04 seconds put the robot's position off by 0.8 m after 6 seconds of fast driving and spinning. With no delay it was 0.03 m. [Part 10](test-plan.md#part-10-speed-it-up) checks the real one. Slow mode is barely affected. |
| Which fuse size for the Systemcore? | Ask a mentor. The [datasheet](https://downloads.limelightvision.io/documents/systemcore_datasheet.pdf) says up to 5.2 A and 18 AWG wire. |

## Every number, compared

### Swerve

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| Drive motor IDs: FL, FR, BL, BR | [8, 2, 5, 4](../../src/main/java/first/robot/CanIds.java#L21) | [8, 2, 5, 4](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L57) | Matches 6721's code |
| Steering motor IDs | [7, 1, 6, 3](../../src/main/java/first/robot/CanIds.java#L22) | [7, 1, 6, 3](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L58) | Matches 6721's code |
| Drive motor and controller | [NEO, SPARK MAX](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L53) | [NEO, SPARK MAX](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L75) | Matches 6721's code |
| Steering motor and controller | [NEO, SPARK MAX](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L54) | [NEO, SPARK MAX](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L100) | Matches 6721's code |
| Drive motor inverted | [No](../../src/main/java/first/robot/subsystems/drive/ModuleIOSpark.java#L87) | [No](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/ModuleIOSpark.java#L101) | Matches 6721's code |
| Steering motor inverted | [Yes](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L85) | [Yes](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L95) | Matches 6721's code |
| Steering encoder | [In the SPARK data port](../../src/main/java/first/robot/subsystems/drive/ModuleIOSpark.java#L78) | [In the SPARK data port](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/ModuleIOSpark.java#L95) | Matches 6721's code |
| Steering encoder inverted | [No](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L88) | [No](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L103) | Matches 6721's code |
| Offset, front left | [−2.726169 rad](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L115) | [−2.726169 rad](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L48) | Matches 6721's code |
| Offset, front right | [−1.520 rad](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L123) | [−1.520 rad (`main` has −2.759878)](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L49) | Matches 6721's code |
| Offset, back left | [−0.0965 rad](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L130) | [−0.0965 rad](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L50) | Matches 6721's code |
| Offset, back right | [−1.020192 rad](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L137) | [−1.020192 rad](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L51) | Matches 6721's code |
| Wheels apart, front to back | [20.75 in](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L36) | [20.75 in (they name it `trackWidth`)](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L30) | Matches 6721's code |
| Wheels apart, left to right | [26 in](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L33) | [26 in (they name it `wheelBase`)](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L31) | Matches 6721's code |
| Wheel radius | [2 in](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L42) | [2 in](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L71) | Matches 6721's code |
| Drive gear ratio | [6.75](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L45) | [6.75](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L73) | Matches 6721's code |
| Steering gear ratio | [155/7](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L51) | [155/7](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L98) | Matches 6721's code |
| Current limits: drive, steering | [40 A, 20 A](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L80) | [40 A, 20 A](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L70) | Matches 6721's code |
| Brake or coast | [Brake](../../src/main/java/first/robot/subsystems/drive/ModuleIOSpark.java#L89) | [Brake](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/ModuleIOSpark.java#L103) | Matches 6721's code |
| Voltage compensation | [12 V](../../src/main/java/first/robot/subsystems/drive/ModuleIOSpark.java#L91) | [12 V](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/ModuleIOSpark.java#L105) | Matches 6721's code |
| Drive kS, kV, kP | [0.1631, 0.1358, 0](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L154) | [0.1631, 0.1358, 0](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L87) | Matches 6721's code |
| Steering kP | [21.99 per turn](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L163) | [3.5 per radian, which is 21.99 per turn](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L110) | Matches 6721's code |
| Turn-to-angle kP, kD | [5.0, 0.5](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L169) | [5.0, 0.5](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L128) | Matches 6721's code |
| Position readings per second | [100](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L91) | [100](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L27) | Matches 6721's code |
| Weight (simulation only) | [37 kg](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L39) | [37 kg](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L135) | Matches 6721's code |
| Top speed, driver | [1 m/s for first tests, then about 4.0](../../src/main/java/first/robot/subsystems/drive/DriveConstants.java#L67) | [4 m/s](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L26) | **Mismatch** |
| Drive encoder smoothing | [REV defaults](../../src/main/java/first/robot/subsystems/drive/ModuleIOSpark.java#L87) | [10 ms period, depth 2](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/ModuleIOSpark.java#L110) | **Mismatch** |
| Gyro | [Pigeon 2, ID 37](../../src/main/java/first/robot/CanIds.java#L31) | [Pigeon 2, ID 37](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/DriveConstants.java#L55) | Matches 6721's code |
| Gyro mounting | [Flat (default settings)](../../src/main/java/first/robot/subsystems/drive/GyroIOPigeon2.java#L41) | [Flat (default settings)](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/drive/GyroIOPigeon2.java#L38) | Matches 6721's code |

### Intake slide

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| ID, motor | [11, NEO](../../src/main/java/first/robot/CanIds.java#L41) | [11, NEO](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L62) | Matches 6721's code |
| Inverted | [No](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L51) | [No](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L25) | Matches 6721's code |
| Gear ratio | [4:1](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L23) | [4:1](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L61) | Matches 6721's code |
| Pinion diameter | [1.5 in](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L29) | [1.5 in](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L70) | Matches 6721's code |
| Travel | [11 in](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L34) | [11 in](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L76) | Matches 6721's code |
| Moving weight | [5 kg](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L26) | [5 kg](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L83) | Matches 6721's code |
| Current limits: smart, instant | [40 A, 55 A](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L54) | [40 A, 55 A](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L284) | Matches 6721's code |
| Brake, 12 V compensation | [Yes](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideIOSpark.java#L32) | [Yes](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/io/RealIntakeIO.java#L67) | Matches 6721's code |
| Soft limits in the controller | [0 to 11 in](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideIOSpark.java#L39) | [None found](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/io/RealIntakeIO.java#L64) | **Mismatch** |
| kP, kD | [20, 0 (gentler)](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L87) | [50, 5](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L199) | **Mismatch** |
| Top speed | [0.15 m/s for first tests, then 0.5](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L93) | [1 m/s](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L213) | **Mismatch** |
| Acceleration | [0.5 m/s² for first tests, then 1.0](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L98) | [2 m/s²](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L222) | **Mismatch** |
| "Fully out" sensor | Not used | [Port 0; sets the position to 11 in](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L86) | **Mismatch** |
| Farthest goal | [11 in (0.28 m)](../../src/main/java/first/robot/subsystems/intakeslide/IntakeSlideConstants.java#L63) | [13 in, to drop the kicker bar](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L175) | **Mismatch** |

### Intake rollers

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| IDs, motors | [9 and 10, NEO](../../src/main/java/first/robot/CanIds.java#L42) | [9 and 10, NEO](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L64) | Matches 6721's code |
| Direction to collect | [9 backward, 10 forward](../../src/main/java/first/robot/subsystems/intakeroller/IntakeRollerConstants.java#L35) | [9 gets −6, 10 does the opposite](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L294) | Matches 6721's code |
| Current limits | [50 A, 60 A](../../src/main/java/first/robot/subsystems/intakeroller/IntakeRollerConstants.java#L41) | [50 A, 60 A](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L286) | Matches 6721's code |
| Brake or coast | [Both coast](../../src/main/java/first/robot/subsystems/intakeroller/IntakeRollerIOSpark.java#L33) | [9 brake, 10 coast](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/io/RealIntakeIO.java#L91) | **Mismatch** |
| Collect power | [3000 RPM (about 6 V)](../../src/main/java/first/robot/subsystems/intakeroller/IntakeRollerConstants.java#L50) | [−6, sent as full power](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/intake/IntakeConstants.java#L294) | **Mismatch** |

### Hopper

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| ID, motor, ratio | [12, NEO, 4:1](../../src/main/java/first/robot/CanIds.java#L44) | [12, NEO, 4:1](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L68) | Matches 6721's code |
| Inverted, brake | [No, brake](../../src/main/java/first/robot/subsystems/hopper/HopperConstants.java#L35) | [No, brake](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/hopper/HopperConstants.java#L26) | Matches 6721's code |
| Current limits | [40 A, 55 A](../../src/main/java/first/robot/subsystems/hopper/HopperConstants.java#L38) | [40 A, 55 A](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/hopper/HopperConstants.java#L54) | Matches 6721's code |
| Feed speed | [1200 RPM (about 10 V)](../../src/main/java/first/robot/subsystems/hopper/HopperConstants.java#L47) | [Full power](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/hopper/HopperConstants.java#L37) | **Mismatch** |

### Feeder

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| IDs, motors, ratio | [13 and 14, NEO, 4:1](../../src/main/java/first/robot/CanIds.java#L45) | [13 and 14, NEO, 4:1](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L75) | Matches 6721's code |
| Direction | [13 normal, 14 inverted](../../src/main/java/first/robot/subsystems/feeder/FeederConstants.java#L36) | [13 normal, 14 opposite](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/feeder/io/RealFeederIO.java#L117) | Matches 6721's code |
| Current limits | [50 A, 80 A](../../src/main/java/first/robot/subsystems/feeder/FeederConstants.java#L39) | [50 A, 80 A](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/feeder/FeederConstants.java#L183) | Matches 6721's code |
| Feed speed | [1175 RPM after gears](../../src/main/java/first/robot/subsystems/feeder/FeederConstants.java#L48) | [4700 RPM before gears (the same)](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/feeder/FeederConstants.java#L126) | Matches 6721's code |
| kS, kV | [0.19, 0.0078 after gears](../../src/main/java/first/robot/subsystems/feeder/FeederConstants.java#L63) | [0.19124, 0.00195 before gears (the same)](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/feeder/FeederConstants.java#L96) | Matches 6721's code |

### Flywheel

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| IDs, motors, controllers | [20 and 21, NEO Vortex, SPARK Flex](../../src/main/java/first/robot/CanIds.java#L47) | [20 and 21, NEO Vortex, SPARK Flex](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/Constants.java#L71) | Matches 6721's code |
| Direction | [20 normal, 21 inverted](../../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java#L52) | [20 normal, 21 inverted](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/io/RealShooterIO.java#L116) | Matches 6721's code |
| Current limits | [60 A, 70 A](../../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java#L55) | [60 A, 70 A](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L166) | Matches 6721's code |
| Coast | [Yes](../../src/main/java/first/robot/subsystems/flywheel/FlywheelIOSpark.java#L31) | [Yes](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/io/RealShooterIO.java#L62) | Matches 6721's code |
| Voltage compensation | [12 V](../../src/main/java/first/robot/subsystems/flywheel/FlywheelIOSpark.java#L33) | [9 V](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/io/RealShooterIO.java#L63) | **Mismatch** |
| kS, kV | [0.28, 0.0019](../../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java#L83) | [0.28, 0.0019](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L98) | Matches 6721's code |
| Fixed shot | [3500 RPM](../../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java#L64) | [3500 RPM](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L185) | Matches 6721's code |
| Shot table, 90 to 171 in | [3200 to 4250 RPM](../../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java#L109) | [The same six rows](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L233) | Matches 6721's code |
| Shot table past 171 in | [Stays at 4250 RPM](../../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java#L115) | [5000 at 220 in, 6000 at 350 in](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L242) | **Mismatch** |
| Closest hub shot allowed | No limit | [138 in, can be turned off](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L203) | **Mismatch** |
| Wait before shooting anyway | [4 s for first tests, then 2 s](../../src/main/java/first/robot/commands/BigDumperCommands.java#L32) | [1.7 s](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/src/main/java/frc/robot/subsystems/shooter/ShooterConstants.java#L191) | **Mismatch** |

### Whole robot

| What | Ours | Team 6721 (`iri`) | Status |
|---|---|---|---|
| Team number | [6721](../../.wpilib/wpilib_preferences.json#L5) | [6721](https://github.com/frc6721/RebuiltCode2026/blob/e82508c/.wpilib/wpilib_preferences.json#L5) | Matches 6721's code |
| CAN port | [`CAN_S2`, chosen for the move to Systemcore](../../src/main/java/first/robot/CanIds.java#L15) | The roboRIO only has one | **Unknown** |

### Why some don't match

These are on purpose. None raises a current limit.

- **Slide:** ours is slower and softer, and the motor controller stops it at both ends by itself.
- **Slide sensor:** without it, the slide must start **all the way in**. In simulation, starting 6 inches (0.15 m) out made it push on its stop with 3.2 volts.
- **Rollers and hopper:** theirs run at a set power. Ours hold a speed.
- **Flywheel voltage:** theirs is limited to 9 volts, and ours to 12. Their feedforward numbers (the base voltage for each speed) are the same as ours. Check the speed in step 6.3 before shooting.
- **Closest shot:** theirs refuses to shoot at the hub from under 138 inches. Our autos shoot from about 106 inches, which is inside their table.
- **Far shots:** we left out their two fastest rows, so a lost robot can't spin the flywheel to 6000 RPM.
- **Encoder smoothing:** REV's 2027 firmware smooths differently, so we kept its defaults.

Their cameras, lights and climber (ID 42) are not used.

## What was tested

Everything here is **Proven in simulation**. REV's library runs its real motor controller firmware in simulation, so these tests use our real motor code. The gears, wheels and wiring are pretend.

The commit tested is `efdd5b5`, unless a row says otherwise. Run any test class with `./gradlew test --tests "*RealCodeSimTest"`, using its name.

| Test | Result |
|---|---|
| `./gradlew build` from a fresh copy, live tuning on | Pass: 47 tests, 2 skipped on purpose |
| The same, live tuning off | Pass: 45 tests, 4 skipped on purpose |
| The same, slow mode off | Pass: 47 tests, 2 skipped on purpose |
| All 16 motor controllers got the right settings (`SparkSettingsTest`) | Pass |
| Slide pushed at 3 volts toward each end (`SparkSettingsTest`) | It stopped at its limits |
| Driving, collecting, both shots, both autos, both alliances (`RealCodeSimTest`) | Pass |
| Spitting balls out (`BigDumperSimTest`, with simpler pretend motors) | Pass |
| Disabled in the middle of a shot | All power cut. It didn't restart when enabled. |
| Battery drops to 7.5 volts | Keeps working |
| Gyro angle is wrong | D-pad left fixes it |
| Gyro unplugged, or a drive motor controller restarts (`BrokenHardwareTest`) | Keeps its position |
| Slide motor loses power or its wire | The slide stops, with a warning |
| Slide starts partly out | It pushes on its stop at 3.2 volts. **Not fixed.** Always start it all the way in. |
| Steering encoder stuck or backward (`SteeringEncoderTest`) | A warning names the right module |
| Three full matches with random buttons (`FULL_MATCHES=3`, `FullMatchTest`) | 24,603 loops. No crash, no errors, none over 20 ms, memory steady at 13 MB. |
| Replayed the log of a two-match run | 43 of 45 outputs were identical. The other two were the same errors in a different order, and console text. |
| Deploy dry run, which contacts no robot | Pass. Every Systemcore file downloaded. |

The replay used a log from `13d9849`. After that, only `6ad7e10` changed robot code, and it changed a warning.

**Breaking it on purpose.** We made 15 mistakes in the code at `6ad7e10`, one at a time, to see if a test noticed. Tests caught 11. Four got through. Two of those were a wrong steering offset and wrong wheel spacing, and `4d9663d` added a test that catches both. The other two each removed a backup that stops motors when the robot is disabled. The robot still cut all power, because other code stops them too.

**Two tests were wrong, not the robot code.** With slow mode off, two tests failed at first:

- The robot's position was off by 0.87 m. The pretend gyro was read two loops late. Without that delay the error is 0.03 m. The test now removes it.
- A wheel was 6 degrees off when driving straight. A hard start had turned the robot 6 degrees, and the wheels were correctly making up for it. The test now checks the direction across the field.

**What the tests can't catch.** The pretend robot uses the same directions, offsets and sizes as the code. If Team 6721's number is wrong for this robot, every test still passes.

## Software versions

Use these together. The source is WPILib's [Systemcore testing page](https://github.com/wpilibsuite/SystemcoreTesting), read on December 30, 2026. Whether they work together on this robot **needs the robot**: steps [0.4](test-plan.md#04-set-up-the-systemcore), [0.5](test-plan.md#05-update-the-motor-controllers) and [3](test-plan.md#part-3-deployed-but-disabled).

| What | Version |
|---|---|
| WPILib | [`2027.1-1.0-beta`](https://github.com/wpilibsuite/allwpilib/releases/tag/v2027.1-1.0-beta) |
| Systemcore image | [`2027.1.0`, release 271](https://github.com/LimelightVision/systemcore-os-public/releases/tag/limelightosr-2027.1.0-beta-release-271). Production units use the beta files. |
| Driver Station | [FIRST Driver Station `v2027.1.0-beta`](https://github.com/wpilibsuite/FirstDriverStation-Public). The NI one does **not** work. |
| REVLib | [`2027.0.0-beta-1`](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/REV.md) |
| SPARK MAX and Flex firmware | [`27.0.1`](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/REV.md) |
| AdvantageKit | [`27.0.0-beta-1`](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/AdvantageKit.md) |
| Phoenix 6 | [`27.0.0-beta-1`](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/CTR-Phoenix.md) |
| Pigeon 2 firmware | [`27.0.x`](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/CTR-Phoenix.md) |

Their code used REVLib 2026.0.5 and Phoenix 6 26.2.0, so its firmware is probably from 2026. Write down the real versions in step 0.2.

## Risks that are left

1. **It is all beta software.** WPILib lists [known problems](https://github.com/wpilibsuite/SystemcoreTesting#known-issues). The storage and USB 3 problems on that list don't affect Production units. Still keep a copy of your logs.
2. **A motor could turn the wrong way.** Do Part 4 before anything else moves.
3. **The slide only knows how far it has moved.** Push it all the way in before every power on.
4. **The shooter feeds even if it isn't ready,** after 4 seconds, or 2 when slow mode is off. Keep people behind the intake side.
5. **It finds its place by counting wheel turns.** If wheels slip, aiming gets worse until you press D-pad down at the hub.
6. **If the Pigeon restarts, its angle goes back to 0.** Point the robot away from the driver and press D-pad left.

## Commits

- `c86e885` Use Team 6721's CAN IDs, and test that no two devices share one
- `7bedb02` Run the big dumper on this branch
- `3aa30cf` Steer with the MK4i's own encoder, using Team 6721's swerve numbers
- `8bac2c5` Use the Pigeon 2 gyro that is on Team 6721's robot
- `bc392bd` Use Team 6721's current limits, including the instant ones
- `fb7ea78` Use the shot table from the end of Team 6721's season
- `5dcb272` Test the real motor code against REV's simulated motor controllers
- `42d9d7d` Add one switch that makes the robot slow for its first tests
- `274117d` Run the big dumper's real motor and gyro code in simulation
- `e84e5a0` Keep the robot's position when a drive motor controller restarts
- `13d9849` Add checks that turn one motor at a time, slowly
- `e6f5875` Add a test that plays whole matches with random buttons
- `6ad7e10` Stop the steering encoder warning from going off in fast turns
- `4d9663d` Test the steering offsets and wheel positions against Team 6721's numbers
- `0031de3` Make the setup pages match Team 6721's robot
- `929ace8` Line up the pretend gyro with the wheels in the tests
- `efdd5b5` Check the wheels against the field in the straight driving test

This report and the test plan come after these.
