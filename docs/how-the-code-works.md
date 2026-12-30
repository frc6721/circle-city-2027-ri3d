# How the code works

This page follows one button press through the code. We use the roller because it is the simplest mechanism. The others work the same way.

## The loop

Robot code runs in a loop, 50 times per second. Each time around, the robot:

1. reads its sensors
2. decides what to do
3. sends voltage to its motors

## The five files

Open the [`roller`](../src/main/java/first/robot/subsystems/roller) folder.

| File | Its job |
|---|---|
| `RollerConstants.java` | Every number: gear ratio, speeds, PID gains |
| `Roller.java` | Decides what voltage to use |
| `RollerIO.java` | Lists what the roller can sense and do |
| `RollerIOSpark.java` | Does it with a real motor |
| `RollerIOSim.java` | Does it with pretend physics |

"IO" means "input and output". `Roller.java` talks to `RollerIO` and never knows if the motor is real. That is why the same code runs on a laptop and on a robot.

The choice between real and pretend is made once, near the top of [`RobotContainer.java`](../src/main/java/first/robot/RobotContainer.java).

## What happens when you press the button

1. In `RobotContainer.java`, this line connects the button to a command:

   ```java
   controller.rightBumper().whileTrue(roller.intake());
   ```

2. A **command** is something the robot does for a while. `intake()` is in `Roller.java`. It runs the roller at the speed named `INTAKE_RPM`.
3. `runAt()` works out the voltage in two parts:
   - **Feedforward** guesses the voltage needed for that speed.
   - **PID** measures how wrong the guess was and fixes it.
4. `io.setVoltage()` sends the voltage to the real or pretend motor.
5. When you let go, the command ends and the roller stops.

## Where do logs come from?

This line in `periodic()` saves every sensor reading:

```java
Logger.processInputs("Roller", inputs);
```

You can watch the values live in AdvantageScope, or open the log file later to see what went wrong in a match. **Never delete this line.** To log something else, use `Logger.recordOutput("Roller/MyNumber", value)`.

## Try it

1. Open `RollerConstants.java` and find `INTAKE_RPM`.
2. Change `1000.0` to `500.0`.
3. Before you run it, guess what will change.
4. Simulate the robot, hold **U**, and look at `Roller/VelocityRpm` in AdvantageScope.

## How the other mechanisms are different

The elevator, arm and slide move to a **position** instead of spinning at a speed.

- **They keep holding.** A command only sets the goal. The code in `periodic()` keeps working toward it after the command ends.
- **They move smoothly.** They speed up and slow down instead of jumping to the goal.
- **They have soft limits.** The motor controller stops the motor at the ends of travel.
- **They must start in the right place.** Before you turn the robot on, move the elevator all the way down, the slide all the way in, and the arm to its starting angle. The motor only knows how far it has moved since then.

If a motor controller loses power, it forgets its position. The mechanism then stops and shows an alert instead of guessing.

## Learn more

- [What is AdvantageKit?](https://docs.advantagekit.org/getting-started/what-is-advantagekit) explains logging and this pattern.
- [WPILib's command guide](https://docs.wpilib.org/en/latest/docs/software/commandbased/commands-v2/index.html) explains commands and subsystems.
