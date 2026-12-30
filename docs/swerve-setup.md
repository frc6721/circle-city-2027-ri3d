# Swerve setup

Do these steps in order. Skipping one can make the robot spin or drive the wrong way.

**This page is for:** Team 6721's 2026 robot. It has SDS MK4i modules, NEO motors for driving and steering, SPARK MAX motor controllers, and a Pigeon 2 gyro. The `main` branch is for different modules.

> **These numbers worked on Team 6721's 2026 robot** on December 30, 2026. If your robot is different, or a module was taken apart, still do every step here. The [test plan](validation/test-plan.md) has these checks and more, in a safe order.

All the numbers are in [`DriveConstants.java`](../src/main/java/first/robot/subsystems/drive/DriveConstants.java).

## 1. Check the encoder wires

Each module has an **absolute encoder**, a sensor that always knows which way the wheel points. Its wire goes to the data port on top of that module's **steering** SPARK MAX, not to Systemcore.

Check that all four are plugged in and can't get pulled out when the wheel turns.

## 2. Set the CAN IDs

1. Use the REV Hardware Client to give each SPARK MAX its own ID and update its firmware.
2. Put the same IDs in [`CanIds.java`](../src/main/java/first/robot/CanIds.java).
3. Set `DRIVE_BUS` to the Systemcore CAN port your wires use.

## 3. Enter your measurements

In the `Physical` section, set:

- `TRACK_WIDTH_METERS` and `WHEEL_BASE_METERS`: measure between the centers of the wheels.
- `ROBOT_MASS_KG`: include the bumpers and battery.
- `DRIVE_GEAR_RATIO`: 6.75 on this robot.
- `TURN_GEAR_RATIO`: only used in simulation and to compare the two steering encoders.

The Pigeon 2 must be flat, with its Z arrow pointing up.

## 4. Check the steering directions

Put the robot on blocks so the wheels are off the ground. **Keep it disabled.** Deploy the code, connect AdvantageScope, and wait 10 seconds.

Turn each module **counterclockwise by hand**, looking down from above. Watch two values:

| Value | It should | If it goes down instead |
|---|---|---|
| `Drive/Module0/TurnAbsoluteEncoderRotations` | Go up, then jump from 1 back to 0 | Change `TURN_ENCODER_INVERTED` |
| `Drive/Module0/TurnMotorPositionRad` | Go up | Change `TURN_INVERTED` |

Modules 0 to 3 are front left, front right, back left and back right.

If the wrong module's numbers change, two IDs are swapped.

## 5. Set the encoder offsets

An **offset** is what the encoder reads when the wheel points straight ahead. Do this after step 4, because changing a direction changes the offsets.

1. Keep the robot disabled.
2. Point all four wheels straight ahead. Press a long, straight bar against each pair to line them up.
3. Spin each wheel by hand in the direction that would push the robot forward. `Drive/Module0/DrivePositionRad` should go up. If it goes down, turn that module halfway around and line it up again.
4. Copy each `TurnAbsoluteEncoderRotations` value into that corner in `Corners`:

   ```java
   Rotation2d.fromRotations(0.372),
   ```

5. Deploy again. With the wheels straight, every `TurnPosition` should be close to 0.

## 6. Turn it on

Keep the robot on blocks, and have someone ready to disable it.

1. Try **one module first**. Unplug the other motor controllers.
2. Enable, and push the left stick gently. The wheel should turn smoothly and stop.
3. If it shakes, lower `Drive/TurnKp`. If it is slow or stops early, raise it. See [Tuning](tuning.md).
4. If the motor stutters or grinds, disable right away and check its wires.
5. Repeat with all four modules, then try it on the ground.

**Don't raise the current limits.** They are Team 6721's. After a few minutes of driving, disable the robot and carefully check whether the motors are hot.

## 7. Drive

1. Point the robot away from the driver and press **left on the D-pad**. Now "forward" on the stick is away from the driver.
2. If the robot drives well but goes the wrong distance, change `WHEEL_RADIUS_METERS`. The [test plan](validation/test-plan.md) shows how to measure it.
3. When everything works, set `SLOW_FOR_FIRST_TESTS` to `false` in [`Constants.java`](../src/main/java/first/robot/Constants.java) to drive at full speed.

## If something goes wrong

| What you see | What to check |
|---|---|
| "The two steering encoders disagree" alert | The encoder's wire, or step 4 |
| Robot spins when you push forward | Offsets (step 5), or swapped corners (step 4) |
| One wheel points the wrong way | That wheel's offset |
| Drives backward for the driver | Point it away from the driver and press **left on the D-pad** |
| Motor is disconnected | CAN wires, power, and the ID |

For more detail, see [AdvantageKit's swerve guide](https://docs.advantagekit.org/getting-started/template-projects/spark-swerve-template). Our swerve code started from theirs. Our names and encoder steps are different, so use this page for setup.
