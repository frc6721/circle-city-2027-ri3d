// Copyright (c) 2021-2026 Littleton Robotics
// http://github.com/Mechanical-Advantage
//
// Use of this source code is governed by a BSD license
// that can be found in the AdvantageKit-License.md file
// at the root directory of this project.

package first.robot;

import org.wpilib.framework.RobotBase;

/** Settings for the whole robot. Settings for one mechanism live in that mechanism's folder. */
public final class Constants {
  /**
   * Which robot this code runs. Check this before you deploy, because each robot uses different
   * motors.
   */
  public static final RobotType ROBOT = RobotType.BIG_DUMPER;

  /** What to do when the code runs on a laptop: simulate the robot, or replay a log file. */
  public static final Mode simMode = Mode.SIM;

  public static final Mode currentMode = RobotBase.isReal() ? Mode.REAL : simMode;

  /** How often the robot code runs. 0.02 seconds is 50 times per second. */
  public static final double loopPeriodSecs = 0.02;

  /**
   * When true, the numbers made with {@link first.robot.util.Tuning} can be changed live from
   * AdvantageScope. Set this to false before a competition, so nobody changes one by accident.
   */
  public static final boolean TUNING_ENABLED = true;

  /**
   * When true, the robot drives, turns and slides its intake slowly. Set this to false after the
   * robot passes the floor tests in docs/validation/test-plan.md.
   */
  public static final boolean SLOW_FOR_FIRST_TESTS = false;

  public static enum RobotType {
    /** The four example mechanisms: roller, elevator, arm and slide. See RobotContainer. */
    STARTER,

    /** A complete example robot that shoots balls. See BigDumperContainer. */
    BIG_DUMPER
  }

  public static enum Mode {
    /** Running on a real robot. */
    REAL,

    /** Running a physics simulator. */
    SIM,

    /** Replaying from a log file. */
    REPLAY
  }

  private Constants() {}
}
