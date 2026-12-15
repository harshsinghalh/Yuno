package com.yuno

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/** Exercise real Home / Library / search chrome, separate from isolated control fixtures.
 * First-run permissions/onboarding are completed by the existing smoke script.
 * No personal account, no destructive operations.
 */
@RunWith(AndroidJUnit4::class)
class SakugaAppFlowStressTest {
    @Test fun navigateAndTypeInBothSkins() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val device=UiDevice.getInstance(instrumentation)
        val context=instrumentation.targetContext
        val oldGlass=LiquidGlassSetting.enabled
        val oldMode=ThemeSettings.mode
        val scenario=ActivityScenario.launch(MainActivity::class.java)
        try {
            for(glass in listOf(false,true)) for(dark in listOf(false,true)) {
                scenario.onActivity {
                    LiquidGlassSetting.set(glass)
                    ThemeSettings.chooseMode(if(dark) "dark" else "light")
                }
                device.waitForIdle()
                val name=(if(glass) "glass" else "ink")+"-"+(if(dark) "dark" else "light")
                repeat(3) { round ->
                    val library=device.wait(Until.findObject(By.desc("Library")),8000)
                    assertNotNull("Library tab visible in "+name,library)
                    library.click()
                    val home=device.wait(Until.findObject(By.desc("Home")),8000)
                    assertNotNull("Home tab visible in "+name,home)
                    home.click()
                    device.waitForIdle()
                    val search=device.wait(Until.findObject(By.desc("Search")),8000)
                    assertNotNull("Search action visible",search)
                    search.click()
                    val field=device.wait(Until.findObject(By.clazz("android.widget.EditText")),8000)
                    assertNotNull("Real Yuno search field",field)
                    field.text="NASA "+round
                    assertEquals("NASA "+round,field.text)
                    if(round==2) assertTrue(device.takeScreenshot(File(context.filesDir,"sakuga-app-search-"+name+".png")))
                    // Hide IME, then navigate out using the actual back control when present.
                    device.pressBack()
                    device.waitForIdle()
                    if(device.hasObject(By.clazz("android.widget.EditText"))) {
                        val back=device.findObject(By.desc("Back"))
                        if(back!=null) back.click() else device.pressBack()
                    }
                    assertTrue("Return to app nav",device.wait(Until.hasObject(By.desc("Home")),8000))
                    device.findObject(By.desc("Home"))?.click()
                }
                // Exercise pull gesture against the real feed. Network result is
                // asserted by NewTubeGuestIntegrationTest, not by a screenshot.
                val w=device.displayWidth
                val h=device.displayHeight
                device.swipe(w/2,h/3,w/2,h*3/4,18)
                device.waitForIdle()
                assertTrue("App navigation remains responsive",device.wait(Until.hasObject(By.desc("Home")),8000))
                assertTrue(device.takeScreenshot(File(context.filesDir,"sakuga-app-home-"+name+".png")))
            }
        } finally {
            scenario.onActivity {
                LiquidGlassSetting.set(oldGlass)
                ThemeSettings.chooseMode(oldMode)
            }
            scenario.close()
        }
    }
}
