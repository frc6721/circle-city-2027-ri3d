# Tuning

**Tuning** means finding numbers that make a mechanism move well. You can change these numbers while the robot runs, so you don't have to restart the code each time.

## Change a number live

1. Start the simulator, or turn on the robot and connect to it.
2. Connect AdvantageScope, choosing **NetworkTables (AdvantageKit)** as the live source.
3. Click the slider icon next to the search bar. It turns purple. This is [tuning mode](https://docs.advantagescope.org/overview/live-sources/tuning-mode/).
4. Open **Tunables** in the sidebar and find your number, such as `Roller/IntakeRpm`.
5. Type a new value and press Enter.

> **⚠️ New values disappear when the code restarts.** When you like a number, copy it into the constants file. To copy them all at once, right-click the slider icon and choose **Copy Tuned Values**.

Every change is saved in the log, so you can look back at what you tried.

## The four sections of a constants file

| Section | What it holds | Can you change it live? |
|---|---|---|
| `Physical` | What you built: gear ratio, weight, size | No |
| `Motor` | Motor direction and current limit | No |
| `Setpoints` | Where it should go | Yes |
| `Gains` | How it gets there | Yes |

Some gains have two values. The first is for the real robot and the second is for simulation. **Good simulation gains are only a starting point for a real robot.**

## What each gain does

| Gain | What it adds | If it's too high |
|---|---|---|
| `kS` | A push to overcome friction | It creeps when it should be still |
| `kG` | A push to hold up the weight (elevator and arm) | It drifts up |
| `kV` | More voltage for more speed | It goes too fast |
| `kP` | A push toward the goal. More error means more push. | It shakes |
| `kD` | Slows it down as it gets close | It buzzes or shakes |

`kV` and `kG` start with estimates worked out from your `Physical` numbers. Fix those numbers first, and the estimates get better by themselves.

## Tune in this order

Graph the goal and the real value together, such as `RealOutputs/Roller/GoalRpm` and `Roller/VelocityRpm`.

1. **Set `kP` and `kD` to 0.**
2. **`kG`** (elevator and arm): raise it until the mechanism holds still by itself.
3. **`kV`**: change it until the real speed matches the goal speed.
4. **`kP`**: raise it slowly until the mechanism gets to the goal. If it shakes, lower it.
5. **`kD`**: only add it if the mechanism goes past the goal.
6. **Speed limits**: raise `MaxVelocity` and `MaxAcceleration` last.

WPILib has practice pages where you can tune a [flywheel](https://docs.wpilib.org/en/latest/docs/software/advanced-controls/introduction/tuning-flywheel.html), an [elevator](https://docs.wpilib.org/en/latest/docs/software/advanced-controls/introduction/tuning-elevator.html) or an [arm](https://docs.wpilib.org/en/latest/docs/software/advanced-controls/introduction/tuning-vertical-arm.html) in your browser.

## Stay safe on a real robot

- Keep hands, hair and sleeves away from the robot when it is enabled.
- Have one person ready to disable it.
- Start with low speed limits, and change one number at a time.
- Negative gains are changed to 0, because they push a mechanism away from its goal. Big gains are **not** blocked.

## Before a competition

1. Copy your final numbers into the constants files.
2. In `Constants.java`, set `TUNING_ENABLED` to `false`. Then nobody can change a number by accident.
3. Deploy the code and test the robot again.

## Add your own number

```java
public static final TunableDouble SLOW_RPM = Tuning.number("Roller/SlowRpm", 300.0);
```

Use `Tuning.number` for goals and `Tuning.gain` for gains and limits. Read it with `SLOW_RPM.get()` each time you need it. If you save the value once at startup, live changes won't do anything.
