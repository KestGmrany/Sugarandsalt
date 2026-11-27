package westgerani.kestgmrany.sugarandsalt.spatial

internal object SpatialGlCore {

    const val MAX_LAYERS = 10

    const val SPHERE_HALF_V_RAD = 0.3142f

    const val SPHERE_SAFE = 1.15f

    const val PAN_RAD = 0.02434f

    const val DK_TH = 0.08f

    const val FULL_SCALE_RAD = 0.1745f

    const val GYRO_TAU_MS = 50f

    const val MOVE_EPS = 0.12f

    const val STOP_HOLD_MS = 60L

    const val HOME_DURATION_MS = 750f

    const val DRAW_EPS = 1e-4f

    const val VERT = """
        attribute vec2 aPos;
        varying vec2 vNdc;
        void main() {
            vNdc = aPos;
            gl_Position = vec4(aPos, 0.0, 1.0);
        }
    """

    const val FRAG = """
        precision highp float;
        varying vec2 vNdc;
        uniform sampler2D uTex;

        uniform sampler2D uDepth;
        uniform vec2 uK;
        uniform vec2 uSpan;
        uniform vec2 uShift;
        uniform float uOpaque;
        uniform float uUseDepth;
        uniform float uRigidK;
        uniform float uDepthCh;
        uniform float uDkTh;
        uniform float uDim;

        uniform vec2 uUvScale;
        uniform vec2 uUvOffset;
        void main() {
            vec2 q0 = vec2(atan(vNdc.x * uK.x) / uSpan.x, atan(vNdc.y * uK.y) / uSpan.y);

            vec2 uv0 = vec2(q0.x * 0.5 + 0.5, 0.5 - q0.y * 0.5);
            uv0 = uv0 * uUvScale + uUvOffset;

            float k = uRigidK;
            if (uUseDepth > 0.5) {
                vec4 f = texture2D(uDepth, uv0);

                float kb = f.r;
                float kf = f.a;
                float g = 1.0 - clamp(abs(kb - kf) / max(uDkTh, 1e-3), 0.0, 1.0);
                k = (uDepthCh > 0.5) ? mix(kf, kb, g) : kb;
            }
            k = clamp(k, 0.0, 1.0);

            vec2 q = q0 - uShift * k;
            vec2 uv = vec2(q.x * 0.5 + 0.5, 0.5 - q.y * 0.5);
            uv = uv * uUvScale + uUvOffset;
            if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) {
                gl_FragColor = vec4(0.0);
                return;
            }
            vec4 c = texture2D(uTex, uv);

            gl_FragColor = vec4(c.rgb * uDim, mix(c.a, 1.0, uOpaque));
        }
    """

    class Geometry(val kx: Float, val ky: Float, val spanX: Float, val spanY: Float) {

        val visibleHalfX: Float get() = kotlin.math.atan(kx) / spanX * 0.5f

        val visibleHalfY: Float get() = kotlin.math.atan(ky) / spanY * 0.5f

        val shiftMarginX: Float get() = 0.5f * (PAN_RAD / spanX) * K_MAX
        val shiftMarginY: Float get() = 0.5f * (PAN_RAD / spanY) * K_MAX
    }

    const val K_MAX = 0.6175f

    fun geometry(screenW: Int, screenH: Int, layerW: Int, layerH: Int): Geometry {
        val aspect = screenW.toFloat() / screenH
        val imgAspect = layerW.toFloat() / layerH
        val tanV = kotlin.math.tan(SPHERE_HALF_V_RAD.toDouble()).toFloat()
        val screenHalfH = kotlin.math.atan(tanV * aspect.toDouble()).toFloat()
        val spanY0 = SPHERE_HALF_V_RAD
        val spanX0 = SPHERE_HALF_V_RAD * imgAspect
        val needX = screenHalfH / spanX0
        val needY = SPHERE_HALF_V_RAD / spanY0

        val m = maxOf(needX, needY) * SPHERE_SAFE
        return Geometry(tanV * aspect, tanV, spanX0 * m, spanY0 * m)
    }
}
