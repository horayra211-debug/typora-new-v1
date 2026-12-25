package com.example

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.view.inputmethod.InputMethod
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PresetThemes
import com.example.ime.TyporaInputMethodService
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Typora and IME service is registered`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Typora", context.getString(R.string.app_name))

        val intent = Intent(InputMethod.SERVICE_INTERFACE)
        val services = context.packageManager.queryIntentServices(intent, PackageManager.GET_META_DATA)
        val typoraService = services.find { it.serviceInfo.name == TyporaInputMethodService::class.java.name }
        assertNotNull("TyporaInputMethodService must be registered with android.view.InputMethod intent", typoraService)
        assertEquals("android.permission.BIND_INPUT_METHOD", typoraService?.serviceInfo?.permission)
    }

    @Test
    fun `repository seeds all 10 built in themes and persists selection`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<TyporaApplication>()
        val repo = app.container.repository
        repo.initialize()

        val all = repo.themesFlow.first()
        assertTrue("Expected at least 10 themes", all.size >= 10)
        assertTrue(all.any { it.id == PresetThemes.DEFAULT_THEME_ID })

        repo.selectTheme("ocean_glass")
        val active = repo.activeThemeFlow.first()
        assertEquals("ocean_glass", active.id)
    }
}
