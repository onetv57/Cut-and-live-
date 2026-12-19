package com.example.media

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.opengl.GLES20
import android.os.Build
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.example.model.CanvasBackgroundStyle
import com.example.model.ChromaKeySettings
import kotlin.math.max

/**
 * Real OpenGL ES 2.0 Media3 GlEffect implementing YCbCr Chroma Key (Green/Blue/Cyan/Magenta Screen)
 * with similarity threshold, edge feather smoothness, spill suppression, and Studio Canvas backdrop compositing.
 */
@OptIn(UnstableApi::class)
class ChromaKeyGlEffect(
    private val settings: ChromaKeySettings,
    private val backgroundStyle: CanvasBackgroundStyle,
    private val transparentBackground: Boolean = false
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean = !settings.enabled

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): ChromaKeyShaderProgram {
        return ChromaKeyShaderProgram(
            useHdr = useHdr,
            settings = settings,
            backgroundStyle = backgroundStyle,
            transparentBackground = transparentBackground
        )
    }
}

@OptIn(UnstableApi::class)
class ChromaKeyShaderProgram(
    useHdr: Boolean,
    private val settings: ChromaKeySettings,
    private val backgroundStyle: CanvasBackgroundStyle,
    private val transparentBackground: Boolean
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private val glProgram: GlProgram

    init {
        try {
            glProgram = GlProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            glProgram.setBufferAttribute(
                "aFramePosition",
                GlUtil.getNormalizedCoordinateBounds(),
                GlUtil.HOMOGENEOUS_COORDINATE_VECTOR_SIZE
            )
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    override fun configure(inputWidth: Int, inputHeight: Int): Size {
        return Size(inputWidth, inputHeight)
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            val keyRgb = hexToRgbFloats(settings.keyColorHex)
            val bgRgb = canvasStyleToRgb(backgroundStyle)

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setFloatsUniform("uKeyColor", keyRgb)
            glProgram.setFloatsUniform("uBgColor", bgRgb)
            glProgram.setFloatUniform("uSimilarity", settings.similarity.coerceIn(0.05f, 0.85f))
            glProgram.setFloatUniform("uSmoothness", settings.smoothness.coerceIn(0.01f, 0.65f))
            glProgram.setFloatUniform("uSpill", settings.spillSuppression.coerceIn(0f, 1f))
            glProgram.setFloatUniform("uTransparentBg", if (transparentBackground) 1.0f else 0.0f)
            glProgram.bindAttributesAndUniforms()

            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GlUtil.checkGlError()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e, presentationTimeUs)
        }
    }

    override fun release() {
        super.release()
        try {
            glProgram.delete()
        } catch (e: GlUtil.GlException) {
            throw VideoFrameProcessingException(e)
        }
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aFramePosition;
            varying vec2 vTexSamplingCoord;
            void main() {
                gl_Position = aFramePosition;
                vTexSamplingCoord = vec2(aFramePosition.x * 0.5 + 0.5, aFramePosition.y * 0.5 + 0.5);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform sampler2D uTexSampler;
            uniform vec3 uKeyColor;
            uniform vec3 uBgColor;
            uniform float uSimilarity;
            uniform float uSmoothness;
            uniform float uSpill;
            uniform float uTransparentBg;
            varying vec2 vTexSamplingCoord;

            vec2 rgbToCbCr(vec3 c) {
                float cb = -0.168736 * c.r - 0.331264 * c.g + 0.500000 * c.b;
                float cr =  0.500000 * c.r - 0.418688 * c.g - 0.081312 * c.b;
                return vec2(cb, cr);
            }

            void main() {
                vec4 src = texture2D(uTexSampler, vTexSamplingCoord);
                vec2 srcCbCr = rgbToCbCr(src.rgb);
                vec2 keyCbCr = rgbToCbCr(uKeyColor);

                float chromaDist = distance(srcCbCr, keyCbCr);
                float sim = uSimilarity * 0.62;
                float edge = max(uSmoothness * 0.42, 0.015);
                float alpha = smoothstep(sim, sim + edge, chromaDist);

                vec3 rgb = src.rgb;
                if (uKeyColor.g > uKeyColor.r && uKeyColor.g > uKeyColor.b) {
                    float maxRB = max(rgb.r, rgb.b);
                    float spillAmount = max(0.0, rgb.g - maxRB);
                    rgb.g -= spillAmount * uSpill;
                } else if (uKeyColor.b > uKeyColor.r && uKeyColor.b > uKeyColor.g) {
                    float maxRG = max(rgb.r, rgb.g);
                    float spillAmount = max(0.0, rgb.b - maxRG);
                    rgb.b -= spillAmount * uSpill;
                }

                if (uTransparentBg > 0.5) {
                    gl_FragColor = vec4(rgb * alpha, src.a * alpha);
                } else {
                    vec3 composited = mix(uBgColor, rgb, alpha);
                    gl_FragColor = vec4(composited, 1.0);
                }
            }
        """
    }
}

fun hexToRgbFloats(argb: Long): FloatArray {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    return floatArrayOf(r, g, b)
}

fun canvasStyleToRgb(style: CanvasBackgroundStyle): FloatArray {
    return when (style) {
        CanvasBackgroundStyle.OBSIDIAN -> floatArrayOf(0.055f, 0.075f, 0.125f)
        CanvasBackgroundStyle.CORAL_GLOW -> floatArrayOf(0.18f, 0.07f, 0.13f)
        CanvasBackgroundStyle.PRISM_CYAN -> floatArrayOf(0.03f, 0.18f, 0.25f)
        CanvasBackgroundStyle.BLUR_DARK -> floatArrayOf(0.12f, 0.15f, 0.22f)
    }
}

/**
 * API 33+ AGSL RuntimeShader RenderEffect for live Compose Image & PIP preview keying.
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun createChromaKeyAgslRenderEffect(
    settings: ChromaKeySettings,
    transparentBackground: Boolean
): RenderEffect {
    val agsl = """
        uniform shader contents;
        uniform float3 uKeyColor;
        uniform float uSimilarity;
        uniform float uSmoothness;
        uniform float uSpill;
        uniform float uTransparentBg;

        float2 rgbToCbCr(float3 c) {
            float cb = -0.168736 * c.r - 0.331264 * c.g + 0.500000 * c.b;
            float cr =  0.500000 * c.r - 0.418688 * c.g - 0.081312 * c.b;
            return float2(cb, cr);
        }

        half4 main(float2 coord) {
            half4 src = contents.eval(coord);
            float3 rgb = float3(src.rgb);
            float dist = distance(rgbToCbCr(rgb), rgbToCbCr(uKeyColor));
            float sim = uSimilarity * 0.62;
            float edge = max(uSmoothness * 0.42, 0.015);
            float alpha = smoothstep(sim, sim + edge, dist);

            if (uKeyColor.g > uKeyColor.r && uKeyColor.g > uKeyColor.b) {
                float spillAmount = max(0.0, rgb.g - max(rgb.r, rgb.b));
                rgb.g -= spillAmount * uSpill;
            } else if (uKeyColor.b > uKeyColor.r && uKeyColor.b > uKeyColor.g) {
                float spillAmount = max(0.0, rgb.b - max(rgb.r, rgb.g));
                rgb.b -= spillAmount * uSpill;
            }

            if (uTransparentBg > 0.5) {
                return half4(half3(rgb * alpha), half(float(src.a) * alpha));
            } else {
                return half4(half3(rgb * alpha), half(alpha));
            }
        }
    """.trimIndent()

    val key = hexToRgbFloats(settings.keyColorHex)
    val shader = RuntimeShader(agsl).apply {
        setFloatUniform("uKeyColor", key[0], key[1], key[2])
        setFloatUniform("uSimilarity", settings.similarity.coerceIn(0.05f, 0.85f))
        setFloatUniform("uSmoothness", settings.smoothness.coerceIn(0.01f, 0.65f))
        setFloatUniform("uSpill", settings.spillSuppression.coerceIn(0f, 1f))
        setFloatUniform("uTransparentBg", if (transparentBackground) 1.0f else 0.0f)
    }
    return RenderEffect.createRuntimeShaderEffect(shader, "contents")
}
