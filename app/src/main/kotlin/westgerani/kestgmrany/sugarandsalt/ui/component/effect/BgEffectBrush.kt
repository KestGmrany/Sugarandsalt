package westgerani.kestgmrany.sugarandsalt.ui.component.effect

import android.graphics.RuntimeShader
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush

internal class BgEffectBrush(
    val shader: RuntimeShader,
) : ShaderBrush() {

    override fun createShader(size: Size): Shader = shader
}
