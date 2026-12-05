import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.awt.BasicStroke
import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.FileOutputStream
import javax.imageio.ImageIO

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.jetbrains.compose)
    alias(libs.plugins.kotlin.compose)
}

dependencies {
    implementation(project(":core"))
    implementation(project(":security"))
    implementation(project(":database"))
    implementation(project(":patients"))
    implementation(project(":appointments"))
    implementation(project(":medicalrecords"))
    implementation(project(":dentalchart"))
    implementation(project(":billing"))
    implementation(project(":reports"))
    implementation(project(":backup"))
    implementation(project(":printing"))
    implementation(project(":export"))

    implementation(compose.desktop.currentOs)
    implementation(compose.material3)
    implementation(compose.materialIconsExtended)
    implementation(libs.kotlinx.coroutines.swing)

    testImplementation(compose.desktop.uiTestJUnit4)
    testImplementation(libs.kotlin.test.junit)
}

val generatedIconFile = layout.buildDirectory.file("generated/icons/dr_maysam.ico")

val generateWindowsIcon by tasks.registering {
    outputs.file(generatedIconFile)
    doLast {
        val outFile = generatedIconFile.get().asFile
        outFile.parentFile.mkdirs()
        val size = 256
        val img = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        val g = img.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)

        // Pearl White rounded card + Champagne Gold frame
        g.color = Color(0xFA, 0xF8, 0xF5)
        g.fillRoundRect(8, 8, size - 16, size - 16, 48, 48)
        g.color = Color(0xC5, 0xA0, 0x59)
        g.stroke = BasicStroke(8f)
        g.drawRoundRect(8, 8, size - 16, size - 16, 48, 48)

        // Tooth-inspired silhouette
        val tooth = Path2D.Double().apply {
            moveTo(128.0, 56.0)
            curveTo(90.0, 26.0, 54.0, 54.0, 68.0, 128.0)
            lineTo(86.0, 206.0)
            curveTo(94.0, 214.0, 108.0, 204.0, 128.0, 156.0)
            curveTo(148.0, 204.0, 162.0, 214.0, 170.0, 206.0)
            lineTo(188.0, 128.0)
            curveTo(202.0, 54.0, 166.0, 26.0, 128.0, 56.0)
            closePath()
        }
        g.color = Color(0xC5, 0xA0, 0x59)
        g.fill(tooth)

        g.color = Color(0xFA, 0xF8, 0xF5)
        g.font = Font("Serif", Font.BOLD, 56)
        val fm = g.fontMetrics
        val label = "DM"
        g.drawString(label, (size - fm.stringWidth(label)) / 2, 134)
        g.dispose()

        val pngBytes = ByteArrayOutputStream().use { baos ->
            ImageIO.write(img, "png", baos)
            baos.toByteArray()
        }

        // Write valid single-entry PNG-compressed Windows ICO (256x256)
        DataOutputStream(FileOutputStream(outFile)).use { dos ->
            fun writeShortLE(v: Int) {
                dos.writeByte(v and 0xFF)
                dos.writeByte((v ushr 8) and 0xFF)
            }
            fun writeIntLE(v: Int) {
                dos.writeByte(v and 0xFF)
                dos.writeByte((v ushr 8) and 0xFF)
                dos.writeByte((v ushr 16) and 0xFF)
                dos.writeByte((v ushr 24) and 0xFF)
            }
            writeShortLE(0) // reserved
            writeShortLE(1) // ICO type
            writeShortLE(1) // 1 image
            dos.writeByte(0) // 256 width
            dos.writeByte(0) // 256 height
            dos.writeByte(0) // palette
            dos.writeByte(0) // reserved
            writeShortLE(1) // color planes
            writeShortLE(32) // bpp
            writeIntLE(pngBytes.size)
            writeIntLE(6 + 16) // header + dir entry
            dos.write(pngBytes)
        }
    }
}

val generatedResourcesDir = layout.buildDirectory.dir("generated/resources")
val generatedStartupWavFile = layout.buildDirectory.file("generated/resources/audio/startup_chime.wav")

val generateStartupAudio by tasks.registering {
    outputs.file(generatedStartupWavFile)
    doLast {
        val outFile = generatedStartupWavFile.get().asFile
        outFile.parentFile.mkdirs()

        val sampleRate = 44100
        val channels = 2
        val durationSec = 4.2
        val totalFrames = (sampleRate * durationSec).toInt()
        val dataBytes = totalFrames * channels * 2

        fun smoothStep(edge0: Double, edge1: Double, x: Double): Double {
            val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0.0, 1.0)
            return t * t * (3.0 - 2.0 * t)
        }

        fun pianoTone(t: Double, start: Double, freq: Double, amp: Double, decay: Double): Double {
            val dt = t - start
            if (dt <= 0.0) return 0.0
            val attack = smoothStep(0.0, 0.018, dt)
            val env = attack * kotlin.math.exp(-dt * decay)
            return amp * env * (
                0.72 * kotlin.math.sin(2.0 * kotlin.math.PI * freq * dt) +
                    0.22 * kotlin.math.sin(2.0 * kotlin.math.PI * (freq * 2.0) * dt) * kotlin.math.exp(-dt * 1.4) +
                    0.06 * kotlin.math.sin(2.0 * kotlin.math.PI * (freq * 3.0) * dt) * kotlin.math.exp(-dt * 2.8)
                )
        }

        fun crystalChime(t: Double, start: Double, freq: Double, amp: Double): Double {
            val dt = t - start
            if (dt <= 0.0) return 0.0
            val attack = smoothStep(0.0, 0.008, dt)
            val env = attack * kotlin.math.exp(-dt * 2.3)
            return amp * env * (
                0.78 * kotlin.math.sin(2.0 * kotlin.math.PI * freq * dt) +
                    0.16 * kotlin.math.sin(2.0 * kotlin.math.PI * (freq * 2.002) * dt) +
                    0.06 * kotlin.math.sin(2.0 * kotlin.math.PI * (freq * 3.01) * dt) * kotlin.math.exp(-dt * 3.5)
                )
        }

        DataOutputStream(FileOutputStream(outFile).buffered()).use { dos ->
            fun writeShortLE(v: Int) {
                dos.writeByte(v and 0xFF)
                dos.writeByte((v ushr 8) and 0xFF)
            }
            fun writeIntLE(v: Int) {
                dos.writeByte(v and 0xFF)
                dos.writeByte((v ushr 8) and 0xFF)
                dos.writeByte((v ushr 16) and 0xFF)
                dos.writeByte((v ushr 24) and 0xFF)
            }

            // Standard RIFF/WAVE header (PCM 16-bit Stereo 44100 Hz)
            dos.writeBytes("RIFF")
            writeIntLE(36 + dataBytes)
            dos.writeBytes("WAVE")
            dos.writeBytes("fmt ")
            writeIntLE(16)
            writeShortLE(1) // PCM
            writeShortLE(channels)
            writeIntLE(sampleRate)
            writeIntLE(sampleRate * channels * 2)
            writeShortLE(channels * 2)
            writeShortLE(16)
            dos.writeBytes("data")
            writeIntLE(dataBytes)

            for (i in 0 until totalFrames) {
                val t = i.toDouble() / sampleRate
                val masterFadeIn = smoothStep(0.0, 0.25, t)
                val masterFadeOut = 1.0 - smoothStep(3.75, 4.18, t)
                val masterEnv = masterFadeIn * masterFadeOut

                // 1. Soft cinematic ambient opening (Dmaj9 warm pad)
                val padEnv = smoothStep(0.02, 0.85, t) * (1.0 - smoothStep(2.2, 4.0, t))
                val padL = padEnv * (
                    0.18 * kotlin.math.sin(2.0 * kotlin.math.PI * 146.83 * t) +
                        0.13 * kotlin.math.sin(2.0 * kotlin.math.PI * 220.00 * t) +
                        0.09 * kotlin.math.sin(2.0 * kotlin.math.PI * 369.99 * t)
                    )
                val padR = padEnv * (
                    0.18 * kotlin.math.sin(2.0 * kotlin.math.PI * 147.18 * t) +
                        0.13 * kotlin.math.sin(2.0 * kotlin.math.PI * 220.35 * t) +
                        0.09 * kotlin.math.sin(2.0 * kotlin.math.PI * 370.40 * t)
                    )

                // 2. Delicate crystal chime when tooth silhouette completes (~1.35s)
                val chimeA = crystalChime(t, 1.32, 659.25, 0.14) +
                    crystalChime(t, 1.40, 880.00, 0.15) +
                    crystalChime(t, 1.50, 1174.66, 0.13)

                // 3. Warm felt piano motif as "DR. MAYSAM" reveals (~2.20s)
                val piano = pianoTone(t, 2.15, 369.99, 0.20, 1.35) +
                    pianoTone(t, 2.38, 440.00, 0.22, 1.25) +
                    pianoTone(t, 2.64, 587.33, 0.25, 1.05)

                // 4. Gentle finishing shimmer (~3.15s)
                val shimmer = crystalChime(t, 3.12, 739.99, 0.10) +
                    crystalChime(t, 3.22, 1174.66, 0.09)

                val mixL = kotlin.math.tanh((padL + chimeA * 0.92 + piano * 1.04 + shimmer * 0.90) * 0.85) * 0.55 * masterEnv
                val mixR = kotlin.math.tanh((padR + chimeA * 1.05 + piano * 0.96 + shimmer * 1.08) * 0.85) * 0.55 * masterEnv

                val pcmL = (mixL * 32767.0).toInt().coerceIn(-32768, 32767)
                val pcmR = (mixR * 32767.0).toInt().coerceIn(-32768, 32767)
                writeShortLE(pcmL)
                writeShortLE(pcmR)
            }
        }
    }
}

sourceSets.named("main") {
    resources.srcDir(generatedResourcesDir)
}

tasks.named("processResources") {
    dependsOn(generateStartupAudio)
}

tasks.matching {
    it.name.startsWith("package") ||
        it.name.contains("Distributable", ignoreCase = true) ||
        it.name.contains("AppResources", ignoreCase = true) ||
        it.name == "run"
}.configureEach {
    dependsOn(generateWindowsIcon, generateStartupAudio)
}

compose.desktop {
    application {
        mainClass = "com.drmaysam.clinic.desktopui.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Exe)
            packageName = "DR_MAYSAM"
            packageVersion = "1.0.0"
            description = "DR. MAYSAM - Dental Clinic Management System"
            vendor = "Dr. Maysam Maher Haj Hamdo"
            copyright = "Copyright (c) 2026 DR. MAYSAM Dental Clinic"
            includeAllModules = true

            windows {
                menuGroup = "DR. MAYSAM"
                shortcut = true
                dirChooser = true
                perUserInstall = true
                upgradeUuid = "8f4b2c19-9a7e-4d3b-a12f-6c90e4b1d301"
                iconFile.set(generatedIconFile)
            }
        }
    }
}
