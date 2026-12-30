# The big dumper

The big dumper is a complete example robot. It collects balls, holds a lot of them in a **hopper** (a big bin), then aims and shoots them all. It shows how several mechanisms work together.

It is based on [Team 6721's robot](https://github.com/frc6721/RebuiltCode2026) from the 2026 game, REBUILT. The goal in that game was called the **hub**.

> **This code worked on Team 6721's 2026 robot** on December 30, 2026: driving, collecting, shooting, aiming and autos. If your robot is different, or was taken apart since then, do [the checks in step 6](#6-before-you-use-a-real-robot) first.

## 1. Try it

1. In [`Constants.java`](../src/main/java/first/robot/Constants.java), check that `ROBOT` is `RobotType.BIG_DUMPER`. This branch already sets it.
2. Simulate the robot, as in [step 2 of the README](../README.md#2-drive-it-in-simulation).
3. Press **X**. This tells the robot it is touching our hub.
4. Hold **S** for about half a second to drive away from the hub.
5. Hold **→** for about half a second, so the robot isn't aimed anymore.
6. Before the next step, guess which parts will start first.
7. Hold **U** to aim and shoot.

**You'll know it worked when** the back of the robot turns toward the hub, and `Feeder/VelocityRpm` goes up in AdvantageScope after `Flywheel/VelocityRpm` does.

| Key | What it does | On an Xbox controller |
|---|---|---|
| W A S D | Drive | Left stick |
| ← → | Turn | Right stick |
| O (hold) | Collect balls | Right trigger |
| Q (hold) | Spit balls out | Left trigger |
| K | Slide the intake in | A |
| L | Slide the intake out | B |
| U (hold) | Aim at the hub and shoot | Right bumper |
| J (hold) | Shoot at one speed, without aiming | X |
| X | Tell the robot it is touching our hub | D-pad down |
| C | Reset which way is forward | D-pad left |

There are also autos named **Motor Check**. Each turns one motor slowly, and is only for a robot on blocks.

There are two autos for matches: **Shoot** and **Shoot Collect Shoot**. They both start with the back of the robot touching the middle of our side of the hub.

## 2. See it in 3D

AdvantageScope can show the robot, its moving intake, and the path a ball would take.

1. Choose **Use Custom Assets Folder** in AdvantageScope's menu, and pick this project's `assets` folder. [AdvantageScope's guide](https://docs.advantagescope.org/more-features/custom-assets) shows where it is.
2. Open AdvantageScope's settings and set **Coordinate System** to **Center/Red (Systemcore)**. If you skip this, the robot shows up in the wrong place.
3. Open a **3D Field** tab and pick the 2026 field.
4. Drag in these values:

   | Value | Show it as |
   |---|---|
   | `RealOutputs/Odometry/Robot` | Robot, using the **Big Dumper** model |
   | `RealOutputs/BigDumper/ModelParts` | Component (drop it on top of the robot) |
   | `RealOutputs/BigDumper/BallPath` | Trajectory |

The ball path is a guess. It ignores air, and it assumes the robot isn't moving. Don't tune a real robot with it.

## 3. The parts

Each part is a folder in [`subsystems`](../src/main/java/first/robot/subsystems), with the same five files as the roller.

| Folder | What it does | Motors |
|---|---|---|
| `intakeslide` | Slides the intake out and in | 1 NEO |
| `intakeroller` | Pulls balls in | 2 NEOs |
| `hopper` | Moves balls toward the feeder | 1 NEO |
| `feeder` | Pushes balls into the flywheel | 2 NEOs |
| `flywheel` | Spins fast to throw balls | 2 NEO Vortexes |

These files connect the parts:

- [`BigDumperContainer.java`](../src/main/java/first/robot/BigDumperContainer.java) creates the parts and sets up the buttons.
- [`BigDumperCommands.java`](../src/main/java/first/robot/commands/BigDumperCommands.java) has the actions that use more than one part.
- [`BigDumperAutos.java`](../src/main/java/first/robot/autos/BigDumperAutos.java) has the autos.
- [`Hub.java`](../src/main/java/first/robot/util/Hub.java) knows where the hub is and how to face it.

## 4. How a shot works

Open `BigDumperCommands.java` and find `aimAndShoot`. It starts four things at the same time:

1. **Aim.** The robot turns until its back, where the shooter is, points at the hub. You can still drive with the left stick.
2. **Spin up.** The flywheel speeds up. Farther shots need more speed.
3. **Feed.** The feeder and hopper wait until the flywheel is fast enough and the robot is aimed. After 2 seconds (4 while `SLOW_FOR_FIRST_TESTS` is on) they feed anyway, so one bad sensor can't stop you from scoring.
4. **Squeeze.** After 1.5 seconds, the intake gently pushes in to move the last balls toward the feeder.

The robot knows where it is by counting wheel turns. When wheels slip, that gets less accurate, and so does the aim. To fix it, touch the hub again and press down on the D-pad. If the robot is lost, use the shot that doesn't aim.

## 5. Tune the shots

You can change the first two numbers live. [Tuning](tuning.md) shows how. The last one is in [`FlywheelConstants.java`](../src/main/java/first/robot/subsystems/flywheel/FlywheelConstants.java).

- `Flywheel/TrimRpm` is added to every shot. Raise it if they all fall short.
- `Flywheel/FixedShotRpm` is the speed of the shot that doesn't aim.
- `ShotTable` lists a speed for each distance. The code picks a speed in between for distances between two rows.

Our table is Team 6721's. To make your own:

1. Park at a distance you have measured, from the center of the robot to the center of the hub.
2. Change `TrimRpm` until shots go in.
3. Write down the distance and `RealOutputs/Flywheel/GoalRpm`. That speed already includes the trim.
4. Do the same at a few more distances.
5. Put your numbers in `ShotTable`, and set `TrimRpm` back to 0. The table's distances are in inches.

## 6. Before you use a real robot

Stop and ask a mentor to check this list with you. For Team 6721's robot, use the longer [test plan](validation/test-plan.md) instead.

1. Finish [Swerve setup](swerve-setup.md) first.
2. Compare the CAN IDs in [`CanIds.java`](../src/main/java/first/robot/CanIds.java) with the robot. On this branch they are Team 6721's.
3. Check that `ROBOT` matches the robot you are deploying to. The wrong choice runs the wrong motors.
4. Put the robot on blocks. Test one mechanism at a time, and check that each motor turns the right way.
5. Slide the intake all the way **in** before you turn the robot on. The motor only knows how far it has moved since then.
6. Keep everyone away from the back of the robot. Balls come out there.
7. Test autos in an open space. The robot drives in straight lines and can't steer around things.

## 7. Keep only one robot

When you know which robot you want, delete the other one. Then there is less code to read.

**Keeping the big dumper?** Finish [Swerve setup](swerve-setup.md) first, because the autos that measure the drivetrain are in `Autos.java`. Then delete:

- the `roller`, `elevator`, `arm` and `slide` folders
- `RobotContainer.java`, `Autos.java` and `RobotSimTest.java`

**Keeping the starter robot?** Delete:

- the five folders in [the parts table](#3-the-parts)
- `BigDumperContainer.java`, `BigDumperCommands.java`, `BigDumperAutos.java`, `Hub.java` and `BigDumperView.java`
- `BigDumperSimTest.java` and `BallPathTest.java`
- the `assets/Robot_BigDumper` folder

Then do these for either robot:

1. In `Constants.java`, set `ROBOT` to the robot you kept. Delete the other name from `RobotType`.
2. In `Robot.java`, delete the `case` line for the robot you removed.
3. In `CanIds.java`, delete the IDs you don't use.

**You'll know it worked when** the project builds.
