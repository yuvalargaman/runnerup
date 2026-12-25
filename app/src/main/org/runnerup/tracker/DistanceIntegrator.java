/*
 *  This program is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  This program is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package org.runnerup.tracker;

import android.location.Location;

/**
 * Distance moved between GPS fixes.
 *
 * <p>Summing the straight lines between fixes (the old way) always runs long: positions wobble a
 * few metres from fix to fix and every wobble adds length, more so when slow or standing. Here the
 * distance comes from the Doppler speed the GPS chip reports, which is far steadier than the
 * positions, integrated over time (trapezoid between two fixes). Standing still counts as zero and
 * fixes with poor accuracy are skipped. Without Doppler speed it falls back to the straight line.
 */
public class DistanceIntegrator {

  /** Fixes worse than this are not used for distance at all */
  static final float MAX_ACCURACY_M = 25.0f;

  /** Below this speed you are standing still: GPS jitter is not distance */
  static final float MIN_MOVING_SPEED_MS = 0.5f;

  /** Longer gaps between fixes than this fall back to the straight line between them */
  static final long MAX_DOPPLER_GAP_NANOS = 5_000_000_000L;

  /** Last fix that was good enough to measure distance from */
  private Location anchor = null;

  public void reset() {
    anchor = null;
  }

  static boolean accurate(Location l) {
    return !l.hasAccuracy() || l.getAccuracy() <= MAX_ACCURACY_M;
  }

  /** Move the starting point without counting distance (first fix, paused) */
  public void anchor(Location l) {
    if (accurate(l)) {
      anchor = l;
    }
  }

  /**
   * @return metres moved since the last good fix
   */
  public double increment(Location cur) {
    Location prev = anchor;
    if (!accurate(cur)) {
      return 0; // ignore this fix, keep the old anchor
    }
    anchor = cur;
    if (prev == null) {
      return 0;
    }
    long dtNanos = cur.getElapsedRealtimeNanos() - prev.getElapsedRealtimeNanos();
    if (dtNanos <= 0) {
      return 0;
    }
    double dt = dtNanos / 1e9;
    double chord = cur.distanceTo(prev);
    if (cur.hasSpeed() && prev.hasSpeed() && dtNanos <= MAX_DOPPLER_GAP_NANOS) {
      float v0 = prev.getSpeed();
      float v1 = cur.getSpeed();
      if (v0 == 0.0f && v1 == 0.0f && chord / dt > 2.0) {
        // A source that reports speed 0 while clearly moving (emulator, mock routes)
        return chord;
      }
      if (v0 < MIN_MOVING_SPEED_MS) v0 = 0;
      if (v1 < MIN_MOVING_SPEED_MS) v1 = 0;
      return (v0 + v1) / 2.0 * dt;
    }
    // No Doppler speed or a long gap: straight line, but not GPS jitter while standing
    if (prev.hasAccuracy() && cur.hasAccuracy()) {
      float noise = Math.max(prev.getAccuracy(), cur.getAccuracy());
      if (chord < noise && chord / dt < MIN_MOVING_SPEED_MS) {
        return 0;
      }
    }
    return chord;
  }
}
