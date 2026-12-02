package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.core.config.NexoraConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name and supabase config are properly initialized`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NEXORA", appName)
        assertEquals("https://ufqiintjtmpggiijzhns.supabase.co", NexoraConfig.supabaseUrl)
        assertTrue(NexoraConfig.defaultUploadLimits.maxShortVideoDurationSeconds == 180)
    }
}
