package first.robot;

import com.ctre.phoenix6.CANBus;
import com.ctre.phoenix6.hardware.Pigeon2;
import com.revrobotics.jni.CANSparkJNI;
import com.revrobotics.jni.REVSimJNI;
import com.revrobotics.sim.REVPlant;
import com.revrobotics.sim.SensorLink;
import first.robot.subsystems.drive.DriveConstants;
import first.robot.subsystems.drive.DriveConstants.Corner;
import first.robot.subsystems.drive.DriveConstants.Corners;
import first.robot.subsystems.feeder.FeederConstants;
import first.robot.subsystems.flywheel.FlywheelConstants;
import first.robot.subsystems.hopper.HopperConstants;
import first.robot.subsystems.intakeroller.IntakeRollerConstants;
import first.robot.subsystems.intakeslide.IntakeSlideConstants;
import org.wpilib.hardware.bus.CANPort;
import org.wpilib.hardware.hal.RobotMode;
import org.wpilib.math.geometry.Pose2d;
import org.wpilib.math.geometry.Rotation2d;
import org.wpilib.math.geometry.Twist2d;
import org.wpilib.math.kinematics.SwerveDriveKinematics;
import org.wpilib.math.kinematics.SwerveModuleVelocity;
import org.wpilib.math.system.DCMotor;
import org.wpilib.math.util.UnitConversions;

/**
 * A pretend big dumper for the real motor code to control.
 *
 * <p>REV's library can simulate the software inside each motor controller, and CTR's can simulate
 * the gyro. This class connects them to simple physics: motors have weight to spin, wheels move the
 * robot, and turning the robot turns the gyro.
 *
 * <p>It can't tell us if a motor is wired or mounted backward. Only the real robot can.
 */
final class SimulatedHardware {
  private static final Corner[] CORNERS = {
    Corners.FRONT_LEFT, Corners.FRONT_RIGHT, Corners.BACK_LEFT, Corners.BACK_RIGHT
  };

  /** Which way each wheel points when the robot turns on, in turns. */
  private static final double[] STARTING_ANGLES = {0.10, -0.20, 0.35, 0.45};

  private final double[] encoderErrors = new double[4];
  private final SwerveDriveKinematics kinematics = new SwerveDriveKinematics(Corners.LOCATIONS);
  private final Pigeon2 pigeon = new Pigeon2(CanIds.PIGEON, new CANBus(CanIds.DRIVE_BUS));

  /** Where the pretend robot really is, no matter what the robot code thinks. */
  /**
   * The robot code reads this pretend gyro about two loops after it reads the wheels, so we show
   * the angle two loops early. We measured this: at full speed, the code's position was off by 0.8
   * meters without it, and 0.03 meters with it. A real gyro has its own delay, which these tests
   * can't show.
   */
  private static final double GYRO_DELAY_LOOPS = 2.0;

  private double lastAheadDegrees = 0.0;
  private Pose2d truePose = Pose2d.ZERO;

  SimulatedHardware() {
    for (int i = 0; i < 4; i++) {
      connectMotor(
          CanIds.DRIVE_BUS,
          CORNERS[i].driveCanId(),
          DriveConstants.Physical.DRIVE_MOTOR,
          DriveConstants.Physical.DRIVE_MOI_KG_M2,
          DriveConstants.Physical.DRIVE_GEAR_RATIO);
      connectMotor(
          CanIds.DRIVE_BUS,
          CORNERS[i].turnCanId(),
          DriveConstants.Physical.TURN_MOTOR,
          DriveConstants.Physical.TURN_MOI_KG_M2,
          DriveConstants.Physical.TURN_GEAR_RATIO);
      connectSteeringEncoder(i, 1.0);
    }
    DCMotor neo = DCMotor.getNeo(1);
    DCMotor vortex = DCMotor.getNeoVortex(1);
    double pinion = IntakeSlideConstants.Physical.PINION_RADIUS_METERS;
    connectMotor(
        CanIds.MECHANISM_BUS,
        CanIds.INTAKE_SLIDE,
        neo,
        IntakeSlideConstants.Physical.CARRIAGE_MASS_KG * pinion * pinion,
        IntakeSlideConstants.Physical.GEAR_RATIO);
    // Each motor in a pair spins half of the weight
    for (int id : new int[] {CanIds.INTAKE_ROLLER_ONE, CanIds.INTAKE_ROLLER_TWO}) {
      connectMotor(
          CanIds.MECHANISM_BUS,
          id,
          neo,
          IntakeRollerConstants.Physical.MOI_KG_M2 / 2.0,
          IntakeRollerConstants.Physical.GEAR_RATIO);
    }
    connectMotor(
        CanIds.MECHANISM_BUS,
        CanIds.HOPPER,
        neo,
        HopperConstants.Physical.MOI_KG_M2,
        HopperConstants.Physical.GEAR_RATIO);
    for (int id : new int[] {CanIds.FEEDER_LEFT, CanIds.FEEDER_RIGHT}) {
      connectMotor(
          CanIds.MECHANISM_BUS,
          id,
          neo,
          FeederConstants.Physical.MOI_KG_M2 / 2.0,
          FeederConstants.Physical.GEAR_RATIO);
    }
    for (int id : new int[] {CanIds.FLYWHEEL_LEFT, CanIds.FLYWHEEL_RIGHT}) {
      connectMotor(
          CanIds.MECHANISM_BUS,
          id,
          vortex,
          FlywheelConstants.Physical.MOI_KG_M2 / 2.0,
          FlywheelConstants.Physical.GEAR_RATIO);
    }
  }

  private static void connectMotor(
      CANPort port, int id, DCMotor motor, double moi, double gearRatio) {
    long spark = getSpark(port, id);
    CANSparkJNI.c_SIM_Spark_SetMotorCharacteristics(
        spark,
        (float) UnitConversions.radiansPerSecondToRotationsPerMinute(motor.freeSpeed),
        (float) motor.stallTorque,
        (float) motor.stallCurrent);
    REVSimJNI.setPlant(
        spark, REVPlant.Kind.kFlywheel.value, 1.0, moi, gearRatio, 0.05, 0.5, false, 0.0, 1.0);
  }

  private static long getSpark(CANPort port, int id) {
    long spark = CANSparkJNI.c_SIM_Spark_GetDevice(port.value, id);
    if (spark == 0) {
      throw new AssertionError("The robot code never made a motor controller with ID " + id);
    }
    return spark;
  }

  /**
   * Makes a module's encoder turn with its steering motor.
   *
   * @param scale 1 is normal, 0 is an encoder that is stuck, and -1 is one that counts backward
   */
  void connectSteeringEncoder(int corner, double scale) {
    double gearRatio = DriveConstants.Physical.TURN_GEAR_RATIO;
    double offset =
        CORNERS[corner].encoderOffset().getRotations()
            + STARTING_ANGLES[corner]
            + encoderErrors[corner];
    REVSimJNI.setSensorLinks(
        getSpark(CanIds.DRIVE_BUS, CORNERS[corner].turnCanId()),
        new double[] {
          SensorLink.Source.kPrimaryPosition.value,
          SensorLink.Target.kAbsoluteEncoderPosition.value,
          SensorLink.Kind.kLinear.value,
          scale / gearRatio,
          offset,
          SensorLink.Source.kPrimaryVelocity.value,
          SensorLink.Target.kAbsoluteEncoderVelocity.value,
          SensorLink.Kind.kLinear.value,
          scale / gearRatio,
          0.0
        });
  }

  /** Makes a module's encoder read wrong by a fixed angle, like after someone moved its magnet. */
  void addEncoderError(int corner, double turns) {
    encoderErrors[corner] = turns;
    connectSteeringEncoder(corner, 1.0);
  }

  /** Moves time forward for the robot code and this pretend hardware together. */
  void run(double seconds) {
    for (double time = 0.0; time < seconds; time += Constants.loopPeriodSecs) {
      SimTest.runFor(Constants.loopPeriodSecs);
      update(Constants.loopPeriodSecs);
    }
  }

  /**
   * Turns every wheel both ways. The pretend encoders jump when we first connect them, and this
   * gives the robot code a chance to see that they are fine now.
   */
  void showThatSteeringWorks() {
    SimTest.setMode(true, RobotMode.TELEOPERATED);
    double[][] sticks = {{-1.0, 0.0}, {0.0, -1.0}, {-1.0, 0.0}, {0.0, 0.0}};
    for (double[] stick : sticks) {
      SimTest.gamepad.setLeftY(stick[0]);
      SimTest.gamepad.setLeftX(stick[1]);
      SimTest.gamepad.notifyNewData();
      run(1.0);
    }
    SimTest.setMode(false, RobotMode.TELEOPERATED);
  }

  /** Works out how the robot moved in the last loop, and turns the gyro to match. */
  void update(double seconds) {
    SwerveModuleVelocity[] wheels = new SwerveModuleVelocity[4];
    for (int i = 0; i < 4; i++) {
      double wheelRpm =
          getMotorRpm(CanIds.DRIVE_BUS, CORNERS[i].driveCanId())
              / DriveConstants.Physical.DRIVE_GEAR_RATIO;
      wheels[i] =
          new SwerveModuleVelocity(
              UnitConversions.rotationsPerMinuteToRadiansPerSecond(wheelRpm)
                  * DriveConstants.Physical.WHEEL_RADIUS_METERS,
              getTrueWheelAngle(i));
    }
    var robot = kinematics.toChassisVelocities(wheels);
    truePose =
        truePose.plus(
            new Twist2d(robot.vx * seconds, robot.vy * seconds, robot.omega * seconds).exp());
    double movedDegrees = Math.toDegrees(robot.omega * seconds);
    double aheadDegrees = movedDegrees * GYRO_DELAY_LOOPS;
    pigeon.getSimState().addYaw(movedDegrees + aheadDegrees - lastAheadDegrees);
    lastAheadDegrees = aheadDegrees;
    addFlywheelFriction(CanIds.FLYWHEEL_LEFT);
    addFlywheelFriction(CanIds.FLYWHEEL_RIGHT);
  }

  /**
   * Team 6721 measured 0.28 volts plus 0.0019 volts for each RPM. A motor with no friction needs
   * less than that, so the difference must be friction.
   */
  private static void addFlywheelFriction(int id) {
    DCMotor motor = DCMotor.getNeoVortex(1);
    double rpm = getMotorRpm(CanIds.MECHANISM_BUS, id);
    double frictionlessVolts =
        12.0 * rpm / UnitConversions.radiansPerSecondToRotationsPerMinute(motor.freeSpeed);
    double frictionVolts = rpm < 100.0 ? 0.0 : 0.28 + 0.0019 * rpm - frictionlessVolts;
    double torque = frictionVolts / 12.0 * motor.stallTorque;
    REVSimJNI.setPlantLoad(getSpark(CanIds.MECHANISM_BUS, id), torque, false);
  }

  Rotation2d getTrueWheelAngle(int corner) {
    double motorTurns = getState(CanIds.DRIVE_BUS, CORNERS[corner].turnCanId())[4];
    return Rotation2d.fromRotations(
        motorTurns / DriveConstants.Physical.TURN_GEAR_RATIO + STARTING_ANGLES[corner]);
  }

  Pose2d getTruePose() {
    return truePose;
  }

  /** Makes the gyro suddenly read a different angle. */
  void bumpGyro(double degrees) {
    pigeon.getSimState().addYaw(degrees);
  }

  void setBatteryVolts(double volts) {
    for (int id = 1; id <= 21; id++) {
      long spark = CANSparkJNI.c_SIM_Spark_GetDevice(CanIds.DRIVE_BUS.value, id);
      if (spark != 0) {
        CANSparkJNI.c_SIM_Spark_SetSimBusVoltage(spark, (float) volts);
      }
    }
  }

  static double getMotorRpm(CANPort port, int id) {
    return getState(port, id)[5];
  }

  static double getMotorVolts(CANPort port, int id) {
    double[] state = getState(port, id);
    return state[0] * state[1];
  }

  private static double[] getState(CANPort port, int id) {
    double[] state = new double[19];
    REVSimJNI.getSparkState(getSpark(port, id), state);
    return state;
  }
}
