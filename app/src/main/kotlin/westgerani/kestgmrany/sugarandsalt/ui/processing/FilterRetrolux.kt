package westgerani.kestgmrany.sugarandsalt.ui.processing

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
public val filter_retrolux: ImageVector
  get() {
    if (_filter_retrolux != null) {
      return _filter_retrolux!!
    }
    _filter_retrolux =
      ImageVector.Builder(
          name = "filter_retrolux",
          defaultWidth = 24.dp,
          defaultHeight = 24.dp,
          viewportWidth = 24f,
          viewportHeight = 24f,
        )
        .apply {
          path(
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
            stroke = null,
            strokeAlpha = 1f,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Bevel,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.Companion.NonZero,
          ) {
            moveTo(15.05f, 21.95f)
            lineTo(12.8f, 19.65f)
            quadToRelative(-0.43f, 1.05f, -1.31f, 1.7f)
            reflectiveQuadTo(9.5f, 22f)
            quadTo(8.03f, 22f, 7.01f, 20.99f)
            reflectiveQuadTo(6f, 18.5f)
            reflectiveQuadTo(7.01f, 16.01f)
            reflectiveQuadTo(9.5f, 15f)
            quadToRelative(0.35f, 0f, 0.7f, 0.05f)
            reflectiveQuadToRelative(0.65f, 0.2f)
            lineTo(6f, 8f)
            lineTo(12f, 2f)
            lineToRelative(6f, 6f)
            lineToRelative(-5f, 7.5f)
            verticalLineToRelative(1.55f)
            lineToRelative(3.45f, 3.45f)
            lineToRelative(-1.4f, 1.45f)
            close()
            moveTo(10.56f, 19.56f)
            quadTo(11f, 19.13f, 11f, 18.5f)
            reflectiveQuadTo(10.56f, 17.44f)
            reflectiveQuadTo(9.5f, 17f)
            reflectiveQuadTo(8.44f, 17.44f)
            reflectiveQuadTo(8f, 18.5f)
            reflectiveQuadToRelative(0.44f, 1.06f)
            reflectiveQuadTo(9.5f, 20f)
            reflectiveQuadToRelative(1.06f, -0.44f)
            close()
            moveTo(12f, 13.4f)
            lineTo(15.45f, 8.25f)
            lineTo(12f, 4.8f)
            lineTo(8.55f, 8.25f)
            lineTo(12f, 13.4f)
            close()
            moveTo(12f, 9.1f)
            close()
          }
        }
        .build()
    return _filter_retrolux!!
  }

private var _filter_retrolux: ImageVector? = null
