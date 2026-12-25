package org.runnerup.workout;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

import android.content.ContentValues;
import java.util.ArrayList;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedConstruction;
import org.runnerup.tracker.Tracker;

/** Distance steps must end exactly at their distance, with nothing lost to the next step. */
public class DistanceStepTest {

  // simulated runner
  private double fixTime; // s, time of last GPS fix (what the tracker reports)
  private double fixDist; // m, distance at last GPS fix
  private double now; // s, wall clock
  private double gpsSpeed; // m/s, Doppler speed reported with the fix (0 = none)

  private final List<double[]> savedLaps = new ArrayList<>(); // {distance, time}
  private MockedConstruction<ContentValues> cv;
  private Workout w;

  @Before
  public void setUp() {
    cv = mockConstruction(ContentValues.class);
    Tracker tr = mock(Tracker.class);
    when(tr.getTimeMs()).thenAnswer(i -> Math.round(fixTime * 1000));
    when(tr.getDistance()).thenAnswer(i -> fixDist);
    when(tr.getProjectionSpeed()).thenAnswer(i -> gpsSpeed);
    when(tr.getSecondsSinceLastFix()).thenAnswer(i -> Math.min(2.0, now - fixTime));
    w =
        new Workout() {
          @Override
          void newLap(ContentValues tmp) {}

          @Override
          void saveLap(ContentValues tmp, boolean next) {
            if (next) {
              savedLaps.add(new double[] {getDistance(Scope.LAP), getTime(Scope.LAP)});
            }
          }
        };
    w.setTracker(tr);
  }

  @After
  public void tearDown() {
    cv.close();
  }

  private static Step distanceStep(double m) {
    Step s = new Step();
    s.setDurationType(Dimension.DISTANCE);
    s.setDurationValue(m);
    return s;
  }

  /** Run at constant speed, GPS fix every second, workout ticked every 100 ms. */
  private void run(double speed, boolean doppler, double seconds) {
    gpsSpeed = doppler ? speed : 0;
    int ticks = (int) Math.round(seconds * 10);
    for (int i = 1; i <= ticks; i++) {
      now = i / 10.0;
      if (i % 10 == 0) {
        fixTime = now;
        fixDist = speed * now;
      }
      w.onTick();
    }
  }

  @Test
  public void stepEndsAtExactDistanceAndNextStepStartsThere() {
    w.steps.add(distanceStep(400));
    w.steps.add(distanceStep(200));
    w.onStart(Scope.ACTIVITY, w);

    run(4.1, true, 150); // 615 m, well past both steps
    assertEquals(2, savedLaps.size());
    // first lap: exactly 400 m, time at the true crossing (400 / 4.1 = 97.56 s)
    assertEquals(400.0, savedLaps.get(0)[0], 1e-6);
    assertEquals(400 / 4.1, savedLaps.get(0)[1], 0.01);
    // second lap: exactly 200 m, nothing carried over from the first
    assertEquals(200.0, savedLaps.get(1)[0], 1e-6);
    assertEquals(200 / 4.1, savedLaps.get(1)[1], 0.01);
  }

  @Test
  public void stepEndsWithinATickOfTheCrossing() {
    w.steps.add(distanceStep(400));
    w.steps.add(distanceStep(200));
    w.onStart(Scope.ACTIVITY, w);

    // 97.5 s: 399.75 m, not there yet
    run(4.1, true, 97.5);
    assertTrue(savedLaps.isEmpty());
    // next 100 ms tick (97.6 s) passes 400 m: step ends there, not at the 98 s fix
    now = 97.6;
    w.onTick();
    assertEquals(1, savedLaps.size());
  }

  @Test
  public void withoutDopplerTheCrossingIsInterpolated() {
    w.steps.add(distanceStep(400));
    w.steps.add(distanceStep(200));
    w.onStart(Scope.ACTIVITY, w);

    run(4.1, false, 150);
    assertEquals(2, savedLaps.size());
    assertEquals(400.0, savedLaps.get(0)[0], 1e-6);
    assertEquals(400 / 4.1, savedLaps.get(0)[1], 0.01);
    assertEquals(200.0, savedLaps.get(1)[0], 1e-6);
    assertEquals(200 / 4.1, savedLaps.get(1)[1], 0.01);
  }

  @Test
  public void repeatedIntervalsStayExact() {
    RepeatStep r = new RepeatStep();
    r.setRepeatCount(8);
    r.steps.add(distanceStep(400));
    r.steps.add(distanceStep(200));
    w.steps.add(r);
    w.steps.add(distanceStep(1000));
    w.onStart(Scope.ACTIVITY, w);

    run(3.7, true, 2500);
    assertEquals(17, savedLaps.size());
    double total = 0;
    for (int i = 0; i < 16; i++) {
      assertEquals(i % 2 == 0 ? 400.0 : 200.0, savedLaps.get(i)[0], 1e-6);
      total += savedLaps.get(i)[0];
    }
    assertEquals(4800.0, total, 1e-6);
  }
}
