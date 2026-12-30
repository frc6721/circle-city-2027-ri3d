# Instructions for AI tools

This is starter code for 2027 FRC robots. The people using it are often high school students who are new to programming.

## Teach, don't just answer

- Explain what you changed and why, in plain words. Define technical terms.
- Make small changes, one idea at a time.
- Before running code, ask the student what they expect to happen.
- Link to our docs or the official docs instead of repeating them.

## This is 2027 code

Most examples online are for 2026 or older and will not work.

- Packages start with `org.wpilib`, not `edu.wpi.first`.
- The robot controller is Systemcore, not a roboRIO.
- Field position (0, 0) is the **center** of the field, and +X points toward the **blue** alliance.
- REVLib has no conversion factors. Encoders report motor turns and RPM.
- PathPlanner is left out on purpose until it supports the 2027 beta.
- Never guess a class, method or version number. Check the library source or official docs.

## The pattern

Each mechanism is one folder in `src/main/java/first/robot/subsystems` with five files. Copy `roller` when unsure.

- REVLib code only goes in files ending in `IOSpark.java`.
- Constants use four sections: `Physical`, `Motor`, `Setpoints`, `Gains`.
- Goals use `Tuning.number`. Gains and limits use `Tuning.gain`. Call `.get()` every loop.
- Keep `Logger.processInputs` in every `periodic()`. Log replay needs it.
- If you add a sensor reading to an `IO` file, set it in both the `Spark` and `Sim` files.
- Commands are methods in the mechanism's class. Name each one with `.withName("Roller_Intake")`.
- Every wait needs a timeout.

There are two robots, and `ROBOT` in `Constants.java` picks one. Find out which one the student is using before you change code.

| Robot | Buttons | Actions that use several mechanisms | Autos |
|---|---|---|---|
| Starter | `RobotContainer.java` | None yet | `Autos.java` |
| Big dumper | `BigDumperContainer.java` | `BigDumperCommands.java` | `BigDumperAutos.java` |

## Check your work

- `./gradlew build` compiles, formats and tests the code in simulation.
- `./gradlew run` starts the simulator without a window.
- The project will not build inside a OneDrive folder.

## Safety

Ask a person before changing CAN IDs, current limits, soft limits, motor directions, encoder offsets, or which robot `ROBOT` picks. A mistake there can hurt someone or break the robot.

Never say code works on a robot unless a person tested it on one. Say "tested in simulation" instead.

## Read before you change

- A new mechanism: `docs/adding-a-mechanism.md`
- Swerve: `docs/swerve-setup.md`
- Gains or setpoints: `docs/tuning.md`
- The big dumper: `docs/big-dumper.md`
