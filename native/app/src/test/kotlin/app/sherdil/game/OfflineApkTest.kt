package app.sherdil.game

import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class OfflineApkTest {
    @get:Rule val temporary = TemporaryFolder()
    private val appId = "app.sherdil.game"
    private val permissions = "package: $appId\n"
    private val dex = "dex\n038\u0000".toByteArray().copyOf(112)

    private fun apk(vararg files: ByteArray) = temporary.newFile().apply {
        ZipOutputStream(outputStream()).use { zip ->
            files.forEachIndexed { index, data ->
                zip.putNextEntry(ZipEntry(if (index == 0) "classes.dex" else "classes${index + 1}.dex"))
                zip.write(data)
                zip.closeEntry()
            }
        }
    }

    @Test fun acceptsOfflineMultidex() {
        checkOfflineApk(apk(dex, dex), appId, permissions)
    }

    @Test fun rejectsInternetWithEitherPermissionTag() {
        for (tag in listOf("uses-permission", "uses-permission-sdk-23")) {
            assertThrows(IllegalArgumentException::class.java) {
                checkOfflineApk(apk(dex), appId, permissions + "$tag: name='android.permission.INTERNET'")
            }
        }
    }

    @Test fun detectsWebViewEvenInSecondaryDex() {
        val web = dex + "Landroid/webkit/WebView;".toByteArray()
        for (file in listOf(apk(web), apk(dex, web))) {
            assertThrows(IllegalArgumentException::class.java) {
                checkOfflineApk(file, appId, permissions)
            }
        }
    }

    @Test fun rejectsMissingOrWrongInput() {
        for (dump in listOf("", "package: other.app")) {
            assertThrows(IllegalArgumentException::class.java) {
                checkOfflineApk(apk(dex), appId, dump)
            }
        }
        for (file in listOf(apk(), apk(byteArrayOf()), apk(dex, ByteArray(112)))) {
            assertThrows(IllegalArgumentException::class.java) {
                checkOfflineApk(file, appId, permissions)
            }
        }
    }
}
