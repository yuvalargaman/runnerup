package org.runnerup.tracker;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import android.location.Location;
import org.junit.Test;

public class DistanceIntegratorTest {

  private static Location fix(double t, double speed, float accuracy, float chordToAny) {
    Location l = mock(Location.class);
    when(l.getElapsedRealtimeNanos()).thenReturn((long) (t * 1e9));
    when(l.hasSpeed()).thenReturn(speed >= 0);
    when(l.getSpeed()).thenReturn((float) Math.max(0, speed));
    when(l.hasAccuracy()).thenReturn(true);
    when(l.getAccuracy()).thenReturn(accuracy);
    when(l.distanceTo(any())).thenReturn(chordToAny);
    return l;
  }

  @Test
  public void usesDopplerSpeedNotTheWobblyChord() {
    DistanceIntegrator d = new DistanceIntegrator();
    d.anchor(fix(0, 4.0, 4, 0));
    // the straight line says 6 m (position wobble), Doppler says 4 m/s for 1 s
    assertEquals(4.0, d.increment(fix(1, 4.0, 4, 6)), 1e-6);
  }

  @Test
  public void standingStillIsZero() {
    DistanceIntegrator d = new DistanceIntegrator();
    d.anchor(fix(0, 0.2, 5, 0));
    assertEquals(0.0, d.increment(fix(1, 0.3, 5, 3)), 1e-6);
  }

  @Test
  public void badFixIsSkipped() {
    DistanceIntegrator d = new DistanceIntegrator();
    d.anchor(fix(0, 4.0, 4, 0));
    assertEquals(0.0, d.increment(fix(1, 4.0, 60, 30)), 1e-6);
    // next good fix measures from the last good one (2 s at 4 m/s)
    assertEquals(8.0, d.increment(fix(2, 4.0, 4, 8)), 1e-6);
  }

  @Test
  public void noDopplerFallsBackToChord() {
    DistanceIntegrator d = new DistanceIntegrator();
    d.anchor(fix(0, -1, 4, 0));
    assertEquals(4.2, d.increment(fix(1, -1, 4, 4.2f)), 1e-5);
  }
}
