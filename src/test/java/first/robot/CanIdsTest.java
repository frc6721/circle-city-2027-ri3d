package first.robot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.wpilib.hardware.bus.CANPort;

/** Makes sure no two devices on one robot share a CAN ID. */
class CanIdsTest {
  private static final Set<String> ONLY_ON_STARTER = Set.of("ROLLER", "ELEVATOR", "ARM", "SLIDE");
  private static final Set<String> ONLY_ON_BIG_DUMPER =
      Set.of(
          "INTAKE_SLIDE",
          "INTAKE_ROLLER_ONE",
          "INTAKE_ROLLER_TWO",
          "HOPPER",
          "FEEDER_LEFT",
          "FEEDER_RIGHT",
          "FLYWHEEL_LEFT",
          "FLYWHEEL_RIGHT");

  @Test
  void starterIdsAreAllDifferent() throws IllegalAccessException {
    assertAllDifferent(ONLY_ON_BIG_DUMPER, 12);
  }

  @Test
  void bigDumperIdsAreAllDifferent() throws IllegalAccessException {
    assertAllDifferent(ONLY_ON_STARTER, 16);
  }

  /** Reads the list itself, so a device added to CanIds later is checked too. */
  private static void assertAllDifferent(Set<String> notOnThisRobot, int fewestDevices)
      throws IllegalAccessException {
    Map<String, String> nameByPortAndId = new HashMap<>();
    for (var field : CanIds.class.getFields()) {
      String name = field.getName();
      if (field.getType() != int.class || notOnThisRobot.contains(name)) {
        continue;
      }
      int id = field.getInt(null);
      assertTrue(id >= 1 && id <= 62, name + " must be from 1 to 62, not " + id);
      String other = nameByPortAndId.put(getPort(name) + " ID " + id, name);
      assertNull(other, name + " and " + other + " both use ID " + id);
    }
    assertTrue(nameByPortAndId.size() >= fewestDevices, "Only found " + nameByPortAndId);
  }

  private static CANPort getPort(String name) {
    boolean isMechanism = ONLY_ON_STARTER.contains(name) || ONLY_ON_BIG_DUMPER.contains(name);
    return isMechanism ? CanIds.MECHANISM_BUS : CanIds.DRIVE_BUS;
  }

  @Test
  void theListsAboveMatchCanIds() throws NoSuchFieldException {
    for (var names : new Set[] {ONLY_ON_STARTER, ONLY_ON_BIG_DUMPER}) {
      for (Object name : names) {
        assertEquals(int.class, CanIds.class.getField((String) name).getType());
      }
    }
  }
}
