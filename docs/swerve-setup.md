# Swerve setup

Do these steps in order. Skipping one can make the robot spin or drive the wrong way.

**This page is for:** Thrifty Swerve **Narrow** modules, NEO drive motors, Pulsar 775 steering motors, SPARK MAX motor controllers, and the 3-wire Thrifty encoder that comes with the module.

> **⚠️ Not tested on a real robot yet.** We found no published test of a Pulsar 775 on a SPARK MAX. Get one module working before you wire the other three.

All the numbers are in [`DriveConstants.java`](../src/main/java/first/robot/subsystems/drive/DriveConstants.java).

## 1. Wire the encoders

Systemcore's analog ports only accept [0 to 3.3 volts](https://docs.wpilib.org/en/latest/docs/hardware/sensors/analog-inputs-hardware.html), but this encoder normally uses 5.

1. Solder the 3.3 V jumper on each encoder, following [ThriftyBot's guide](https://docs.thethriftybot.com/electrical/thrifty-absolute-encoder/thrifty-absolute-encoder-1.0.0/setup-guide--getting-set-up--using-with-3-3v).
2. Label each one "3.3 V only". **Never plug it into 5 volts after this.**
3. Plug them into Systemcore analog ports 0 to 3: front left, front right, back left, back right.

If you use other ports, change the port numbers in `Corners`.

## 2. Set the CAN IDs

1. Use the REV Hardware Client to give each SPARK MAX its own ID and update its firmware.
2. Put the same IDs in [`CanIds.java`](../src/main/java/first/robot/CanIds.java).
3. Set `DRIVE_BUS` to the Systemcore CAN port your wires use.

## 3. Enter your measurements

In the `Physical` section, set:

- `TRACK_WIDTH_METERS` and `WHEEL_BASE_METERS`: measure between the centers of the wheels.
- `ROBOT_MASS_KG`: include the bumpers and battery.
- `DRIVE_GEAR_RATIO`: use the chart on [ThriftyBot's product page](https://www.thethriftybot.com/products/thrifty-swerve-narrow-module).
- `TURN_GEAR_RATIO`: 24 for Narrow modules, 25 for standard ones. This must be exact, or the wheels slowly drift out of line.

If Systemcore isn't mounted flat, change `MountOrientation` in `GyroIOSystemcore.java`.

## 4. Check the steering directions

Put the robot on blocks so the wheels are off the ground. **Keep it disabled.** Deploy the code, connect AdvantageScope, and wait 10 seconds.

Turn each module **counterclockwise by hand**, looking down from above. Watch two values:

| Value | It should | If it goes down instead |
|---|---|---|
| `Drive/Module0/TurnAbsoluteEncoderRotations` | Go up, then jump from 1 back to 0 | Change `TURN_ENCODER_INVERTED` |
| `Drive/Module0/TurnPosition` | Go up | Change `TURN_INVERTED` |

Modules 0 to 3 are front left, front right, back left and back right.

If the wrong module's numbers change, two IDs or two encoder plugs are swapped.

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
4. If the motor stutters or grinds, disable right away. Ask ThriftyBot about the Pulsar's sensor wires.
5. Repeat with all four modules, then try it on the ground.

**Don't raise the 20 amp steering limit.** The Pulsar has no temperature sensor, so the limit is all that keeps it from overheating. After a few minutes of driving, disable the robot and carefully check whether the motors are hot.

## 7. Drive

1. Point the robot away from the driver and press **B**. Now "forward" on the stick is away from the driver.
2. If the robot drives well but goes the wrong distance, run the **Wheel Radius** auto on carpet and copy the result into `WHEEL_RADIUS_METERS`.
3. Run the **Drive Feedforward** auto to measure `DRIVE_KS` and `DRIVE_KV`. The robot drives forward and speeds up, so give it lots of space.

## If something goes wrong

| What you see | What to check |
|---|---|
| "The two steering encoders disagree" alert | The encoder's wire, or step 4 |
| Robot spins when you push forward | Offsets (step 5), or swapped corners (step 4) |
| One wheel points the wrong way | That wheel's offset |
| Drives backward for the driver | Point it away from the driver and press **B** |
| Motor is disconnected | CAN wires, power, and the ID |

For more detail, see [AdvantageKit's swerve guide](https://docs.advantagekit.org/getting-started/template-projects/spark-swerve-template). Our swerve code started from theirs. Our names and encoder steps are different, so use this page for setup.
