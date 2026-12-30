# Test plan for December 31, 2026

For Team 6721's 2026 competition robot, after it gets a **Production** Systemcore. Use the `robot-2026` branch.

**The robot worked on December 30, 2026.** Use this plan again after a repair, a wiring change, or on another robot.

**Go in order. If a step fails, stop and fix it before the next one.**

## Stop the robot fast

- **Enter** disables the robot.
- **Space** is the emergency stop. Use it any time something looks wrong. It works even if another window is in front.
- If the laptop freezes, turn off the main breaker.

These are the [FIRST Driver Station's keys](https://docs.wpilib.org/en/latest/docs/software/firstdriverstation/first-driver-station-introduction.html).

## Who does what

- **Disabler:** watches the robot, with a hand on Enter. Does nothing else.
- **Driver:** holds the controller.
- **Reader:** watches AdvantageScope and writes down results.
- **Spotter:** stands by the main breaker and keeps people back.

Everyone wears safety glasses. Tie back hair and sleeves.

**Balls come out the back.** The intake is the front.

## Bring

- [ ] Systemcore, with its power cable, a CAN cable, a USB-C cable and a USB stick for logs
- [ ] The team's old roboRIO, kept safe in case the robot must go back
- [ ] Two charged batteries, blocks that lift all four wheels, tape measure, long straight bar
- [ ] Xbox controller, balls, masking tape, multimeter

Install these tonight, while you have good internet:

- [ ] [WPILib 2027 beta](https://github.com/wpilibsuite/allwpilib/releases/tag/v2027.1-1.0-beta), which includes AdvantageScope
- [ ] [FIRST Driver Station v2027.1.0-beta](https://github.com/wpilibsuite/FirstDriverStation-Public). The old NI one does not work.
- [ ] [REV Hardware Client 2](https://docs.revrobotics.com/rev-hardware-client-2), and download SPARK firmware **27.0.1**
- [ ] [Phoenix Tuner X Preview](https://github.com/wpilibsuite/SystemcoreTesting/blob/main/CTR-Phoenix.md), for the Pigeon
- [ ] [Systemcore image 2027.1.0, release 271](https://github.com/LimelightVision/systemcore-os-public/releases/tag/limelightosr-2027.1.0-beta-release-271). Production units use the files with **beta** in the name. Get `limelightsystemcorebeta-limelightosr-2027.1.0-beta-release.llupdate` (about 760 MB). The newer 2027.1.1 and 2027.1.2 are marked as test versions, so skip them.
- [ ] In case the update fails: [Limelight Hardware Manager](https://github.com/wpilibsuite/SystemcoreTesting#tooling), and `limelightsystemcorebetacm5-limelightosr-2027.1.0-beta-release.zip` from the same page (about 860 MB)
- [ ] Open the `robot-2026` folder in WPILib VS Code and build it once

---

## Part 0. Move it to a Systemcore

### 0.1 Ask before you change anything

This changes the wiring and the firmware (the software inside each motor controller).

- [x] Team 6721 said yes (December 30).
- [x] The last code on this robot was their `iri` branch (December 30).
- [ ] Ask them: was anything rewired or taken apart since that code last ran?

**If something changed:** write down what, and check that part extra carefully in Parts 2 to 4.

Result: ______

### 0.2 Write down how it is now

Do this **before** you remove the roboRIO or update anything. Leave the robot disabled.

- [ ] Take photos of every side, the roboRIO's wires and the power board.
- [ ] Plug a USB-C cable into one motor controller and open REV Hardware Client 2. Write each device's ID, type and firmware in the [ID table](#id-table).
- [ ] For controllers 7, 1, 6 and 3, write down the absolute encoder's **zero offset**: 7 ____ 1 ____ 6 ____ 3 ____
- [ ] In Phoenix Tuner X, write down the Pigeon's firmware: ______

**Stop if** an ID or type is different from the table. Don't change the ID. Find out why.

Result: ______

### 0.3 Swap the controller

Main breaker off and battery **unplugged**.

- [ ] Take out the roboRIO. It must not stay on the CAN wires.
- [ ] Mount the Systemcore away from metal chips and moving parts.
- [ ] **Power:** use the 4-pin port named **PWR/BRIDGE**, wired straight to the power board. **Never through a VRM or other regulator.** Pin 3 is +. Pin 4 is −. Check both with a multimeter before you plug it in.
- [ ] That plug also has two CAN pins (1 and 2). They go to a **different** bus, S0. Leave them empty.
- [ ] **Fuse:** the datasheet says it draws up to 5.2 A. We found no official fuse size, so have a mentor pick one. Tell them the wire size: 18 AWG is recommended, but some units came with thinner 20 AWG cables.
- [ ] **CAN:** plug the robot's CAN wires into the port named **CAN_S2**. Yellow goes to H. Green goes to L.
- [ ] The other end of the CAN wires still ends at the power board, with its termination switch or jumper **on**. Systemcore has its own terminator built in.
- [ ] **Signal light:** connect it to the RSL port, and check + and −.
- [ ] Leave the two old intake sensors unplugged. This code doesn't use them.
- [ ] Tug every wire. Nothing should move.

The wiring facts are from the [Systemcore datasheet](https://downloads.limelightvision.io/documents/systemcore_datasheet.pdf).

**Stop if** the multimeter shows a short between battery + and −.

Result: ______

### 0.4 Set up the Systemcore

Blocks under the robot first, all wheels off the ground.

- [ ] Plug in the battery and turn on the breaker. The PWR light should be solid green.
- [ ] Connect the laptop by USB-C and open `http://robot.local`.
- [ ] Open the **Configure & Update** page. If the image isn't already 2027.1, update it with the `.llupdate` file. Keep everything when it asks what to save.
- [ ] Set the team number to **6721**.
- [ ] Put the USB stick in. If no logs show up later, try a different port.

**If it goes wrong:** use the [backup way to install the image](https://github.com/wpilibsuite/SystemcoreTesting#flashing-os-updates-with-flash-mode-backupbefore-image-12). Turn the power off, connect USB-C, then hold the **CONF** button while you turn the power on.

Result: ______

### 0.5 Update the motor controllers

- [ ] With REV Hardware Client 2, update **all 16** SPARKs to **27.0.1**. Do one first, and check that it kept its ID.
- [ ] Do **not** use recovery mode unless an update fails. It can erase the ID.
- [ ] Read the zero offsets of 7, 1, 6 and 3 again. They should match step 0.2.
- [ ] If the power board is REV's Power Distribution Hub, leave it on 26.1.4.

**Stop if** an ID or zero offset changed. Put the old value back first.

Result: ______

---

## Part 1. Before power

Battery unplugged.

- [ ] Robot on blocks. Every wheel spins freely.
- [ ] No loose wires near wheels, belts or the intake.
- [ ] Each wheel module has a cable from its encoder to the top of its **steering** SPARK MAX.
- [ ] The Pigeon is flat, with its Z arrow up.
- [ ] Every breaker is pushed in. Battery reads over 12.5 V.
- [ ] Measure from wheel center to wheel center. Front to back should be **20.75 in**: ____ Side to side should be **26 in**: ____
- [ ] **Push the intake all the way in.** Do this every time before you turn the robot on.

**Stop if** the wheel spacing is off by more than half an inch. Change it in `DriveConstants.java`.

Result: ______

## Part 2. Powered, but disabled

- [ ] Turn it on. Nothing should move, click or smell.
- [ ] In REV Hardware Client 2, compare every ID and type with the table below, one more time.

**Stop if any ID is different.** The wrong ID moves the wrong part of the robot.

### ID table

SPARKs are 27.0.1 after step 0.5.

| ID | What it is | Type | Same? |
|---|---|---|---|
| 1 | Front right steering | SPARK MAX | |
| 2 | Front right drive | SPARK MAX | |
| 3 | Back right steering | SPARK MAX | |
| 4 | Back right drive | SPARK MAX | |
| 5 | Back left drive | SPARK MAX | |
| 6 | Back left steering | SPARK MAX | |
| 7 | Front left steering | SPARK MAX | |
| 8 | Front left drive | SPARK MAX | |
| 9 | Intake roller | SPARK MAX | |
| 10 | Intake roller | SPARK MAX | |
| 11 | Intake slide | SPARK MAX | |
| 12 | Hopper | SPARK MAX | |
| 13 | Feeder left | SPARK MAX | |
| 14 | Feeder right | SPARK MAX | |
| 20 | Flywheel left | SPARK **Flex** | |
| 21 | Flywheel right | SPARK **Flex** | |
| 37 | Gyro | Pigeon 2 | |

Team 6721's code also has a climber on ID 42. Ours never uses it.

Result: ______

## Part 3. Deployed, but disabled

**Angles are in radians.** 3 degrees is 0.05. 90 degrees is 1.57. 180 degrees is 3.14.

- [ ] In `Constants.java`, check that `ROBOT` is `BIG_DUMPER`. Set `SLOW_FOR_FIRST_TESTS` back to `true`. It is `false` now.
- [ ] A person deploys the code: in WPILib VS Code, press the WPILib button and choose **Deploy Robot Code**.
- [ ] Open the Driver Station. It should show the robot and its code. **Don't enable.**
- [ ] In Phoenix Tuner X, update the Pigeon to **27.0.x** firmware. Then restart the robot.
- [ ] Connect AdvantageScope. Choose **NetworkTables (AdvantageKit)**.
- [ ] Every value named `Connected` is true, and there are no red alerts.

### 3.1 Wheels, by hand

Modules: **0** front left, **1** front right, **2** back left, **3** back right.

Seen from above, turn each wheel **counterclockwise**:

- [ ] Only that module's numbers change.
- [ ] `TurnAbsoluteEncoderRotations` goes up, then jumps from 1 to 0.
- [ ] `TurnMotorPositionRad` goes up.

Then use the straight bar to point all four wheels straight ahead, and spin each one the way that drives the robot **forward**:

- [ ] `DrivePositionRad` goes up.
- [ ] `TurnPosition` is within **0.05** (3 degrees) of 0. Write each one: 0 ____ 1 ____ 2 ____ 3 ____

**Check front right (1) most carefully.** Team 6721's two branches have different offsets for it. We use the one from `iri`, the last code on the robot.

**If it goes wrong:**
- Another module's numbers change: two IDs are swapped.
- A number goes down: see [step 4 of Swerve setup](../swerve-setup.md).
- `TurnPosition` is off by 3.14: the wheel is backward. Turn it halfway around and look again.
- `TurnPosition` is off by anything else: set that offset again with [step 5 of Swerve setup](../swerve-setup.md).

Result: ______

### 3.2 Gyro and mechanisms, by hand

- [ ] Turn the whole robot counterclockwise, seen from above. `Drive/Gyro/YawPosition` goes up. A quarter turn is about 1.57.
- [ ] Pull the intake out a few inches. `IntakeSlide/ExtensionMeters` goes up. 4 inches is about 0.10. **Push it all the way back in.** It should read 0 again.
- [ ] Turn the rollers, hopper, feeder and flywheel by hand. Each one's `VelocityRpm` changes.
- [ ] Turn each pair by hand. The two sides should turn easily together.

**Stop if** something moves the wrong way or the wrong number changes.

Result: ______

---

## Part 4. One motor at a time

On blocks. Hands away. These autos give **1 volt** for 2 seconds (half a second for the slide).

In the Driver Station, choose autonomous, then pick from the **Motor Check** group. Enable, watch, **disable**. Do them in this order:

**Steering.** The wheel turns counterclockwise from above, less than one full turn.

- [ ] Motor 7 Front Left Steering
- [ ] Motor 1 Front Right Steering
- [ ] Motor 6 Back Left Steering
- [ ] Motor 3 Back Right Steering

**Drive.** The wheel turns the way that drives forward, at about 1 turn per second.

- [ ] Motor 8 Front Left Drive
- [ ] Motor 2 Front Right Drive
- [ ] Motor 5 Back Left Drive
- [ ] Motor 4 Back Right Drive

**Mechanisms.**

- [ ] Motor 11 Intake Slide: moves **out**, less than 5 inches. Disable, then push it back in.
- [ ] Motors 9+10 Intake Rollers: pull balls **in**
- [ ] Motor 12 Hopper: moves balls toward the feeder
- [ ] Motors 13+14 Feeder: moves balls toward the flywheel, about 100 RPM
- [ ] Motors 20+21 Flywheel: throws balls **out**, about 380 RPM

**Stop if:**
- The wrong motor turns. Its ID is wrong.
- A motor turns the wrong way. Have two people agree, then change its `INVERTED` value.
- **A pair hums and doesn't turn, or `CurrentAmps` is over 5 while it sits still.** The two motors are fighting. Disable right away. One of them has the wrong direction.

A drive or steering direction that is wrong also changes the offsets. Go back to step 3.1 after you fix one.

Result: ______

## Part 5. Swerve on blocks

### 5.1 One module

- [ ] Turn off the robot. Pull the breakers for the drive and steering motors of modules 1, 2 and 3. Red alerts about them are normal.
- [ ] Turn it on, choose teleop and enable. Push the left stick **gently**.
- [ ] The wheel turns smoothly to the stick's direction, stops, and doesn't shake.

**If it goes wrong:** if it shakes, lower `Drive/TurnKp` by a third in [tuning mode](../tuning.md). If it spins and never stops, disable and go back to step 3.1.

Result: ______

### 5.2 All four

- [ ] Turn off, put the breakers back, turn on. No red alerts.
- [ ] Left stick forward: all wheels point forward and roll forward.
- [ ] Left stick left: all wheels point left or right, and all push the robot left.
- [ ] Right stick left: the wheels make a circle that would turn the robot counterclockwise.
- [ ] No "steering encoders disagree" alert.

Result: ______

## Part 6. Mechanisms on blocks

Keep the hopper **empty**.

### 6.1 Slide

- [ ] Press **B**. It moves out slowly and stops by itself near `ExtensionMeters` = **0.28**.
- [ ] Press **A**. It comes back in and stops near **0**.
- [ ] It never hits hard at either end.
- [ ] Look at the kicker bar. Team 6721's code pushed the slide 2 inches farther to drop it, and ours doesn't. If it is still up, disable and pull it down by hand.

**Stop if** it hits an end, or pushes and doesn't move. Disable, push it all the way in, and restart the robot code.

Result: ______

### 6.2 Rollers, hopper and feeder

- [ ] Hold the **right trigger**. The intake slides out and the rollers pull in, near 3000 RPM.
- [ ] Hold the **left trigger**. Everything runs backward.

The hopper and feeder run forward in the next step.

Result: ______

### 6.3 Flywheel

Nobody behind the robot.

- [ ] In [tuning mode](../tuning.md), set `Flywheel/FixedShotRpm` to **1000**.
- [ ] Hold **X**. The flywheel gets to 1000, then the hopper and feeder start.
- [ ] Let go. The flywheel slows down by itself.
- [ ] Do it again at **2000**, then **3500**. Listen for rattling.
- [ ] At 3500, disable while it spins. Everything loses power. Enable again. **Nothing should start until you press a button.**

**Stop if** it shakes, rattles, smells, or stays more than 150 RPM away from the goal.

Result: ______

---

## Part 7. On the floor

A clear space at least 5 meters (16 ft) wide. It is limited to **1 meter per second**.

### 7.1 Drive

- [ ] Point the intake away from the driver. Press **left on the D-pad**.
- [ ] Drive forward, left, and turn. It goes where you point.
- [ ] Turn the robot sideways and push the stick forward. It still drives **away from the driver**.
- [ ] After 5 minutes, disable and carefully check if any motor is hot.

**If it goes wrong:** if it spins when you push forward, stop and go back to step 3.1.

Result: ______

### 7.2 Distance

- [ ] Put tape on the floor 3 meters apart. Line the robot up with the first piece.
- [ ] Write down the robot's X and Y from `RealOutputs/Odometry/Robot`. Drive slowly and straight to the second piece, and write them down again.
- [ ] The change should be 3 meters, within **0.15**. Result: ____

**If it goes wrong:** new `WHEEL_RADIUS_METERS` = old one × real distance ÷ the distance it showed.

- [ ] Line the robot up with the tape and write down `Drive/Gyro/YawPosition`: ____ Turn exactly 5 times around and line it up again: ____ The two numbers should be within **0.25**.

Result: ______

## Part 8. Shooting

**Everyone stands on the intake side.** Nobody goes past the front of the robot. Safety glasses on.

- [ ] Point the back of the robot at an empty wall or net.
- [ ] Set `Flywheel/FixedShotRpm` to **2000**. Load **one ball**. Hold **X**.
- [ ] The ball comes out the back. Nothing jams.
- [ ] Try one ball at **3500**, then three balls.
- [ ] `RealOutputs/Flywheel/AtSpeed` is true before the feeder starts.

It feeds after 4 seconds even if the flywheel isn't ready. That is on purpose.

**Stop if** a ball jams. Turn off the main breaker before you reach in.

Result: ______

## Part 9. Aiming, then autos

### 9.1 Aim with no balls

- [ ] Set the correct alliance in the Driver Station.
- [ ] Put the back of the robot against the middle of your side of the hub. Press **down on the D-pad**.
- [ ] Drive about 3 meters away. Hold the **right bumper**.
- [ ] The robot turns its **back** to the hub and stops. `RealOutputs/Shooting/AimErrorDegrees` is close to 0.

**If it goes wrong:** if it turns its front to the hub, or keeps spinning, let go and disable.

### 9.2 Aim with balls

- [ ] Same thing with one ball, then five.
- [ ] If they all fall short or long, change `Flywheel/TrimRpm` by 50 at a time.

Best trim: ____ at ____ meters

### 9.3 Autos

- [ ] Clear a space of 6 by 6 meters. The robot can't steer around things.
- [ ] Hopper empty. Back against the hub. Run **Shoot**. It drives about 2.7 meters from the hub, aims and feeds.
- [ ] Run it with balls.
- [ ] Run **Shoot Collect Shoot**, empty first.

Result: ______

## Part 10. Speed it up

Only when every step above passed.

- [ ] Set `SLOW_FOR_FIRST_TESTS` to `false` in `Constants.java` and deploy.
- [ ] Repeat 6.1 on blocks, then 7.1 in a big space. It can now go about 4 meters per second.
- [ ] Start on a piece of tape and write down `RealOutputs/Odometry/Robot`. Drive fast **while spinning** for 5 seconds, then return to the tape and face the same way. X and Y should be within **0.3** of where they started. If not, the gyro and wheel readings are out of step. Press D-pad down at the hub before each aimed shot.

Result: ______

---

## Save the logs

- [ ] Copy every log from the USB stick after each part. Name the folder with the part number.
- [ ] Write down anything odd, with the time.

Look at these values first:

- `Drive/Module0` to `Module3`: `TurnPosition`, `DriveVelocityRadPerSec`, both `CurrentAmps`
- `Drive/Gyro/YawPosition` and `RealOutputs/Odometry/Robot`
- `IntakeSlide/ExtensionMeters` and `RealOutputs/IntakeSlide/GoalMeters`
- `Flywheel/VelocityRpm` and `RealOutputs/Flywheel/GoalRpm`
- `RealOutputs/LoggedRobot/FullCycleMS`. It should stay under 20.
- Battery voltage and alerts

## Put it back the way it was

If Team 6721 needs their robot back on 2026 code:

1. Turn it off and unplug the battery. Push the intake all the way in.
2. Remove the Systemcore. Put the roboRIO back using your photos.
3. With REV Hardware Client 2, install the SPARK firmware you wrote down in step 0.2 on all 16. Older versions are in its firmware list.
4. Check every ID and the four zero offsets against step 0.2.
5. Put the Pigeon's old firmware back with Phoenix Tuner X.
6. Deploy Team 6721's own code. It sends its own settings to every SPARK when it starts.
7. Test it on blocks before driving.

We found no official answer about whether 2026 code runs with 27.0.1 firmware, so don't skip step 3.
