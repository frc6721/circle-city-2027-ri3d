package first.robot;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import first.robot.Constants.Mode;
import first.robot.Constants.RobotType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.hal.RobotMode;

/** Breaks a steering encoder and checks that the robot tells us which one. */
class SteeringEncoderTest extends SimTest {
  private static SimulatedHardware hardware;

  @BeforeAll
  static void start() {
    System.setProperty("useRealGains", "true");
    startRobot(RobotType.BIG_DUMPER, Mode.REAL);
    hardware = new SimulatedHardware();
  }

  @BeforeEach
  void letGoOfEverything() {
    gamepad.setLeftX(0.0);
    gamepad.setLeftY(0.0);
    gamepad.notifyNewData();
    setMode(false, RobotMode.TELEOPERATED);
    for (int i = 0; i < 4; i++) {
      hardware.connectSteeringEncoder(i, 1.0);
    }
    hardware.showThatSteeringWorks();
  }

  @Test
  void aSteeringEncoderThatCountsBackwardShowsAnError() {
    setMode(true, RobotMode.TELEOPERATED);
    hardware.connectSteeringEncoder(2, -1.0);
    gamepad.setLeftX(-1.0);
    gamepad.notifyNewData();
    hardware.run(1.0);
    assertTrue(getErrors().contains("steering encoders disagree on module 2"), getErrors());
  }

  @Test
  void aStuckSteeringEncoderShowsAnError() {
    setMode(true, RobotMode.TELEOPERATED);
    gamepad.setLeftY(-1.0);
    gamepad.notifyNewData();
    hardware.run(1.0);
    assertFalse(getErrors().contains("steering encoders"), getErrors());
    hardware.connectSteeringEncoder(1, 0.0);
    gamepad.setLeftY(0.0);
    gamepad.setLeftX(-1.0);
    gamepad.notifyNewData();
    hardware.run(1.0);
    assertTrue(getErrors().contains("steering encoders disagree on module 1"), getErrors());
    assertFalse(getErrors().contains("module 0"), getErrors());
  }
}
