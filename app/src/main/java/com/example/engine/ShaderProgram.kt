package com.example.engine

import android.opengl.GLES20
import android.util.Log

class ShaderProgram {
    private var programId: Int = 0

    var uMvpMatrixLoc: Int = -1
        private set
    var uModelMatrixLoc: Int = -1
        private set
    var uColorLoc: Int = -1
        private set
    var uEmissiveLoc: Int = -1
        private set
    var uSunDirLoc: Int = -1
        private set
    var uFogColorLoc: Int = -1
        private set
    var uFogDensityLoc: Int = -1
        private set
    var uTorchPosLoc: Int = -1
        private set
    var uTorchStrengthLoc: Int = -1
        private set
    var uCameraPosLoc: Int = -1
        private set
    var uAlphaLoc: Int = -1
        private set

    var aPositionLoc: Int = -1
        private set
    var aNormalLoc: Int = -1
        private set

    fun compile() {
        val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER_SRC)
        val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER_SRC)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vertexShader)
            GLES20.glAttachShader(prog, fragmentShader)
            GLES20.glLinkProgram(prog)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                Log.e("ShaderProgram", "Link error: ${GLES20.glGetProgramInfoLog(prog)}")
            }
        }
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)

        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uColorLoc = GLES20.glGetUniformLocation(programId, "uColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uSunDirLoc = GLES20.glGetUniformLocation(programId, "uSunDir")
        uFogColorLoc = GLES20.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES20.glGetUniformLocation(programId, "uFogDensity")
        uTorchPosLoc = GLES20.glGetUniformLocation(programId, "uTorchPos")
        uTorchStrengthLoc = GLES20.glGetUniformLocation(programId, "uTorchStrength")
        uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }

    private fun loadShader(type: Int, shaderCode: String): Int {
        return GLES20.glCreateShader(type).also { shader ->
            GLES20.glShaderSource(shader, shaderCode)
            GLES20.glCompileShader(shader)
            val compiled = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
            if (compiled[0] == 0) {
                Log.e("ShaderProgram", "Compile error: ${GLES20.glGetShaderInfoLog(shader)}")
            }
        }
    }

    companion object {
        private const val VERTEX_SHADER_SRC = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER_SRC = """
            precision mediump float;
            uniform vec3 uColor;
            uniform float uEmissive;
            uniform vec3 uSunDir;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uTorchPos;
            uniform float uTorchStrength;
            uniform vec3 uCameraPos;
            uniform float uAlpha;

            varying vec3 vWorldPos;
            varying vec3 vNormal;

            void main() {
                vec3 n = normalize(vNormal);
                vec3 sun = normalize(uSunDir);

                // Hemisphere ambient + directional sun diffuse
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.16, 0.22, 0.20), vec3(0.42, 0.52, 0.45), hemi);
                float diff = max(dot(n, sun), 0.0);
                vec3 sunLight = vec3(1.0, 0.94, 0.80) * diff * 0.78;

                // Subtle specular highlight
                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfDir = normalize(sun + viewDir);
                float spec = pow(max(dot(n, halfDir), 0.0), 20.0) * 0.24;

                // Dynamic flickering torch/fire point light
                vec3 torchDelta = uTorchPos - vWorldPos;
                float torchDist = length(torchDelta);
                float torchAtten = uTorchStrength / (1.0 + 0.06 * torchDist * torchDist);
                float torchDiff = max(dot(n, normalize(torchDelta)), 0.0);
                vec3 torchLight = vec3(1.0, 0.52, 0.14) * torchAtten * (0.35 + 0.65 * torchDiff);

                vec3 litColor = uColor * (ambient + sunLight + torchLight) + vec3(spec) + uColor * uEmissive;

                // Exponential squared distance fog
                float dist = length(uCameraPos - vWorldPos);
                float fogFactor = 1.0 - exp(-pow(dist * uFogDensity, 2.0));
                fogFactor = clamp(fogFactor, 0.0, 1.0);

                vec3 finalRgb = mix(litColor, uFogColor, fogFactor);
                gl_FragColor = vec4(finalRgb, uAlpha);
            }
        """
    }
}
