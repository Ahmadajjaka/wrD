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

tasks.matching {
    it.name.startsWith("package") ||
        it.name.contains("Distributable", ignoreCase = true) ||
        it.name.contains("AppResources", ignoreCase = true) ||
        it.name == "run"
}.configureEach {
    dependsOn(generateWindowsIcon)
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
