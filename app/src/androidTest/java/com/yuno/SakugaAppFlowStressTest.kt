package com.yuno

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until
import java.io.File
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Real activity, real first-run permission choice, real nav taps and real text.
 * Never grant permissions, change onboarding prefs or replace the feed.
 */
@RunWith(AndroidJUnit4::class)
class SakugaAppFlowStressTest {
    @Test fun navigateAndTypeInBothSkins() {
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val device=UiDevice.getInstance(instrumentation)
        val context=instrumentation.targetContext
        val pkg=context.packageName
        val oldGlass=LiquidGlassSetting.enabled
        val oldMode=ThemeSettings.mode
        val scenario=ActivityScenario.launch(MainActivity::class.java)
        var name="launch"
        var stage="permission"
        fun tab(label:String): BySelector=By.pkg(pkg).desc(label).clickable(true)
        fun find(selector:BySelector,label:String,timeout:Long=12000):UiObject2 =
            requireNotNull(device.wait(Until.findObject(selector),timeout)) { "Missing "+label+" at "+name+"/"+stage }
        fun expandTabsIfNeeded() {
            if(device.hasObject(tab("Library"))) return
            // The real glass nav may intentionally collapse to its active tab.
            // Tap that real affordance; don't tap guessed coordinates.
            val visible=listOf("Home","Library","Shorts","Subscriptions").firstNotNullOfOrNull { device.findObject(tab(it)) }
            if(visible!=null) visible.click()
        }
        fun selectTab(label:String) {
            expandTabsIfNeeded()
            find(tab(label),label+" tab").click()
            val selected=By.pkg(pkg).desc(label).clickable(true).selected(true)
            assertTrue("Selected tab "+label+" in "+name,device.wait(Until.hasObject(selected),12000))
        }
        try {
            assertTrue("First-run skip must remain persisted",Onboarding.completed)
            assertTrue("Denied optional notification must not reappear on relaunch",
                device.wait(Until.hasObject(tab("Home")),15000))
            assertFalse("Notification permission covers nav",device.hasObject(By.pkg("com.android.permissioncontroller").res("com.android.permissioncontroller:id/permission_deny_button")))
            for(glass in listOf(false,true)) for(dark in listOf(false,true)) {
                name=(if(glass) "glass" else "ink")+"-"+(if(dark) "dark" else "light")
                stage="change-skin"
                scenario.onActivity {
                    LiquidGlassSetting.set(glass)
                    ThemeSettings.chooseMode(if(dark) "dark" else "light")
                }
                device.waitForIdle()
                repeat(3) { round ->
                    stage="library-"+round
                    selectTab("Library")
                    assertTrue("Library content, not just a click",device.wait(Until.hasObject(By.pkg(pkg).text("History")),12000))
                    stage="home-"+round
                    selectTab("Home")
                    stage="search-"+round
                    find(By.pkg(pkg).desc("Search"),"Search action").click()
                    val field=find(By.pkg(pkg).clazz("android.widget.EditText"),"real search field")
                    field.text="NASA "+round
                    assertEquals("NASA "+round,field.text)
                    if(round==2) assertTrue(device.takeScreenshot(File(context.filesDir,"sakuga-app-search-"+name+".png")))
                    stage="return-"+round
                    device.pressBack() // IME or route; the next check determines which.
                    device.waitForIdle()
                    if(device.hasObject(By.pkg(pkg).clazz("android.widget.EditText"))) {
                        val back=device.findObject(By.pkg(pkg).desc("Back"))
                        if(back!=null) back.click() else device.pressBack()
                    }
                    selectTab("Home")
                    assertTrue("Search closed",device.wait(Until.gone(By.pkg(pkg).clazz("android.widget.EditText")),12000))
                }
                stage="refresh"
                val w=device.displayWidth
                val h=device.displayHeight
                device.swipe(w/2,h/3,w/2,h*3/4,18)
                device.waitForIdle()
                selectTab("Home")
                assertTrue(device.takeScreenshot(File(context.filesDir,"sakuga-app-home-"+name+".png")))
            }
            scenario.recreate()
            assertTrue("Permission remains dismissed after recreation",device.wait(Until.hasObject(tab("Home")),15000))
        } catch(error:Throwable) {
            device.takeScreenshot(File(context.filesDir,"sakuga-failure-"+name+".png"))
            device.dumpWindowHierarchy(File(context.filesDir,"sakuga-failure-"+name+".xml"))
            throw AssertionError("App stress failed in "+name+"/"+stage,error)
        } finally {
            scenario.onActivity {
                LiquidGlassSetting.set(oldGlass)
                ThemeSettings.chooseMode(oldMode)
            }
            scenario.close()
        }
    }
}
