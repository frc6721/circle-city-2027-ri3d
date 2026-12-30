# Circle City 2027 Ri3D

This is starter code for a 2027 FRC robot, made by the Circle City Robot in 3 Days (Ri3D) team. It has a swerve drive and four common mechanisms. Copy it, change the numbers to match your robot, and delete what you don't need.

It is made for new programmers and for teams with few mentors. You can do steps 1 to 4 on a laptop, without a robot.

> **⚠️ This is beta code.** It uses the 2027 beta software. On this branch, [the big dumper](docs/big-dumper.md) **worked on a real robot** on December 30, 2026: Team 6721's 2026 robot. The starter robot (roller, elevator, arm and slide) has only been tested in simulation.

**What's inside**

| Part | What it does |
|---|---|
| Swerve drive | Drives in any direction. On this branch it is set up for the SDS MK4i modules on Team 6721's 2026 robot. |
| Roller | Spins: intakes, feeders, shooters |
| Elevator | Moves up and down |
| Arm | Rotates around a pivot |
| Slide | Moves in and out |
| Three example autos | Do nothing, drive forward, and drive to a spot and back |
| [The big dumper](docs/big-dumper.md) | A second, complete robot that collects balls, aims and shoots |

Cameras and PathPlanner are not included yet. [Our plan](docs/planning/architecture.md) explains why.

## 1. Install

1. Follow [WPILib's setup guide](https://docs.wpilib.org/en/latest/docs/zero-to-motion/wpilib-setup.html). You need the **2027** version. The 2026 version will not open this project.
2. Download this project. On GitHub, click **Code**, then **Download ZIP**, and unzip it.
3. Put it in a normal folder, such as `Documents/robot`. **Do not put it inside OneDrive.** WPILib refuses to build there.
4. Open the folder in the VS Code that came with WPILib 2027.
5. Press `Ctrl+Shift+P` (`Cmd+Shift+P` on a Mac) and choose **WPILib: Build Robot Code**.

**You'll know it worked when** you see `BUILD SUCCESSFUL`. The first build downloads files, so it needs internet and can take several minutes.

<details>
<summary>It says "Unsupported major.minor version 69.0"</summary>

Your computer is using an older version of Java. This happens if you also have WPILib 2026 set up. Open the file `.gradle/gradle.properties` in your home folder and look for a line that starts with `org.gradle.java.home`. If it points to a 2026 folder, put a `#` in front of it while you work on 2027 code.
</details>

## 2. Drive it in simulation

1. Press `Ctrl+Shift+P` and choose **WPILib: Simulate Robot Code**. Keep **Sim GUI** checked.
2. In the simulator window, drag **Keyboard 0** onto **Joystick[0]** if it isn't there already.
3. Under **Robot State**, click **Teleoperated**.
4. Open AdvantageScope, which came with WPILib. Connect to the simulator, choosing **NetworkTables (AdvantageKit)** as the live source.
5. Open a **2D Field** tab and drag in `RealOutputs/Odometry/Robot`.

Click the simulator window, then use these keys:

| Key | What it does | On an Xbox controller |
|---|---|---|
| W A S D | Drive | Left stick |
| ← → | Turn | Right stick |
| U | Run the roller in | Right bumper |
| E | Run the roller out | Left bumper |
| Z / X | Elevator up / down | D-pad up / down |
| V / C | Slide out / in | D-pad right / left |
| I (hold) | Reach out with the arm | Y |
| K (hold) | Face 0 degrees | A |
| J | Turn the wheels into an X, to resist pushing | X |
| L | Reset which way is forward | B |

**You'll know it worked when** the robot moves on the field.

If it drives backward, press **L**. On a real robot, first point the robot away from the driver, then press **B**.

## 3. Look around

Read [How the code works](docs/how-the-code-works.md). It walks through the roller, the simplest mechanism, in about 10 minutes.

**You'll know it worked when** you change the roller's speed and see it change in AdvantageScope.

## 4. Change numbers while it runs

Read [Tuning](docs/tuning.md). You can change speeds, positions and PID gains without restarting the code.

## 5. Set up your robot

1. Search the project for `TODO`. Each one marks a number to change for your robot.
2. Follow [Swerve setup](docs/swerve-setup.md) before you drive.

## 6. Add a mechanism

Follow [Adding a mechanism](docs/adding-a-mechanism.md) to copy a folder and make it yours.

## 7. See mechanisms work together

Follow [The big dumper](docs/big-dumper.md) to run a complete robot in simulation. One setting switches between the two robots.

**You'll know it worked when** the robot turns by itself and shoots.

## 8. Make an auto

Open [`Autos.java`](src/main/java/first/robot/autos/Autos.java). It has three examples, from easy to harder. Copy one, change it, and add it to the list at the top of the file.

`DriveToPose` drives in a straight line. It can't steer around things.

## Why does every mechanism have five files?

Last year we told new teams not to use this pattern outside the drivetrain. We changed our minds. With it, you can test every mechanism on a laptop before the robot is built, and the robot saves a log of everything it did. The cost is a few more files. [How the code works](docs/how-the-code-works.md) explains each one.

## License

Our code uses [GPLv3](LICENSE). If you share code based on it, you have to make your code public too. The swerve code comes from [AdvantageKit](AdvantageKit-License.md), and parts come from [WPILib](WPILib-License.md). Keep their notices at the top of those files.

The big dumper's 3D model and many of its numbers come from [Team 6721's 2026 robot](https://github.com/frc6721/RebuiltCode2026), which also uses GPLv3. Thank you, 6721!
