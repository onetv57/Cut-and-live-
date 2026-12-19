package com.example.media

import android.content.Context
import android.opengl.GLES20
import androidx.annotation.OptIn
import androidx.media3.common.VideoFrameProcessingException
import androidx.media3.common.util.GlProgram
import androidx.media3.common.util.GlUtil
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BaseGlShaderProgram
import androidx.media3.effect.GlEffect
import com.example.model.ClipTransitionType

/**
 * OpenGL ES 2.0 Media3 GlEffect that renders real video transitions at clip boundaries:
 * Fade to Black, Cross Dissolve, Directional Wipe (Left/Right/Up), Zoom In/Out, and PRISM Flash.
 * Tracks elapsed presentation time relative to the first frame so trimmed clips trigger accurately.
 */
@OptIn(UnstableApi::class)
class VideoTransitionGlEffect(
    private val inTransition: ClipTransitionType,
    private val inDurationMs: Long,
    private val outTransition: ClipTransitionType,
    private val outDurationMs: Long,
    private val clipDurationMs: Long
) : GlEffect {

    override fun isNoOp(inputWidth: Int, inputHeight: Int): Boolean {
        return inTransition == ClipTransitionType.NONE && outTransition == ClipTransitionType.NONE
    }

    override fun toGlShaderProgram(context: Context, useHdr: Boolean): VideoTransitionShaderProgram {
        return VideoTransitionShaderProgram(
            useHdr = useHdr,
            inTransition = inTransition,
            inDurationMs = inDurationMs.coerceIn(150L, 2000L),
            outTransition = outTransition,
            outDurationMs = outDurationMs.coerceIn(150L, 2000L),
            clipDurationMs = clipDurationMs.coerceAtLeast(500L)
        )
    }
}

@OptIn(UnstableApi::class)
class VideoTransitionShaderProgram(
    useHdr: Boolean,
    private val inTransition: ClipTransitionType,
    private val inDurationMs: Long,
    private val outTransition: ClipTransitionType,
    private val outDurationMs: Long,
    private val clipDurationMs: Long
) : BaseGlShaderProgram(useHdr, /* texturePoolCapacity= */ 1) {

    private val glProgram: GlProgram
    private var firstPtsUs: Long = Long.MIN_VALUE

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
        firstPtsUs = Long.MIN_VALUE
        return Size(inputWidth, inputHeight)
    }

    override fun flush() {
        super.flush()
        firstPtsUs = Long.MIN_VALUE
    }

    override fun drawFrame(inputTexId: Int, presentationTimeUs: Long) {
        try {
            if (firstPtsUs == Long.MIN_VALUE) {
                firstPtsUs = presentationTimeUs
            }
            val elapsedMs = ((presentationTimeUs - firstPtsUs) / 1000L).coerceAtLeast(0L)
            val effectiveInDur = inDurationMs.coerceAtMost(clipDurationMs / 2L).coerceAtLeast(100L)
            val effectiveOutDur = outDurationMs.coerceAtMost(clipDurationMs / 2L).coerceAtLeast(100L)

            // 0 = normal resting frame, 1 = peak transition edge (completely hidden/cut point)
            var activeType = 0
            var amount = 0f
            var isIncoming = 0f

            if (inTransition != ClipTransitionType.NONE && elapsedMs < effectiveInDur) {
                activeType = transitionCode(inTransition)
                amount = (1f - (elapsedMs.toFloat() / effectiveInDur.toFloat())).coerceIn(0f, 1f)
                isIncoming = 1f
            } else if (outTransition != ClipTransitionType.NONE && elapsedMs > (clipDurationMs - effectiveOutDur)) {
                activeType = transitionCode(outTransition)
                val outElapsed = (elapsedMs - (clipDurationMs - effectiveOutDur)).coerceAtLeast(0L)
                amount = (outElapsed.toFloat() / effectiveOutDur.toFloat()).coerceIn(0f, 1f)
                isIncoming = 0f
            }

            glProgram.use()
            glProgram.setSamplerTexIdUniform("uTexSampler", inputTexId, 0)
            glProgram.setIntUniform("uType", activeType)
            glProgram.setFloatUniform("uAmount", amount)
            glProgram.setFloatUniform("uIsIncoming", isIncoming)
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

    private fun transitionCode(type: ClipTransitionType): Int = when (type) {
        ClipTransitionType.NONE -> 0
        ClipTransitionType.FADE_BLACK -> 1
        ClipTransitionType.CROSS_DISSOLVE -> 2
        ClipTransitionType.WIPE_LEFT -> 3
        ClipTransitionType.WIPE_RIGHT -> 4
        ClipTransitionType.WIPE_UP -> 5
        ClipTransitionType.ZOOM_IN -> 6
        ClipTransitionType.ZOOM_OUT -> 7
        ClipTransitionType.PRISM_FLASH -> 8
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
            uniform int uType;
            uniform float uAmount;
            uniform float uIsIncoming;
            varying vec2 vTexSamplingCoord;

            vec2 zoomCoord(vec2 uv, float scale) {
                vec2 centered = (uv - 0.5) / max(scale, 0.05) + 0.5;
                return clamp(centered, vec2(0.0), vec2(1.0));
            }

            void main() {
                if (uType == 0 || uAmount <= 0.001) {
                    gl_FragColor = texture2D(uTexSampler, vTexSamplingCoord);
                    return;
                }

                // Smooth easing curve
                float t = uAmount * uAmount * (3.0 - 2.0 * uAmount);
                vec2 uv = vTexSamplingCoord;
                vec4 src = texture2D(uTexSampler, uv);

                if (uType == 1) {
                    // FADE_BLACK
                    gl_FragColor = vec4(src.rgb * (1.0 - t), 1.0);
                } else if (uType == 2) {
                    // CROSS_DISSOLVE: soft fade with subtle breathing zoom
                    float s = 1.0 + t * 0.06;
                    vec4 zSrc = texture2D(uTexSampler, zoomCoord(uv, s));
                    vec3 darkTint = vec3(0.04, 0.06, 0.10);
                    vec3 outRgb = mix(zSrc.rgb, darkTint, t * 0.88);
                    gl_FragColor = vec4(outRgb, 1.0);
                } else if (uType == 3) {
                    // WIPE_LEFT
                    float edge = (uIsIncoming > 0.5) ? t : (1.0 - t);
                    float mask = (uIsIncoming > 0.5)
                        ? smoothstep(edge - 0.04, edge + 0.02, uv.x)
                        : (1.0 - smoothstep(edge - 0.02, edge + 0.04, uv.x));
                    float seam = exp(-abs(uv.x - edge) * 32.0) * (1.0 - t * 0.4);
                    vec3 col = src.rgb * mask + vec3(0.0, 0.9, 1.0) * seam * 0.75;
                    gl_FragColor = vec4(col, 1.0);
                } else if (uType == 4) {
                    // WIPE_RIGHT
                    float edge = (uIsIncoming > 0.5) ? (1.0 - t) : t;
                    float mask = (uIsIncoming > 0.5)
                        ? (1.0 - smoothstep(edge - 0.02, edge + 0.04, uv.x))
                        : smoothstep(edge - 0.04, edge + 0.02, uv.x);
                    float seam = exp(-abs(uv.x - edge) * 32.0) * (1.0 - t * 0.4);
                    vec3 col = src.rgb * mask + vec3(0.0, 0.9, 1.0) * seam * 0.75;
                    gl_FragColor = vec4(col, 1.0);
                } else if (uType == 5) {
                    // WIPE_UP
                    float edge = (uIsIncoming > 0.5) ? t : (1.0 - t);
                    float mask = (uIsIncoming > 0.5)
                        ? smoothstep(edge - 0.04, edge + 0.02, uv.y)
                        : (1.0 - smoothstep(edge - 0.02, edge + 0.04, uv.y));
                    float seam = exp(-abs(uv.y - edge) * 32.0) * (1.0 - t * 0.4);
                    vec3 col = src.rgb * mask + vec3(1.0, 0.23, 0.42) * seam * 0.75;
                    gl_FragColor = vec4(col, 1.0);
                } else if (uType == 6) {
                    // ZOOM_IN
                    float scale = (uIsIncoming > 0.5) ? (0.62 + 0.38 * (1.0 - t)) : (1.0 + t * 0.65);
                    vec4 zSrc = texture2D(uTexSampler, zoomCoord(uv, scale));
                    float dist = distance(uv, vec2(0.5));
                    float vignette = 1.0 - smoothstep(0.35, 0.95, dist) * t * 0.55;
                    gl_FragColor = vec4(zSrc.rgb * vignette * (1.0 - t * 0.78), 1.0);
                } else if (uType == 7) {
                    // ZOOM_OUT
                    float scale = (uIsIncoming > 0.5) ? (1.0 + t * 0.65) : max(0.55, 1.0 - t * 0.45);
                    vec4 zSrc = texture2D(uTexSampler, zoomCoord(uv, scale));
                    float fade = 1.0 - t * 0.82;
                    gl_FragColor = vec4(zSrc.rgb * fade, 1.0);
                } else if (uType == 8) {
                    // PRISM_FLASH
                    vec3 flashCol = mix(vec3(0.0, 0.90, 1.0), vec3(1.0, 1.0, 1.0), t);
                    gl_FragColor = vec4(mix(src.rgb, flashCol, t * 0.95), 1.0);
                } else {
                    gl_FragColor = src;
                }
            }
        """
    }
}
