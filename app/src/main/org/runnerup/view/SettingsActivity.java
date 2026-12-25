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

package org.runnerup.view;

import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import org.runnerup.widget.WidgetUtil;

/** Settings on their own screen, opened from the gear on the start screen. */
public class SettingsActivity extends AppCompatActivity {

  public void onCreate(Bundle savedInstanceState) {
    EdgeToEdge.enable(this);
    Window window = getWindow();
    WindowCompat.getInsetsController(window, window.getDecorView())
        .setAppearanceLightStatusBars(false);
    super.onCreate(savedInstanceState);
    WidgetUtil.addLegacyOverflowButton(window);

    FrameLayout container = new FrameLayout(this);
    container.setId(View.generateViewId());
    setContentView(container);

    if (savedInstanceState == null) {
      getSupportFragmentManager()
          .beginTransaction()
          .setReorderingAllowed(true)
          .replace(container.getId(), new SettingsContainerFragment())
          .commit();
    }

    ViewCompat.setOnApplyWindowInsetsListener(
        container,
        (v, windowInsets) -> {
          Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
          v.setPadding(bars.left, bars.top, bars.right, bars.bottom);
          return WindowInsetsCompat.CONSUMED;
        });
  }
}
