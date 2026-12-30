# Adding a mechanism

Don't start from nothing. Copy the closest mechanism and change it.

## 1. Pick one to copy

| Your mechanism | Copy |
|---|---|
| Spins: intake, feeder, shooter | `roller` |
| Moves up and down | `elevator` |
| Rotates around a pivot: arm, wrist | `arm` |
| Slides in and out | `slide` |

**Using it as it is?** Skip to step 3.

## 2. Copy and rename it

This example turns a copy of the roller into a shooter.

1. Copy the `roller` folder and name the copy `shooter`.
2. Rename the five files, such as `Roller.java` to `Shooter.java`.
3. Right-click the new folder and choose **Find in Folder**. Turn on **Match Case** and **Use Regular Expression** (the `Aa` and `.*` buttons). Then do these three replacements:

   | Find | Replace with |
   |---|---|
   | `\bRoller` | `Shooter` |
   | `\broller` | `shooter` |
   | `\bROLLER` | `SHOOTER` |

   The `\b` means "start of a word". Without it, the word `controller` would change too.

   **Copying the elevator, arm or slide?** Some WPILib names change by accident. In your new files, change them back to `ElevatorSim`, `ElevatorFeedforward` and `ArmFeedforward`.
4. Add `SHOOTER` to `CanIds.java` with an ID nobody else uses.
5. In `RobotContainer.java`, copy these lines and change the copies to `shooter`:
   - the four `import` lines for the roller
   - `private final Roller roller;`
   - the three lines with `new Roller`: one each for the real robot, simulation and replay

**You'll know it worked when** the project builds.

## 3. Enter your numbers

In the constants file, start with `Physical`. The simulator and the first gains are worked out from these.

- **Gear ratio** is motor turns for one turn of the mechanism. A 12 tooth gear driving a 60 tooth gear is 60 ÷ 12 = 5.
- Check the lowest and highest positions. The motor controller uses them as soft limits.

## 4. Test it in simulation

Connect a button in `RobotContainer.java`, then simulate. Graph the goal and the real position in AdvantageScope. Follow [Tuning](tuning.md) if it doesn't reach the goal.

## 5. Test it on the robot

Do this with the robot on blocks and one person ready to disable it.

1. Move the mechanism to its starting position **before** you turn the robot on.
2. With the robot disabled, move it by hand. The position should go **up** as it moves up, out, or counterclockwise. If it goes down, change `INVERTED`.
3. Measure a real position and compare it to AdvantageScope. If it is wrong, check the gear ratio.
4. Set `MaxVelocity` low, then try a small move.
5. Check that it stops at both soft limits.

## Using two mechanisms together

Combine commands like this:

```java
Commands.sequence(
    elevator.goToHeight(ElevatorConstants.Setpoints.HIGH)
        .until(elevator::atGoal)
        .withTimeout(2.0),
    roller.eject().withTimeout(1.0));
```

**Always add a timeout when you wait for something.** Without one, a broken sensor can freeze your auto for the whole match.

## Removing a mechanism

1. Delete its folder.
2. Delete its lines in `RobotContainer.java` and its ID in `CanIds.java`.
3. If you delete the roller, also remove it from `Autos.java`.
4. In `RobotSimTest.java`, delete the lines that check it. If a test only checks that mechanism, delete the whole test. Otherwise keep the line with the test's name.

Then build. The errors will point to anything you missed.

The elevator and slide are almost the same code. If you fix a bug in one, check the other.
